package com.example.assignment2hci.ui;

import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import com.example.assignment2hci.R;
import com.example.assignment2hci.media.ImageUtils;
import com.example.assignment2hci.media.SoundPlayer;
import com.example.assignment2hci.ml.BreedClassifier;
import com.example.assignment2hci.model.AnimalCondition;
import com.example.assignment2hci.model.PredictionResult;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Shared ViewModel coordinating on-device inference, condition selection, audio feedback,
 * and configuration/process-state survival across the three PawsConnect rescue screens.
 */
public class RescueViewModel extends AndroidViewModel {

    private static final String TAG = "RescueViewModel";

    public enum NavigationTarget {
        SCANNER_ROOT,
        ANIMAL_CONDITION,
        HELP_SUMMARY
    }

    private static final String KEY_IMAGE_PATH = "state_image_path";
    private static final String KEY_RAW_BREED = "state_raw_breed";
    private static final String KEY_FORMATTED_BREED = "state_formatted_breed";
    private static final String KEY_SPECIES = "state_species";
    private static final String KEY_CONFIDENCE = "state_confidence";
    private static final String KEY_INFERENCE_MS = "state_inference_ms";
    private static final String KEY_CONDITION = "state_condition";
    private static final String KEY_CLASSIFICATION_SEQ = "state_classification_seq";
    private static final String KEY_LAST_AUTO_PLAYED_SEQ = "state_last_auto_played_seq";

    private final SavedStateHandle savedStateHandle;
    private final MutableLiveData<RescueUiState> uiStateLiveData;
    private final MutableLiveData<Event<NavigationTarget>> navigationEvent = new MutableLiveData<>();
    private final ExecutorService inferenceExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final SoundPlayer soundPlayer = new SoundPlayer();
    private final AtomicLong requestCounter = new AtomicLong(0L);
    private final Object classifierLock = new Object();

    private BreedClassifier classifier;

    public RescueViewModel(@NonNull Application application, @NonNull SavedStateHandle savedStateHandle) {
        super(application);
        this.savedStateHandle = savedStateHandle;
        this.uiStateLiveData = new MutableLiveData<>(restoreUiStateFromSavedHandle());
    }

    @NonNull
    public LiveData<RescueUiState> getUiState() {
        return uiStateLiveData;
    }

    @NonNull
    public LiveData<Event<NavigationTarget>> getNavigationEvent() {
        return navigationEvent;
    }

    @Nullable
    public RescueUiState getCurrentState() {
        return uiStateLiveData.getValue();
    }

    public void processImageUri(@NonNull Uri uri, boolean fromCamera) {
        RescueUiState current = getCurrentState();
        if (current != null && current.isProcessing()) {
            return;
        }

        final long requestId = requestCounter.incrementAndGet();
        clearClassificationFromSavedHandle();
        soundPlayer.stopAndRelease();

        uiStateLiveData.setValue(new RescueUiState(
                null,
                null,
                null,
                true,
                null,
                getApplication().getString(R.string.analyzing_image),
                readLong(KEY_CLASSIFICATION_SEQ, 0L)
        ));

        final Context appContext = getApplication().getApplicationContext();
        inferenceExecutor.execute(() -> {
            Bitmap previewBitmap = null;
            try {
                ImageUtils.DecodedImageResult decoded = ImageUtils.decodeAndPersistUri(appContext, uri);
                previewBitmap = decoded.getPreviewBitmap();

                BreedClassifier activeClassifier = getOrCreateClassifier(appContext);
                PredictionResult prediction = activeClassifier.classifyBitmap(previewBitmap);

                if (requestCounter.get() != requestId) {
                    return;
                }

                final String storedPath = decoded.getFilePath();
                mainHandler.post(() -> {
                    if (requestCounter.get() != requestId) {
                        return;
                    }
                    long nextSeq = readLong(KEY_CLASSIFICATION_SEQ, 0L) + 1L;
                    persistSuccessfulClassification(storedPath, prediction, nextSeq);
                    uiStateLiveData.setValue(new RescueUiState(
                            storedPath,
                            prediction,
                            null,
                            false,
                            null,
                            null,
                            nextSeq
                    ));
                    navigationEvent.setValue(new Event<>(NavigationTarget.ANIMAL_CONDITION));
                });
            } catch (IOException e) {
                Log.w(TAG, "Image decoding failed for uri=" + uri, e);
                postFailure(requestId, appContext.getString(
                        fromCamera ? R.string.error_camera_capture_failed : R.string.error_image_unreadable
                ));
            } catch (Throwable t) {
                Log.e(TAG, "On-device inference failed", t);
                String reason = t.getMessage();
                if (reason == null || reason.trim().isEmpty()) {
                    reason = t.getClass().getSimpleName();
                }
                postFailure(requestId, appContext.getString(R.string.error_inference_failed, reason));
            } finally {
                if (previewBitmap != null && !previewBitmap.isRecycled()) {
                    previewBitmap.recycle();
                }
            }
        });
    }

