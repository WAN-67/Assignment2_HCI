package com.example.assignment2hci.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * One-shot wrapper for navigation or feedback events observed via LiveData.
 */
public final class Event<T> {
    private final T content;
    private boolean handled = false;

    public Event(@NonNull T content) {
        this.content = content;
    }

    @Nullable
    public T getContentIfNotHandled() {
        if (handled) {
            return null;
        }
        handled = true;
        return content;
    }
}
