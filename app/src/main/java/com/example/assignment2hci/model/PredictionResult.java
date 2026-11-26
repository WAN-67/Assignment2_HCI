package com.example.assignment2hci.model;

import androidx.annotation.NonNull;

/**
 * Structured result returned by on-device TensorFlow Lite breed classification.
 */
public final class PredictionResult {
    private final String rawBreedKey;
    private final String formattedBreedName;
    private final String species;
    private final float confidenceScore;
    private final long inferenceTimeMs;
    private final boolean detected;

    public PredictionResult(
            @NonNull String rawBreedKey,
            @NonNull String formattedBreedName,
            @NonNull String species,
            float confidenceScore,
            long inferenceTimeMs
    ) {
        this(rawBreedKey, formattedBreedName, species, confidenceScore, inferenceTimeMs, true);
    }

    public PredictionResult(
            @NonNull String rawBreedKey,
            @NonNull String formattedBreedName,
            @NonNull String species,
            float confidenceScore,
            long inferenceTimeMs,
            boolean detected
    ) {
        this.rawBreedKey = rawBreedKey;
        this.formattedBreedName = formattedBreedName;
        this.species = species;
        this.confidenceScore = confidenceScore;
        this.inferenceTimeMs = inferenceTimeMs;
        this.detected = detected;
    }

    @NonNull
    public String getRawBreedKey() {
        return rawBreedKey;
    }

    @NonNull
    public String getFormattedBreedName() {
        return formattedBreedName;
    }

    @NonNull
    public String getSpecies() {
        return species;
    }

    public float getConfidenceScore() {
        return confidenceScore;
    }

    public long getInferenceTimeMs() {
        return inferenceTimeMs;
    }

    public boolean isDetected() {
        return detected;
    }
}
