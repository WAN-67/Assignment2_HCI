package com.example.assignment2hci.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * User-observed animal condition selected on Screen 2.
 * This represents a human observation rather than a model diagnosis.
 */
public enum AnimalCondition {
    INJURED("Injured"),
    HEALTHY("Healthy"),
    UNSURE("Unsure");

    private final String displayLabel;

    AnimalCondition(@NonNull String displayLabel) {
        this.displayLabel = displayLabel;
    }

    @NonNull
    public String getDisplayLabel() {
        return displayLabel;
    }

    @Nullable
    public static AnimalCondition fromName(@Nullable String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        for (AnimalCondition value : values()) {
            if (value.name().equalsIgnoreCase(name)) {
                return value;
            }
        }
        return null;
    }
}
