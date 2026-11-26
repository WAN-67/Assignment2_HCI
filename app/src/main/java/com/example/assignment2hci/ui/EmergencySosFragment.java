package com.example.assignment2hci.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.assignment2hci.databinding.FragmentEmergencySosBinding;

/**
 * Frontend demo flow for Emergency SOS:
 * Step 1: Request for Help -> Step 2: Searching -> Step 3: Volunteer Found -> Step 4: Volunteer Location.
 */
public class EmergencySosFragment extends Fragment {

    private FragmentEmergencySosBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int currentStep = 1;

    private final Runnable advanceToFoundRunnable = () -> {
        if (binding != null && currentStep == 2) {
            showStep(3);
        }
    };

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentEmergencySosBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.btnBack.setOnClickListener(v -> {
            if (currentStep == 4) {
                showStep(3);
            } else {
                getParentFragmentManager().popBackStack();
            }
        });

        binding.btnChangeLocation.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Demo location: Jalan SS 2/80, Petaling Jaya", Toast.LENGTH_SHORT).show());

        binding.btnSendSos.setOnClickListener(v -> {
            showStep(2);
            handler.removeCallbacks(advanceToFoundRunnable);
            handler.postDelayed(advanceToFoundRunnable, 1800L);
        });

        binding.layoutSosStep2.setOnClickListener(v -> {
            handler.removeCallbacks(advanceToFoundRunnable);
            showStep(3);
        });

        binding.btnViewVolunteerLocation.setOnClickListener(v -> showStep(4));
        binding.btnCancelSosRequest.setOnClickListener(v -> getParentFragmentManager().popBackStack());

        showStep(1);
    }

    private void showStep(int step) {
        currentStep = step;
        if (binding == null) {
            return;
        }
        binding.layoutSosStep1.setVisibility(step == 1 ? View.VISIBLE : View.GONE);
        binding.layoutSosStep2.setVisibility(step == 2 ? View.VISIBLE : View.GONE);
        binding.layoutSosStep3.setVisibility(step == 3 ? View.VISIBLE : View.GONE);
        binding.layoutSosStep4.setVisibility(step == 4 ? View.VISIBLE : View.GONE);
        binding.tvSosHeaderTitle.setText(step == 4 ? "Volunteer Location" : "Emergency SOS");
    }

    @Override
    public void onDestroyView() {
        handler.removeCallbacks(advanceToFoundRunnable);
        binding = null;
        super.onDestroyView();
    }
}