    public void reportSelectionCancelled() {
        RescueUiState current = getCurrentState();
        if (current != null && current.isProcessing()) {
            return;
        }
        String cancelled = getApplication().getString(R.string.status_cancelled);
        if (current == null) {
            uiStateLiveData.setValue(new RescueUiState(null, null, null, false, null, cancelled, 0L));
            return;
        }
        uiStateLiveData.setValue(new RescueUiState(
                current.getImageFilePath(),
                current.getPrediction(),
                current.getSelectedCondition(),
                false,
                null,
                cancelled,
                current.getClassificationSequenceId()
        ));
    }

    public void reportTransientError(@NonNull String errorMessage) {
        RescueUiState current = getCurrentState();
        if (current != null && current.isProcessing()) {
            return;
        }
        if (current == null) {
            uiStateLiveData.setValue(new RescueUiState(null, null, null, false, errorMessage, null, 0L));
            return;
        }
        uiStateLiveData.setValue(new RescueUiState(
                current.getImageFilePath(),
                current.getPrediction(),
                current.getSelectedCondition(),
                false,
                errorMessage,
                null,
                current.getClassificationSequenceId()
        ));
    }

    public void dismissFeedbackMessages() {
        RescueUiState current = getCurrentState();
        if (current == null) {
            return;
        }
        if (current.getErrorMessage() == null && current.getStatusMessage() == null) {
            return;
        }
        uiStateLiveData.setValue(new RescueUiState(
                current.getImageFilePath(),
                current.getPrediction(),
                current.getSelectedCondition(),
                current.isProcessing(),
                null,
                null,
                current.getClassificationSequenceId()
        ));
    }

    public void selectCondition(@NonNull AnimalCondition condition) {
        RescueUiState current = getCurrentState();
        if (current == null || current.getPrediction() == null) {
            return;
        }
        savedStateHandle.set(KEY_CONDITION, condition.name());
        uiStateLiveData.setValue(new RescueUiState(
                current.getImageFilePath(),
                current.getPrediction(),
                condition,
                false,
                null,
                null,
                current.getClassificationSequenceId()
        ));
    }

    public void navigateToHelpSummaryIfReady() {
        RescueUiState current = getCurrentState();
        if (current == null || current.getPrediction() == null || current.getSelectedCondition() == null) {
            return;
        }
        navigationEvent.setValue(new Event<>(NavigationTarget.HELP_SUMMARY));
    }

    public void playSpeciesSoundIfNewSequence(@NonNull Context context) {
        RescueUiState current = getCurrentState();
        if (current == null || current.getPrediction() == null) {
            return;
        }
        long currentSeq = current.getClassificationSequenceId();
        long lastPlayedSeq = readLong(KEY_LAST_AUTO_PLAYED_SEQ, 0L);
        if (currentSeq > 0L && currentSeq != lastPlayedSeq) {
            savedStateHandle.set(KEY_LAST_AUTO_PLAYED_SEQ, currentSeq);
            soundPlayer.playForSpecies(context, current.getPrediction().getSpecies());
        }
    }

    public void replaySpeciesSound(@NonNull Context context) {
        RescueUiState current = getCurrentState();
        if (current == null || current.getPrediction() == null) {
            return;
        }
        soundPlayer.playForSpecies(context, current.getPrediction().getSpecies());
    }

    public void stopAudio() {
        soundPlayer.stopAndRelease();
    }

    public void beginNewScan() {
        requestCounter.incrementAndGet();
        soundPlayer.stopAndRelease();
        clearClassificationFromSavedHandle();
        ImageUtils.clearStoredCaptures(getApplication().getApplicationContext());
        uiStateLiveData.setValue(new RescueUiState(
                null,
                null,
                null,
                false,
                null,
                null,
                readLong(KEY_CLASSIFICATION_SEQ, 0L)
        ));
        navigationEvent.setValue(new Event<>(NavigationTarget.SCANNER_ROOT));
    }

