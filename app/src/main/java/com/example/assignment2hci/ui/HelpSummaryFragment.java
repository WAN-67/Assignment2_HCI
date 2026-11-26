package com.example.assignment2hci.ui;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.assignment2hci.R;
import com.example.assignment2hci.databinding.FragmentHelpSummaryBinding;
import com.example.assignment2hci.media.ImageUtils;
import com.example.assignment2hci.model.AnimalCondition;
import com.example.assignment2hci.model.PredictionResult;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Screen 3 (Help / Classification Summary): shows the carried-over animal photo,
 * predicted species & breed, user-selected condition, and honest prototype action notices
 * for Find and SOS (outside scope of the current three-screen prototype).
 */
public class HelpSummaryFragment extends Fragment {

    private FragmentHelpSummaryBinding binding;
    private RescueViewModel viewModel;
    private AlertDialog activeDialog;

    @Nullable
    private String loadedImagePath;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentHelpSummaryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(RescueViewModel.class);

        if (!viewModel.validateRestorableResultOrRecover()) {
            return;
        }

        binding.btnBack.setOnClickListener(v -> getParentFragmentManager().popBackStack());
        binding.btnFind.setOnClickListener(v -> getParentFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new NearbySheltersFragment())
                .addToBackStack(null)
                .commit());
        binding.btnSos.setOnClickListener(v -> getParentFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new EmergencySosFragment())
                .addToBackStack(null)
                .commit());
        binding.btnScanAnother.setOnClickListener(v -> viewModel.beginNewScan());

        viewModel.getUiState().observe(getViewLifecycleOwner(), this::renderState);
    }

    private void renderState(@Nullable RescueUiState state) {
        if (binding == null || state == null) {
            return;
        }
        PredictionResult prediction = state.getPrediction();
        AnimalCondition condition = state.getSelectedCondition();
        String imagePath = state.getImageFilePath();

        if (prediction == null || imagePath == null) {
            return;
        }

        if (condition == null) {
            getParentFragmentManager().popBackStack();
            return;
        }

        if (!imagePath.equals(loadedImagePath)) {
            Bitmap preview = ImageUtils.decodePreviewFromFile(imagePath, ImageUtils.MAX_PREVIEW_DIMENSION);
            if (preview == null) {
                viewModel.validateRestorableResultOrRecover();
                return;
            }
            binding.ivHelpPreview.setImageBitmap(preview);
            loadedImagePath = imagePath;
        }

        String displaySpecies = prediction.isDetected() ? prediction.getSpecies() : "Not Detected!";
        String displayBreed = prediction.isDetected() ? prediction.getFormattedBreedName() : "Not Detected!";
        binding.tvHelpSpecies.setText(
                getString(R.string.label_species_value, displaySpecies)
        );
        binding.tvHelpBreed.setText(
                getString(R.string.label_breed_value, displayBreed)
        );
        binding.tvHelpCondition.setText(
                getString(R.string.label_condition_value, condition.getDisplayLabel())
        );
    }

    private void showPrototypeNotice(@StringRes int messageResId) {
        if (!isAdded()) {
            return;
        }
        dismissActiveDialog();
        activeDialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.prototype_scope_title)
                .setMessage(messageResId)
                .setPositiveButton(R.string.btn_dismiss, (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void dismissActiveDialog() {
        if (activeDialog != null && activeDialog.isShowing()) {
            activeDialog.dismiss();
        }
        activeDialog = null;
    }

    @Override
    public void onDestroyView() {
        dismissActiveDialog();
        if (binding != null) {
            binding.ivHelpPreview.setImageDrawable(null);
        }
        loadedImagePath = null;
        binding = null;
        super.onDestroyView();
    }
}
