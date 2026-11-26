package com.example.assignment2hci.media;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.RawRes;

import com.example.assignment2hci.R;

import java.io.IOException;

/**
 * Plays short species-matched audio clips without overlapping playback or leaked resources.
 */
public final class SoundPlayer {

    private static final String TAG = "SoundPlayer";
    private MediaPlayer activePlayer;

    public synchronized void playForSpecies(@NonNull Context context, @NonNull String species) {
        @RawRes int soundResId;
        if ("Cat".equalsIgnoreCase(species)) {
            soundResId = R.raw.cat_meow;
        } else if ("Dog".equalsIgnoreCase(species)) {
            soundResId = R.raw.dog_bark;
        } else {
            return;
        }
        Log.i(TAG, "Playing species audio for " + species + " (resId=" + soundResId + ")");
        playRawResource(context.getApplicationContext(), soundResId);
    }

    private synchronized void playRawResource(@NonNull Context appContext, @RawRes int resId) {
        stopAndRelease();

        MediaPlayer player = new MediaPlayer();
        try (AssetFileDescriptor afd = appContext.getResources().openRawResourceFd(resId)) {
            if (afd == null) {
                player.release();
                return;
            }
            player.setAudioAttributes(
                    new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
            );
            player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            player.setOnCompletionListener(this::releaseIfCurrent);
            player.setOnErrorListener((mp, what, extra) -> {
                releaseIfCurrent(mp);
                return true;
            });
            player.prepare();
            activePlayer = player;
            player.start();
        } catch (IOException | IllegalStateException e) {
            Log.w(TAG, "Unable to play species audio resource", e);
            try {
                player.release();
            } catch (Exception ignored) {
            }
            activePlayer = null;
        }
    }

    private synchronized void releaseIfCurrent(@NonNull MediaPlayer completed) {
        if (activePlayer == completed) {
            activePlayer = null;
        }
        try {
            completed.release();
        } catch (Exception ignored) {
        }
    }

    public synchronized void stopAndRelease() {
        if (activePlayer != null) {
            MediaPlayer toRelease = activePlayer;
            activePlayer = null;
            try {
                if (toRelease.isPlaying()) {
                    toRelease.stop();
                }
            } catch (IllegalStateException ignored) {
            }
            try {
                toRelease.release();
            } catch (Exception ignored) {
            }
        }
    }
}
