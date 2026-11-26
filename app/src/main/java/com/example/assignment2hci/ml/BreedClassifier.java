package com.example.assignment2hci.ml;

import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.assignment2hci.model.PredictionResult;

import org.tensorflow.lite.DataType;
import org.tensorflow.lite.Interpreter;
import org.tensorflow.lite.Tensor;

import java.io.Closeable;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.Arrays;

/**
 * Executes on-device TensorFlow Lite breed inference and maps the top breed to Cat or Dog.
 *
 * <p>Contract verified with supplied model assets:
 * <ul>
 *     <li>Input: FLOAT32 [1, 224, 224, 3] RGB with raw pixel values in 0..255 (model rescales internally).</li>
 *     <li>Output: FLOAT32 [1, 37] aligned strictly with assets/labels.txt.</li>
 * </ul>
 */
public final class BreedClassifier implements Closeable {

    private static final String TAG = "BreedClassifier";
    public static final String MODEL_ASSET = "pawsconnect_breed_model.tflite";
    public static final String LABELS_ASSET = "labels.txt";
    public static final String SPECIES_MAP_ASSET = "breed_species.json";

    public static final int INPUT_WIDTH = 224;
    public static final int INPUT_HEIGHT = 224;
    public static final int INPUT_CHANNELS = 3;
    private static final int BYTES_PER_FLOAT = 4;

    private final Object interpreterLock = new Object();
    private final AssetLabelMapper labelMapper;
    private final ModelMetadata metadata;
    private Interpreter interpreter;
    private boolean closed = false;

    public BreedClassifier(@NonNull AssetManager assetManager) throws IOException {
        try (InputStream labelsStream = assetManager.open(LABELS_ASSET);
             InputStream speciesStream = assetManager.open(SPECIES_MAP_ASSET)) {
            this.labelMapper = AssetLabelMapper.fromStreams(labelsStream, speciesStream);
        }

        MappedByteBuffer modelBuffer = loadModelFile(assetManager, MODEL_ASSET);
        Interpreter.Options options = new Interpreter.Options();
        options.setNumThreads(2);
        this.interpreter = new Interpreter(modelBuffer, options);

        Tensor inputTensor = interpreter.getInputTensor(0);
        Tensor outputTensor = interpreter.getOutputTensor(0);

        int[] inputShape = inputTensor.shape();
        int[] outputShape = outputTensor.shape();
        DataType inputType = inputTensor.dataType();
        DataType outputType = outputTensor.dataType();

        validateTensorContract(inputType, inputShape, outputType, outputShape, labelMapper.getLabelCount());

        this.metadata = new ModelMetadata(
                inputType.name(),
                inputShape,
                outputType.name(),
                outputShape,
                labelMapper.getLabelCount()
        );
        Log.i(TAG, "Loaded TFLite model: " + metadata.toSummaryString());
    }

    @NonNull
    public ModelMetadata getMetadata() {
        return metadata;
    }

    @NonNull
    public PredictionResult classifyBitmap(@NonNull Bitmap sourceBitmap) {
        Bitmap resized = null;
        boolean createdResized = false;
        try {
            if (sourceBitmap.getWidth() == INPUT_WIDTH
                    && sourceBitmap.getHeight() == INPUT_HEIGHT
                    && sourceBitmap.getConfig() == Bitmap.Config.ARGB_8888) {
                resized = sourceBitmap;
            } else {
                Bitmap scaled = Bitmap.createScaledBitmap(sourceBitmap, INPUT_WIDTH, INPUT_HEIGHT, true);
                if (scaled.getConfig() != Bitmap.Config.ARGB_8888) {
                    resized = scaled.copy(Bitmap.Config.ARGB_8888, false);
                    if (scaled != sourceBitmap) {
                        scaled.recycle();
                    }
                } else {
                    resized = scaled;
                }
                createdResized = (resized != sourceBitmap);
            }

            ByteBuffer inputBuffer = convertBitmapToRgbFloatBuffer(resized);
            float[][] outputScores = new float[1][labelMapper.getLabelCount()];

            long startMs = SystemClock.elapsedRealtime();
            synchronized (interpreterLock) {
                if (closed || interpreter == null) {
                    throw new IllegalStateException("BreedClassifier has been closed.");
                }
                interpreter.run(inputBuffer, outputScores);
            }
            long elapsedMs = Math.max(1L, SystemClock.elapsedRealtime() - startMs);

            float[] classScores = outputScores[0];
            int bestIndex = labelMapper.findBestScoreIndex(classScores);
            String rawBreedKey = labelMapper.getRawLabelAt(bestIndex);
            String formattedBreed = BreedFormatter.formatBreedName(rawBreedKey);
            String species = labelMapper.getSpeciesForRawLabel(rawBreedKey);
            float probability = computeTopProbability(classScores, bestIndex);
            boolean detected = probability >= 0.45f;

            return new PredictionResult(rawBreedKey, formattedBreed, species, probability, elapsedMs, detected);
        } finally {
            if (createdResized && resized != null && !resized.isRecycled()) {
                resized.recycle();
            }
        }
    }

