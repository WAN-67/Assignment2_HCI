package com.example.assignment2hci.ui;

import androidx.annotation.Nullable;

import com.example.assignment2hci.model.AnimalCondition;
import com.example.assignment2hci.model.PredictionResult;

/**
 * Immutable UI state shared across the three-screen rescue workflow.
 */
public final class RescueUiState {

    @Nullable
    private final String imageFilePath;
    @Nullable
    private final PredictionResult prediction;
    @Nullable
    private final AnimalCondition selectedCondition;
    private final boolean isProcessing;
    @Nullable
    private final String errorMessage;
    @Nullable
    private final String statusMessage;
    private final long classificationSequenceId;

    public RescueUiState(
            @Nullable String imageFilePath,
            @Nullable PredictionResult prediction,
            @Nullable AnimalCondition selectedCondition,
            boolean isProcessing,
            @Nullable String errorMessage,
            @Nullable String statusMessage,
            long classificationSequenceId
    ) {
        this.imageFilePath = imageFilePath;
        this.prediction = prediction;
        this.selectedCondition = selectedCondition;
        this.isProcessing = isProcessing;
        this.errorMessage = errorMessage;
        this.statusMessage = statusMessage;
        this.classificationSequenceId = classificationSequenceId;
    }

    public static RescueUiState initial() {
        return new RescueUiState(null, null, null, false, null, null, 0L);
    }

    @Nullable
    public String getImageFilePath() {
        return imageFilePath;
    }

    @Nullable
    public PredictionResult getPrediction() {
        return prediction;
    }

    @Nullable
    public AnimalCondition getSelectedCondition() {
        return selectedCondition;
    }

    public boolean isProcessing() {
        return isProcessing;
    }

    @Nullable
    public String getErrorMessage() {
        return errorMessage;
    }

    @Nullable
    public String getStatusMessage() {
        return statusMessage;
    }

    public long getClassificationSequenceId() {
        return classificationSequenceId;
    }
}
