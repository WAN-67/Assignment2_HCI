package com.example.assignment2hci;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.assignment2hci.ml.AssetLabelMapper;
import com.example.assignment2hci.ml.BreedClassifier;
import com.example.assignment2hci.ml.ModelMetadata;
import com.example.assignment2hci.model.PredictionResult;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.InputStream;

/**
 * On-device Android instrumentation tests verifying real TFLite model loading,
 * tensor contracts, complete asset mapping coverage, and non-trivial inference execution.
 */
@RunWith(AndroidJUnit4.class)
public class BreedClassifierInstrumentedTest {

    @Test
    public void tfliteModel_validatesTensorContractAndMapsAll37Labels() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        AssetManager assets = context.getAssets();

        try (InputStream labels = assets.open(BreedClassifier.LABELS_ASSET);
             InputStream species = assets.open(BreedClassifier.SPECIES_MAP_ASSET)) {
            AssetLabelMapper mapper = AssetLabelMapper.fromStreams(labels, species);
            assertEquals(37, mapper.getLabelCount());
            assertEquals("Cat", mapper.getSpeciesForRawLabel("Abyssinian"));
            assertEquals("Dog", mapper.getSpeciesForRawLabel("shiba_inu"));
        }

        try (BreedClassifier classifier = new BreedClassifier(assets)) {
            ModelMetadata meta = classifier.getMetadata();
            assertEquals("FLOAT32", meta.getInputDataType());
            assertArrayEquals(new int[]{1, 224, 224, 3}, meta.getInputShape());
            assertEquals("FLOAT32", meta.getOutputDataType());
            assertArrayEquals(new int[]{1, 37}, meta.getOutputShape());
            assertEquals(37, meta.getLabelCount());

            Bitmap testBitmap = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(testBitmap);
            canvas.drawColor(Color.rgb(185, 130, 80));

            PredictionResult result = classifier.classifyBitmap(testBitmap);
            testBitmap.recycle();

            assertNotNull(result);
            assertTrue("Cat".equals(result.getSpecies()) || "Dog".equals(result.getSpecies()));
            assertTrue(!result.getFormattedBreedName().isEmpty());
            assertTrue(!Float.isNaN(result.getConfidenceScore()));
        }
    }

    @Test
    public void speciesAudioResources_arePresentAndReadable() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (InputStream catStream = context.getResources().openRawResource(R.raw.cat_meow);
             InputStream dogStream = context.getResources().openRawResource(R.raw.dog_bark)) {
            assertTrue(catStream.read() != -1);
            assertTrue(dogStream.read() != -1);
        }
    }

    @Test
    public void sampleLibrary_realAnimalImagesClassifySuccessfully() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        // Use test assets (bundled in APK) instead of /sdcard/ to avoid storage permission issues
        String[] sampleNames = new String[]{
                "cat_maine_coon.jpg",
                "cat_siamese.jpg",
                "cat_british_shorthair.jpg",
                "dog_shiba_inu.jpg",
                "dog_beagle.jpg"
        };

        AssetManager testAssets = InstrumentationRegistry.getInstrumentation().getContext().getAssets();

        try (BreedClassifier classifier = new BreedClassifier(context.getAssets())) {
            for (String name : sampleNames) {
                android.graphics.Bitmap bmp;
                try (InputStream is = testAssets.open(name)) {
                    bmp = android.graphics.BitmapFactory.decodeStream(is);
                }
                assertNotNull("Failed to decode bitmap from test assets: " + name, bmp);
                PredictionResult res = classifier.classifyBitmap(bmp);
                bmp.recycle();
                assertNotNull("Result is null for: " + name, res);
                assertTrue("Species must be Cat or Dog for: " + name,
                        "Cat".equals(res.getSpecies()) || "Dog".equals(res.getSpecies()));
                android.util.Log.i("SampleInferenceTest", String.format(
                        "RESULT: %s -> species=%s, breed=%s, confidence=%.4f",
                        name, res.getSpecies(), res.getFormattedBreedName(), res.getConfidenceScore()
                ));
            }
        }
    }
}