    private static float computeTopProbability(@NonNull float[] scores, int bestIndex) {
        float sum = 0f;
        boolean allNonNegative = true;
        float max = Float.NEGATIVE_INFINITY;
        for (float s : scores) {
            if (s < 0f) {
                allNonNegative = false;
            }
            if (s > max) {
                max = s;
            }
            sum += s;
        }
        if (allNonNegative && sum >= 0.95f && sum <= 1.05f) {
            return scores[bestIndex];
        }
        double expSum = 0.0;
        for (float s : scores) {
            expSum += Math.exp(s - max);
        }
        return expSum > 0.0 ? (float) (Math.exp(scores[bestIndex] - max) / expSum) : 0f;
    }

    @NonNull
    private static ByteBuffer convertBitmapToRgbFloatBuffer(@NonNull Bitmap bitmap) {
        int pixelCount = INPUT_WIDTH * INPUT_HEIGHT;
        int[] pixels = new int[pixelCount];
        bitmap.getPixels(pixels, 0, INPUT_WIDTH, 0, 0, INPUT_WIDTH, INPUT_HEIGHT);

        ByteBuffer buffer = ByteBuffer.allocateDirect(
                pixelCount * INPUT_CHANNELS * BYTES_PER_FLOAT
        );
        buffer.order(ByteOrder.nativeOrder());

        // Model contains an internal Rescaling layer, so pass 0..255 RGB values directly.
        for (int pixel : pixels) {
            buffer.putFloat((float) ((pixel >> 16) & 0xFF));
            buffer.putFloat((float) ((pixel >> 8) & 0xFF));
            buffer.putFloat((float) (pixel & 0xFF));
        }
        buffer.rewind();
        return buffer;
    }

    private static void validateTensorContract(
            @NonNull DataType inputType,
            @NonNull int[] inputShape,
            @NonNull DataType outputType,
            @NonNull int[] outputShape,
            int expectedLabelCount
    ) throws IOException {
        if (inputType != DataType.FLOAT32) {
            throw new IOException("Unexpected input tensor type: " + inputType);
        }
        int[] expectedInput = new int[]{1, INPUT_HEIGHT, INPUT_WIDTH, INPUT_CHANNELS};
        if (!Arrays.equals(inputShape, expectedInput)) {
            throw new IOException("Unexpected input tensor shape: " + Arrays.toString(inputShape));
        }
        if (outputType != DataType.FLOAT32) {
            throw new IOException("Unexpected output tensor type: " + outputType);
        }
        if (outputShape.length != 2 || outputShape[0] != 1 || outputShape[1] != expectedLabelCount) {
            throw new IOException(
                    "Output tensor shape " + Arrays.toString(outputShape)
                            + " does not match label count " + expectedLabelCount
            );
        }
    }

    @NonNull
    private static MappedByteBuffer loadModelFile(
            @NonNull AssetManager assetManager,
            @NonNull String assetPath
    ) throws IOException {
        try (AssetFileDescriptor afd = assetManager.openFd(assetPath);
             FileInputStream fis = new FileInputStream(afd.getFileDescriptor());
             FileChannel channel = fis.getChannel()) {
            return channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    afd.getStartOffset(),
                    afd.getDeclaredLength()
            );
        }
    }

    @Override
    public void close() {
        synchronized (interpreterLock) {
            closed = true;
            if (interpreter != null) {
                interpreter.close();
                interpreter = null;
            }
        }
    }
}
