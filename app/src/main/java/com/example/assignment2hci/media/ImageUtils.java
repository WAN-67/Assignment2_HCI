package com.example.assignment2hci.media;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Memory-safe image decoding, EXIF orientation correction, and app-private preview storage.
 */
public final class ImageUtils {

    public static final int MAX_PREVIEW_DIMENSION = 1280;
    private static final String CAPTURES_DIR = "captures";
    private static final String CAMERA_CACHE_DIR = "camera";

    private ImageUtils() {
    }

    @NonNull
    public static File createCameraOutputFile(@NonNull Context context) throws IOException {
        File dir = new File(context.getCacheDir(), CAMERA_CACHE_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Unable to create camera cache directory.");
        }
        cleanupDirectory(dir, 3);
        return new File(dir, "camera_" + System.currentTimeMillis() + ".jpg");
    }

    @NonNull
    public static DecodedImageResult decodeAndPersistUri(
            @NonNull Context context,
            @NonNull Uri sourceUri
    ) throws IOException {
        Bitmap previewBitmap = decodeSampledAndOrientedBitmap(
                context.getContentResolver(),
                sourceUri,
                MAX_PREVIEW_DIMENSION
        );

        File capturesDir = new File(context.getFilesDir(), CAPTURES_DIR);
        if (!capturesDir.exists() && !capturesDir.mkdirs()) {
            previewBitmap.recycle();
            throw new IOException("Unable to create captures directory.");
        }
        cleanupDirectory(capturesDir, 0);

        File storedFile = new File(capturesDir, "rescue_" + System.currentTimeMillis() + ".jpg");
        try (FileOutputStream fos = new FileOutputStream(storedFile)) {
            if (!previewBitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)) {
                throw new IOException("Failed to persist normalized image preview.");
            }
            fos.flush();
        } catch (IOException e) {
            previewBitmap.recycle();
            throw e;
        }
        return new DecodedImageResult(storedFile.getAbsolutePath(), previewBitmap);
    }

    @Nullable
    public static Bitmap decodePreviewFromFile(@Nullable String filePath, int maxDimension) {
        if (filePath == null || filePath.isEmpty()) {
            return null;
        }
        File file = new File(filePath);
        if (!file.exists() || !file.isFile() || file.length() <= 0) {
            return null;
        }

        BitmapFactory.Options boundsOpts = new BitmapFactory.Options();
        boundsOpts.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(filePath, boundsOpts);
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
            return null;
        }

        BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
        decodeOpts.inSampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimension);
        decodeOpts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        return BitmapFactory.decodeFile(filePath, decodeOpts);
    }

    public static void clearStoredCaptures(@NonNull Context context) {
        cleanupDirectory(new File(context.getFilesDir(), CAPTURES_DIR), 0);
    }

    @NonNull
    private static Bitmap decodeSampledAndOrientedBitmap(
            @NonNull ContentResolver resolver,
            @NonNull Uri uri,
            int maxDimension
    ) throws IOException {
        BitmapFactory.Options boundsOpts = new BitmapFactory.Options();
        boundsOpts.inJustDecodeBounds = true;
        try (InputStream boundsStream = resolver.openInputStream(uri)) {
            if (boundsStream == null) {
                throw new IOException("Cannot open selected image.");
            }
            BitmapFactory.decodeStream(boundsStream, null, boundsOpts);
        }

        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
            throw new IOException("Unsupported or corrupted image file.");
        }

        BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
        decodeOpts.inSampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimension);
        decodeOpts.inPreferredConfig = Bitmap.Config.ARGB_8888;

        Bitmap decoded;
        try (InputStream decodeStream = resolver.openInputStream(uri)) {
            if (decodeStream == null) {
                throw new IOException("Cannot read selected image stream.");
            }
            decoded = BitmapFactory.decodeStream(decodeStream, null, decodeOpts);
        }
        if (decoded == null) {
            throw new IOException("Failed to decode image pixels.");
        }

        int orientation = ExifInterface.ORIENTATION_NORMAL;
        try (InputStream exifStream = resolver.openInputStream(uri)) {
            if (exifStream != null) {
                ExifInterface exif = new ExifInterface(exifStream);
                orientation = exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                );
            }
        } catch (IOException ignored) {
            // Keep default orientation if EXIF metadata is unavailable.
        }

        return applyExifOrientation(decoded, orientation);
    }

    @NonNull
    private static Bitmap applyExifOrientation(@NonNull Bitmap source, int orientation) {
        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                matrix.setScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                matrix.setRotate(180f);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                matrix.setRotate(180f);
                matrix.postScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_TRANSPOSE:
                matrix.setRotate(90f);
                matrix.postScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_90:
                matrix.setRotate(90f);
                break;
            case ExifInterface.ORIENTATION_TRANSVERSE:
                matrix.setRotate(-90f);
                matrix.postScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                matrix.setRotate(270f);
                break;
            case ExifInterface.ORIENTATION_NORMAL:
            case ExifInterface.ORIENTATION_UNDEFINED:
            default:
                return source;
        }

        Bitmap transformed = Bitmap.createBitmap(
                source, 0, 0, source.getWidth(), source.getHeight(), matrix, true
        );
        if (transformed != source) {
            source.recycle();
        }
        return transformed;
    }

    private static int calculateInSampleSize(int width, int height, int maxDimension) {
        int inSampleSize = 1;
        int largest = Math.max(width, height);
        while ((largest / inSampleSize) > maxDimension) {
            inSampleSize *= 2;
        }
        return Math.max(1, inSampleSize);
    }

    private static void cleanupDirectory(@NonNull File dir, int keepLatestCount) {
        if (!dir.exists() || !dir.isDirectory()) {
            return;
        }
        File[] files = dir.listFiles();
        if (files == null || files.length <= keepLatestCount) {
            return;
        }
        java.util.Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        for (int i = keepLatestCount; i < files.length; i++) {
            // Best-effort cleanup of stale temporary files.
            //noinspection ResultOfMethodCallIgnored
            files[i].delete();
        }
    }

    public static final class DecodedImageResult {
        private final String filePath;
        private final Bitmap previewBitmap;

        public DecodedImageResult(@NonNull String filePath, @NonNull Bitmap previewBitmap) {
            this.filePath = filePath;
            this.previewBitmap = previewBitmap;
        }

        @NonNull
        public String getFilePath() {
            return filePath;
        }

        @NonNull
        public Bitmap getPreviewBitmap() {
            return previewBitmap;
        }
    }
}
