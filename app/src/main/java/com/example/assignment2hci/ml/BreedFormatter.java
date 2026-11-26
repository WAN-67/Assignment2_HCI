package com.example.assignment2hci.ml;

import androidx.annotation.NonNull;

import java.util.Locale;

/**
 * Converts raw dataset breed keys (e.g., "shiba_inu") into human-readable display names.
 */
public final class BreedFormatter {

    private BreedFormatter() {
    }

    @NonNull
    public static String formatBreedName(@NonNull String rawLabel) {
        String trimmed = rawLabel.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        String[] parts = trimmed.split("[_\\s]+");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(' ');
            }
            String lower = part.toLowerCase(Locale.US);
            builder.append(Character.toUpperCase(lower.charAt(0)));
            if (lower.length() > 1) {
                builder.append(lower.substring(1));
            }
        }
        return builder.toString();
    }
}