    public boolean validateRestorableResultOrRecover() {
        RescueUiState current = getCurrentState();
        boolean valid = current != null
                && current.getPrediction() != null
                && current.getImageFilePath() != null
                && new File(current.getImageFilePath()).isFile();
        if (valid) {
            return true;
        }

        soundPlayer.stopAndRelease();
        clearClassificationFromSavedHandle();
        String recoveryMessage = getApplication().getString(R.string.error_session_photo_missing);
        uiStateLiveData.setValue(new RescueUiState(
                null,
                null,
                null,
                false,
                recoveryMessage,
                null,
                readLong(KEY_CLASSIFICATION_SEQ, 0L)
        ));
        navigationEvent.setValue(new Event<>(NavigationTarget.SCANNER_ROOT));
        return false;
    }

    @NonNull
    private BreedClassifier getOrCreateClassifier(@NonNull Context appContext) throws IOException {
        synchronized (classifierLock) {
            if (classifier == null) {
                classifier = new BreedClassifier(appContext.getAssets());
            }
            return classifier;
        }
    }

    private void postFailure(long requestId, @NonNull String message) {
        mainHandler.post(() -> {
            if (requestCounter.get() != requestId) {
                return;
            }
            uiStateLiveData.setValue(new RescueUiState(
                    null,
                    null,
                    null,
                    false,
                    message,
                    null,
                    readLong(KEY_CLASSIFICATION_SEQ, 0L)
            ));
        });
    }

    private void persistSuccessfulClassification(
            @NonNull String storedPath,
            @NonNull PredictionResult prediction,
            long sequenceId
    ) {
        savedStateHandle.set(KEY_IMAGE_PATH, storedPath);
        savedStateHandle.set(KEY_RAW_BREED, prediction.getRawBreedKey());
        savedStateHandle.set(KEY_FORMATTED_BREED, prediction.getFormattedBreedName());
        savedStateHandle.set(KEY_SPECIES, prediction.getSpecies());
        savedStateHandle.set(KEY_CONFIDENCE, prediction.getConfidenceScore());
        savedStateHandle.set(KEY_INFERENCE_MS, prediction.getInferenceTimeMs());
        savedStateHandle.remove(KEY_CONDITION);
        savedStateHandle.set(KEY_CLASSIFICATION_SEQ, sequenceId);
    }

    private void clearClassificationFromSavedHandle() {
        savedStateHandle.remove(KEY_IMAGE_PATH);
        savedStateHandle.remove(KEY_RAW_BREED);
        savedStateHandle.remove(KEY_FORMATTED_BREED);
        savedStateHandle.remove(KEY_SPECIES);
        savedStateHandle.remove(KEY_CONFIDENCE);
        savedStateHandle.remove(KEY_INFERENCE_MS);
        savedStateHandle.remove(KEY_CONDITION);
    }

    @NonNull
    private RescueUiState restoreUiStateFromSavedHandle() {
        String imagePath = savedStateHandle.get(KEY_IMAGE_PATH);
        String rawBreed = savedStateHandle.get(KEY_RAW_BREED);
        String formattedBreed = savedStateHandle.get(KEY_FORMATTED_BREED);
        String species = savedStateHandle.get(KEY_SPECIES);
        Float confidence = savedStateHandle.get(KEY_CONFIDENCE);
        Long inferenceMs = savedStateHandle.get(KEY_INFERENCE_MS);
        AnimalCondition condition = AnimalCondition.fromName(savedStateHandle.get(KEY_CONDITION));
        long seq = readLong(KEY_CLASSIFICATION_SEQ, 0L);

        PredictionResult restoredPrediction = null;
        if (rawBreed != null && formattedBreed != null && species != null) {
            restoredPrediction = new PredictionResult(
                    rawBreed,
                    formattedBreed,
                    species,
                    confidence != null ? confidence : 0f,
                    inferenceMs != null ? inferenceMs : 0L
            );
        }

        if (restoredPrediction == null || imagePath == null || !new File(imagePath).isFile()) {
            return new RescueUiState(null, null, null, false, null, null, seq);
        }
        return new RescueUiState(imagePath, restoredPrediction, condition, false, null, null, seq);
    }

    private long readLong(@NonNull String key, long defaultValue) {
        Long value = savedStateHandle.get(key);
        return value != null ? value : defaultValue;
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        soundPlayer.stopAndRelease();
        inferenceExecutor.shutdownNow();
        synchronized (classifierLock) {
            if (classifier != null) {
                classifier.close();
                classifier = null;
            }
        }
    }
}
