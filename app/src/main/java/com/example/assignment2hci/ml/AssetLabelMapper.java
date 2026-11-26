package com.example.assignment2hci.ml;

import androidx.annotation.NonNull;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parses and validates model label order and breed-to-species mappings.
 */
public final class AssetLabelMapper {

    private final List<String> labels;
    private final Map<String, String> breedToSpecies;

    public AssetLabelMapper(@NonNull List<String> labels, @NonNull Map<String, String> breedToSpecies) {
        if (labels.isEmpty()) {
            throw new IllegalArgumentException("labels.txt must not be empty.");
        }
        for (String label : labels) {
            String species = breedToSpecies.get(label);
            if (!"Cat".equals(species) && !"Dog".equals(species)) {
                throw new IllegalArgumentException(
                        "Missing or invalid species mapping for label '" + label + "': " + species
                );
            }
        }
        this.labels = Collections.unmodifiableList(new ArrayList<>(labels));
        this.breedToSpecies = Collections.unmodifiableMap(new LinkedHashMap<>(breedToSpecies));
    }

    @NonNull
    public static AssetLabelMapper fromStreams(
            @NonNull InputStream labelsStream,
            @NonNull InputStream speciesJsonStream
    ) throws IOException {
        List<String> parsedLabels = readLabels(labelsStream);
        String jsonText = readStreamAsString(speciesJsonStream);
        Map<String, String> parsedMap = parseSpeciesJson(jsonText);
        return new AssetLabelMapper(parsedLabels, parsedMap);
    }

    @NonNull
    public static List<String> readLabels(@NonNull InputStream inputStream) throws IOException {
        List<String> result = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty()) {
                    // Preserve exact file order; never sort labels alphabetically.
                    result.add(trimmed);
                }
            }
        }
        return result;
    }

    @NonNull
    public static Map<String, String> parseSpeciesJson(@NonNull String jsonText) throws IOException {
        try {
            JSONObject obj = new JSONObject(jsonText);
            Map<String, String> map = new LinkedHashMap<>();
            java.util.Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                map.put(key, obj.getString(key).trim());
            }
            return map;
        } catch (JSONException e) {
            throw new IOException("Invalid breed_species.json format", e);
        }
    }

    @NonNull
    private static String readStreamAsString(@NonNull InputStream inputStream) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }

    public int getLabelCount() {
        return labels.size();
    }

    @NonNull
    public List<String> getLabels() {
        return labels;
    }

    public int findBestScoreIndex(@NonNull float[] scores) {
        if (scores.length != labels.size()) {
            throw new IllegalArgumentException(
                    "Output score length " + scores.length + " does not match label count " + labels.size()
            );
        }
        int bestIndex = -1;
        float bestScore = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < scores.length; i++) {
            float value = scores[i];
            if (!Float.isNaN(value) && !Float.isInfinite(value) && value > bestScore) {
                bestScore = value;
                bestIndex = i;
            }
        }
        if (bestIndex < 0) {
            throw new IllegalStateException("Model returned no valid finite scores.");
        }
        return bestIndex;
    }

    @NonNull
    public String getRawLabelAt(int index) {
        return labels.get(index);
    }

    @NonNull
    public String getSpeciesForRawLabel(@NonNull String rawLabel) {
        String species = breedToSpecies.get(rawLabel);
        if (species == null) {
            throw new IllegalArgumentException("No species mapping found for breed: " + rawLabel);
        }
        return species;
    }
}
