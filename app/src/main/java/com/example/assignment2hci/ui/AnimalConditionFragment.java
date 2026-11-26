package com.example.assignment2hci.ui;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.assignment2hci.R;
import com.example.assignment2hci.databinding.FragmentAnimalConditionBinding;
import com.example.assignment2hci.media.ImageUtils;
import com.example.assignment2hci.model.AnimalCondition;
import com.example.assignment2hci.model.PredictionResult;

/**
 * Screen 2 (Animal Condition): displays the undistorted selected/captured photo,
 * on-device species & breed prediction, species-matched audio playback + replay,
 * and three accessible condition options before proceeding to Help.
 */
public class AnimalConditionFragment extends Fragment {

    private FragmentAnimalConditionBinding binding;
    private RescueViewModel viewModel;

    @Nullable
    private String loadedImagePath;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentAnimalConditionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(RescueViewModel.class);

        if (!viewModel.validateRestorableResultOrRecover()) {
            return;
        }

        binding.btnBack.setOnClickListener(v -> {
            viewModel.stopAudio();
            getParentFragmentManager().popBackStack();
        });

        binding.btnReplaySound.setOnClickListener(v ->
                viewModel.replaySpeciesSound(requireContext()));

        binding.optionInjured.setOnClickListener(v ->
                viewModel.selectCondition(AnimalCondition.INJURED));
        binding.optionHealthy.setOnClickListener(v ->
                viewModel.selectCondition(AnimalCondition.HEALTHY));
        binding.optionUnsure.setOnClickListener(v ->
                viewModel.selectCondition(AnimalCondition.UNSURE));

        binding.btnNext.setOnClickListener(v -> viewModel.navigateToHelpSummaryIfReady());

        viewModel.getUiState().observe(getViewLifecycleOwner(), this::renderState);
    }

    private void renderState(@Nullable RescueUiState state) {
        if (binding == null || state == null) {
            return;
        }
        PredictionResult prediction = state.getPrediction();
        String imagePath = state.getImageFilePath();
        if (prediction == null || imagePath == null) {
            return;
        }

        if (!imagePath.equals(loadedImagePath)) {
            Bitmap preview = ImageUtils.decodePreviewFromFile(imagePath, ImageUtils.MAX_PREVIEW_DIMENSION);
            if (preview == null) {
                viewModel.validateRestorableResultOrRecover();
                return;
            }
            binding.ivAnimalPreview.setImageBitmap(preview);
            loadedImagePath = imagePath;
        }

        if (prediction.isDetected()) {
            binding.tvAnimalDetectedLabel.setText(R.string.label_animal_detected);
            binding.tvAnimalDetectedLabel.setTextColor(
                    androidx.core.content.ContextCompat.getColor(requireContext(), R.color.paws_text_primary)
            );
            binding.tvSpeciesValue.setText(
                    getString(R.string.label_species_value, prediction.getSpecies())
            );
            binding.tvBreedValue.setText(
                    getString(R.string.label_breed_value, prediction.getFormattedBreedName())
            );
            binding.btnReplaySound.setVisibility(View.VISIBLE);
            binding.btnReplaySound.setText(getReplayButtonLabel(prediction.getSpecies()));
            viewModel.playSpeciesSoundIfNewSequence(requireContext());
        } else {
            binding.tvAnimalDetectedLabel.setText("Not Detected!");
            binding.tvAnimalDetectedLabel.setTextColor(
                    androidx.core.content.ContextCompat.getColor(requireContext(), R.color.paws_red_sos)
            );
            binding.tvSpeciesValue.setText(
                    getString(R.string.label_species_value, "Not Detected!")
            );
            binding.tvBreedValue.setText(
                    getString(R.string.label_breed_value, "Not Detected!")
            );
            binding.btnReplaySound.setVisibility(View.GONE);
        }

        AnimalCondition selected = state.getSelectedCondition();
        updateConditionOption(
                binding.optionInjured,
                binding.tvStateInjured,
                binding.ivCheckInjured,
                getString(R.string.condition_injured),
                selected == AnimalCondition.INJURED
        );
        updateConditionOption(
                binding.optionHealthy,
                binding.tvStateHealthy,
                binding.ivCheckHealthy,
                getString(R.string.condition_healthy),
                selected == AnimalCondition.HEALTHY
        );
        updateConditionOption(
                binding.optionUnsure,
                binding.tvStateUnsure,
                binding.ivCheckUnsure,
                getString(R.string.condition_unsure),
                selected == AnimalCondition.UNSURE
        );

        boolean hasCondition = selected != null;
        binding.btnNext.setEnabled(hasCondition);
        binding.tvConditionHelper.setText(
                hasCondition
                        ? getString(R.string.condition_selected_state, selected.getDisplayLabel())
                        : getString(R.string.condition_required_hint)
        );
    }

    private void updateConditionOption(
            @NonNull View container,
            @NonNull TextView stateText,
            @NonNull ImageView checkIcon,
            @NonNull String label,
            boolean selected
    ) {
        container.setSelected(selected);
        stateText.setVisibility(selected ? View.VISIBLE : View.GONE);
        checkIcon.setVisibility(selected ? View.VISIBLE : View.GONE);
        container.setContentDescription(
                selected
                        ? getString(R.string.condition_selected_state, label)
                        : label
        );
    }

    @NonNull
    private String getReplayButtonLabel(@NonNull String species) {
        if ("Cat".equalsIgnoreCase(species)) {
            return getString(R.string.btn_replay_cat);
        }
        if ("Dog".equalsIgnoreCase(species)) {
            return getString(R.string.btn_replay_dog);
        }
        return getString(R.string.btn_replay_generic);
    }

    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.ivAnimalPreview.setImageDrawable(null);
        }
        loadedImagePath = null;
        binding = null;
        super.onDestroyView();
    }
}
