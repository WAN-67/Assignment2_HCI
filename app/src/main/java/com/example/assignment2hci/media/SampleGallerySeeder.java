package com.example.assignment2hci.media;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * Seeds the bundled sample pet gallery into the device MediaStore (Pictures/PawsConnect)
 * so anyone cloning and running the project sees the sample images in the Photo Picker.
 */
public final class SampleGallerySeeder {

    private static final String TAG = "SampleGallerySeeder";
    private static final String ASSET_DIR = "sample_gallery";
    private static final String FEATURED_TOP_IMAGE = "00_dog_pomeranian_featured.jpg";
    private static final String PREFS_NAME = "paws_gallery_seeder";
    private static final String KEY_SEED_VERSION = "seed_version";
    private static final int CURRENT_SEED_VERSION = 2;

    private SampleGallerySeeder() {
    }

    public static void seedIfNeeded(@NonNull Context context) {
        final Context appContext = context.getApplicationContext();
        SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (prefs.getInt(KEY_SEED_VERSION, 0) >= CURRENT_SEED_VERSION) {
            return;
        }
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                seedAll(appContext);
                prefs.edit().putInt(KEY_SEED_VERSION, CURRENT_SEED_VERSION).apply();
            } catch (Exception e) {
                Log.w(TAG, "Failed to seed sample gallery", e);
            }
        });
    }

    private static void seedAll(@NonNull Context context) throws IOException {
        AssetManager assets = context.getAssets();
        String[] files = assets.list(ASSET_DIR);
        if (files == null || files.length == 0) {
            return;
        }

        List<String> ordered = new ArrayList<>(Arrays.asList(files));
        Collections.sort(ordered);
        // Insert the featured dog image LAST so its timestamp is newest (appears at top of picker)
        boolean hasFeatured = ordered.remove(FEATURED_TOP_IMAGE);
        if (hasFeatured) {
            ordered.add(FEATURED_TOP_IMAGE);
        }

        ContentResolver resolver = context.getContentResolver();
        long baseTimeSec = (System.currentTimeMillis() / 1000L) - ordered.size() - 5L;

        for (int i = 0; i < ordered.size(); i++) {
            String fileName = ordered.get(i);
            long itemTimeSec = baseTimeSec + i;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                insertViaMediaStoreQ(resolver, assets, fileName, itemTimeSec);
            } else {
                insertLegacy(context, assets, fileName);
            }
        }
        Log.i(TAG, "Seeded " + ordered.size() + " sample images to Pictures/PawsConnect");
    }

    private static boolean existsInMediaStore(@NonNull ContentResolver resolver, @NonNull String displayName) {
        String[] projection = new String[]{MediaStore.Images.Media._ID};
        String selection = MediaStore.Images.Media.DISPLAY_NAME + "=?";
        try (Cursor c = resolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                new String[]{displayName},
                null
        )) {
            return c != null && c.moveToFirst();
        } catch (Exception e) {
            return false;
        }
    }

    private static void insertViaMediaStoreQ(
            @NonNull ContentResolver resolver,
            @NonNull AssetManager assets,
            @NonNull String fileName,
            long dateSec
    ) throws IOException {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return;
        }
        if (existsInMediaStore(resolver, fileName)) {
            return;
        }

        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PawsConnect");
        values.put(MediaStore.Images.Media.DATE_ADDED, dateSec);
        values.put(MediaStore.Images.Media.DATE_MODIFIED, dateSec);
        values.put(MediaStore.Images.Media.DATE_TAKEN, dateSec * 1000L);
        values.put(MediaStore.Images.Media.IS_PENDING, 1);

        Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) {
            return;
        }

        try (InputStream in = assets.open(ASSET_DIR + "/" + fileName);
             OutputStream out = resolver.openOutputStream(uri)) {
            if (out != null) {
                copyStream(in, out);
            }
        } finally {
            ContentValues done = new ContentValues();
            done.put(MediaStore.Images.Media.IS_PENDING, 0);
            resolver.update(uri, done, null, null);
        }
    }

    private static void insertLegacy(
            @NonNull Context context,
            @NonNull AssetManager assets,
            @NonNull String fileName
    ) throws IOException {
        File dir = new File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "PawsConnect"
        );
        if (!dir.exists() && !dir.mkdirs()) {
            return;
        }
        File outFile = new File(dir, fileName);
        if (outFile.exists()) {
            return;
        }
        try (InputStream in = assets.open(ASSET_DIR + "/" + fileName);
             OutputStream out = new FileOutputStream(outFile)) {
            copyStream(in, out);
        }
        android.media.MediaScannerConnection.scanFile(
                context,
                new String[]{outFile.getAbsolutePath()},
                new String[]{"image/jpeg"},
                null
        );
    }

    private static void copyStream(@NonNull InputStream in, @NonNull OutputStream out) throws IOException {
        byte[] buf = new byte[8192];
        int len;
        while ((len = in.read(buf)) != -1) {
            out.write(buf, 0, len);
        }
        out.flush();
    }
}
