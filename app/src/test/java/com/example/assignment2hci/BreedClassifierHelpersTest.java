package com.example.assignment2hci;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.example.assignment2hci.ml.AssetLabelMapper;
import com.example.assignment2hci.ml.BreedFormatter;
import com.example.assignment2hci.model.AnimalCondition;

import org.junit.Test;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Local JVM unit tests for label ordering, formatting, score argmax selection, and condition state parsing.
 */
public class BreedClassifierHelpersTest {

    @Test
    public void breedFormatter_convertsUnderscoreKeysToTitleCase() {
        assertEquals("Shiba Inu", BreedFormatter.formatBreedName("shiba_inu"));
        assertEquals("Bengal", BreedFormatter.formatBreedName("Bengal"));
        assertEquals("American Pit Bull Terrier", BreedFormatter.formatBreedName("american_pit_bull_terrier"));
        assertEquals("Yorkshire Terrier", BreedFormatter.formatBreedName("yorkshire_terrier"));
        assertEquals("", BreedFormatter.formatBreedName("   "));
    }

    @Test
    public void assetLabelsFile_preservesExactOrderAndExcludesGoldenRetriever() throws Exception {
        File labelsFile = new File("src/main/assets/labels.txt");
        if (!labelsFile.exists()) {
            labelsFile = new File("app/src/main/assets/labels.txt");
        }
        assertTrue("Expected labels.txt asset to exist at " + labelsFile.getPath(), labelsFile.isFile());

        List<String> labels;
        try (InputStream is = new FileInputStream(labelsFile)) {
            labels = AssetLabelMapper.readLabels(is);
        }

        assertEquals(37, labels.size());
        assertEquals("Abyssinian", labels.get(0));
        assertEquals("yorkshire_terrier", labels.get(36));
        assertTrue(labels.contains("shiba_inu"));
        assertFalse(labels.contains("golden_retriever"));
        assertFalse(labels.contains("Golden_Retriever"));
    }

    @Test
    public void assetLabelMapper_selectsHighestFiniteScoreInOriginalOrder() {
        List<String> labels = Arrays.asList("zeta_dog", "alpha_cat", "shiba_inu");
        Map<String, String> mapping = new LinkedHashMap<>();
        mapping.put("zeta_dog", "Dog");
        mapping.put("alpha_cat", "Cat");
        mapping.put("shiba_inu", "Dog");

        AssetLabelMapper mapper = new AssetLabelMapper(labels, mapping);
        assertEquals("zeta_dog", mapper.getRawLabelAt(0));
        assertEquals("Cat", mapper.getSpeciesForRawLabel("alpha_cat"));

        int bestIdx = mapper.findBestScoreIndex(new float[]{0.12f, 0.85f, 0.03f});
        assertEquals(1, bestIdx);
        assertEquals("alpha_cat", mapper.getRawLabelAt(bestIdx));
    }

    @Test
    public void assetLabelMapper_rejectsMissingMappingOrMismatchedOutputLength() {
        List<String> labels = Arrays.asList("Abyssinian", "shiba_inu");
        Map<String, String> incomplete = new LinkedHashMap<>();
        incomplete.put("Abyssinian", "Cat");

        assertThrows(IllegalArgumentException.class, () -> new AssetLabelMapper(labels, incomplete));

        Map<String, String> complete = new LinkedHashMap<>(incomplete);
        complete.put("shiba_inu", "Dog");
        AssetLabelMapper mapper = new AssetLabelMapper(labels, complete);

        assertThrows(IllegalArgumentException.class, () -> mapper.findBestScoreIndex(new float[]{1.0f}));
        assertThrows(IllegalStateException.class, () -> mapper.findBestScoreIndex(new float[]{Float.NaN, Float.POSITIVE_INFINITY}));
    }

    @Test
    public void animalCondition_parsesSavedNamesSafely() {
        assertEquals(AnimalCondition.INJURED, AnimalCondition.fromName("INJURED"));
        assertEquals(AnimalCondition.HEALTHY, AnimalCondition.fromName("healthy"));
        assertEquals(AnimalCondition.UNSURE, AnimalCondition.fromName("Unsure"));
        assertNull(AnimalCondition.fromName(""));
        assertNull(AnimalCondition.fromName("UNKNOWN"));
    }
}
