package com.example.assignment2hci.ml;

import androidx.annotation.NonNull;

import java.util.Arrays;

/**
 * Runtime tensor metadata inspected directly from the loaded TensorFlow Lite model.
 */
public final class ModelMetadata {
    private final String inputDataType;
    private final int[] inputShape;
    private final String outputDataType;
    private final int[] outputShape;
    private final int labelCount;

    public ModelMetadata(
            @NonNull String inputDataType,
            @NonNull int[] inputShape,
            @NonNull String outputDataType,
            @NonNull int[] outputShape,
            int labelCount
    ) {
        this.inputDataType = inputDataType;
        this.inputShape = inputShape.clone();
        this.outputDataType = outputDataType;
        this.outputShape = outputShape.clone();
        this.labelCount = labelCount;
    }

    @NonNull
    public String getInputDataType() {
        return inputDataType;
    }

    @NonNull
    public int[] getInputShape() {
        return inputShape.clone();
    }

    @NonNull
    public String getOutputDataType() {
        return outputDataType;
    }

    @NonNull
    public int[] getOutputShape() {
        return outputShape.clone();
    }

    public int getLabelCount() {
        return labelCount;
    }

    @NonNull
    public String toSummaryString() {
        return "Input=" + inputDataType + " " + Arrays.toString(inputShape)
                + ", Output=" + outputDataType + " " + Arrays.toString(outputShape)
                + ", Labels=" + labelCount;
    }
}
