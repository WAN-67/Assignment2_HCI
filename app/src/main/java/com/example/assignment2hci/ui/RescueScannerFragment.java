package com.example.assignment2hci.ui;

import android.content.ActivityNotFoundException;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.assignment2hci.R;
import com.example.assignment2hci.databinding.FragmentRescueScannerBinding;
import com.example.assignment2hci.media.ImageUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.io.IOException;

/**
 * Screen 1 (Rescue Scanner): allows uploading an image from the Android Photo Picker
 * or capturing a full-resolution camera image via FileProvider, then runs on-device TFLite inference.
 */
public class RescueScannerFragment extends Fragment {

    private static final String KEY_PENDING_CAMERA_URI = "pending_camera_uri";
    private static final String KEY_PENDING_CAMERA_FILE = "pending_camera_file";

    private FragmentRescueScannerBinding binding;
    private RescueViewModel viewModel;
    private AlertDialog activeDialog;

    @Nullable
    private Uri pendingCameraUri;
    @Nullable
    private String pendingCameraFilePath;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickMediaLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    viewModel.processImageUri(uri, false);
                } else {
                    viewModel.reportSelectionCancelled();
                }
            });

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                Uri capturedUri = pendingCameraUri;
                String capturedPath = pendingCameraFilePath;
                pendingCameraUri = null;
                pendingCameraFilePath = null;

                if (Boolean.TRUE.equals(success) && capturedUri != null) {
                    viewModel.processImageUri(capturedUri, true);
                } else {
                    if (capturedPath != null) {
                        // Best-effort cleanup of cancelled temporary camera output.
                        //noinspection ResultOfMethodCallIgnored
                        new File(capturedPath).delete();
                    }
                    viewModel.reportSelectionCancelled();
                }
            });

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            String uriString = savedInstanceState.getString(KEY_PENDING_CAMERA_URI);
            if (uriString != null && !uriString.isEmpty()) {
                pendingCameraUri = Uri.parse(uriString);
            }
            pendingCameraFilePath = savedInstanceState.getString(KEY_PENDING_CAMERA_FILE);
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentRescueScannerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(RescueViewModel.class);

        binding.btnUpload.setOnClickListener(v -> launchGalleryPicker());
        binding.btnCameraCapture.setOnClickListener(v -> launchCameraCapture());
        binding.btnTorch.setOnClickListener(v -> showTorchNotice());
        binding.btnDismissFeedback.setOnClickListener(v -> viewModel.dismissFeedbackMessages());

        setupBottomNavPrototypeHandlers();

        viewModel.getUiState().observe(getViewLifecycleOwner(), this::renderState);
    }

    private void launchGalleryPicker() {
        RescueUiState current = viewModel.getCurrentState();
        if (current != null && current.isProcessing()) {
            return;
        }
        viewModel.dismissFeedbackMessages();
        try {
            pickMediaLauncher.launch(
                    new PickVisualMediaRequest.Builder()
                            .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                            .build()
            );
        } catch (ActivityNotFoundException e) {
            viewModel.reportTransientError(getString(R.string.error_image_unreadable));
        }
    }

    private void launchCameraCapture() {
        RescueUiState current = viewModel.getCurrentState();
        if (current != null && current.isProcessing()) {
            return;
        }
        viewModel.dismissFeedbackMessages();
        try {
            File outputFile = ImageUtils.createCameraOutputFile(requireContext());
            String authority = requireContext().getPackageName() + ".fileprovider";
            Uri outputUri = FileProvider.getUriForFile(requireContext(), authority, outputFile);
            pendingCameraFilePath = outputFile.getAbsolutePath();
            pendingCameraUri = outputUri;
            takePictureLauncher.launch(outputUri);
        } catch (IOException | IllegalArgumentException e) {
            pendingCameraUri = null;
            pendingCameraFilePath = null;
            viewModel.reportTransientError(getString(R.string.error_camera_capture_failed));
        } catch (ActivityNotFoundException e) {
            pendingCameraUri = null;
            pendingCameraFilePath = null;
            viewModel.reportTransientError(getString(R.string.error_camera_unavailable));
        }
    }

    private void setupBottomNavPrototypeHandlers() {
        binding.navHome.setOnClickListener(v -> openDemoTab(DemoTabFragment.TAB_HOME));
        binding.navPlayground.setOnClickListener(v -> openDemoTab(DemoTabFragment.TAB_PLAYGROUND));
        binding.navShop.setOnClickListener(v -> openDemoTab(DemoTabFragment.TAB_SHOP));
        binding.navProfile.setOnClickListener(v -> openDemoTab(DemoTabFragment.TAB_PROFILE));
        binding.navSos.setOnClickListener(v -> binding.scrollScannerContent.smoothScrollTo(0, 0));
    }

    private void openDemoTab(@NonNull String tab) {
        getParentFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, DemoTabFragment.newInstance(tab))
                .commit();
    }

    private void showOutOfScopeTabDialog(@NonNull String tabName) {
        if (!isAdded()) {
            return;
        }
        dismissActiveDialog();
        activeDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.prototype_scope_title)
                .setMessage(getString(R.string.prototype_tab_message, tabName))
                .setPositiveButton(R.string.btn_dismiss, (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void showTorchNotice() {
        if (!isAdded()) {
            return;
        }
        dismissActiveDialog();
        activeDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.title_rescue_scanner)
                .setMessage(R.string.torch_prototype_notice)
                .setPositiveButton(R.string.btn_dismiss, (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void renderState(@Nullable RescueUiState state) {
        if (binding == null || state == null) {
            return;
        }

        boolean processing = state.isProcessing();
        binding.btnUpload.setEnabled(!processing);
        binding.btnCameraCapture.setEnabled(!processing);
        binding.btnCameraCapture.setAlpha(processing ? 0.55f : 1.0f);
        binding.layoutScannerPlaceholder.setVisibility(processing ? View.INVISIBLE : View.VISIBLE);
        binding.layoutAnalyzingOverlay.setVisibility(processing ? View.VISIBLE : View.GONE);
        binding.scannerOverlay.setScanningActive(processing);

        if (processing) {
            binding.tvAnalyzingMessage.setText(
                    state.getStatusMessage() != null
                            ? state.getStatusMessage()
                            : getString(R.string.analyzing_image)
            );
            binding.layoutFeedbackBanner.setVisibility(View.GONE);
            return;
        }

        String error = state.getErrorMessage();
        String status = state.getStatusMessage();
        if (error != null && !error.isEmpty()) {
            binding.layoutFeedbackBanner.setVisibility(View.VISIBLE);
            binding.layoutFeedbackBanner.setBackgroundResource(R.drawable.bg_error_banner);
            int errorColor = ContextCompat.getColor(requireContext(), R.color.paws_error_text);
            binding.tvFeedbackMessage.setText(error);
            binding.tvFeedbackMessage.setTextColor(errorColor);
            binding.btnDismissFeedback.setTextColor(errorColor);
        } else if (status != null && !status.isEmpty()) {
            binding.layoutFeedbackBanner.setVisibility(View.VISIBLE);
            binding.layoutFeedbackBanner.setBackgroundResource(R.drawable.bg_classification_card);
            int statusColor = ContextCompat.getColor(requireContext(), R.color.paws_text_primary);
            binding.tvFeedbackMessage.setText(status);
            binding.tvFeedbackMessage.setTextColor(statusColor);
            binding.btnDismissFeedback.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.paws_orange)
            );
        } else {
            binding.layoutFeedbackBanner.setVisibility(View.GONE);
        }
    }

    private void dismissActiveDialog() {
        if (activeDialog != null && activeDialog.isShowing()) {
            activeDialog.dismiss();
        }
        activeDialog = null;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (pendingCameraUri != null) {
            outState.putString(KEY_PENDING_CAMERA_URI, pendingCameraUri.toString());
        }
        if (pendingCameraFilePath != null) {
            outState.putString(KEY_PENDING_CAMERA_FILE, pendingCameraFilePath);
        }
    }

    @Override
    public void onDestroyView() {
        dismissActiveDialog();
        if (binding != null) {
            binding.scannerOverlay.setScanningActive(false);
        }
        binding = null;
        super.onDestroyView();
    }
}
