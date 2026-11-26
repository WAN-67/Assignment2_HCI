package com.example.assignment2hci.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.assignment2hci.databinding.FragmentNearbySheltersBinding;

/**
 * Frontend demo screen for Nearby Shelters (Map + Clinic list).
 */
public class NearbySheltersFragment extends Fragment {

    private FragmentNearbySheltersBinding binding;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentNearbySheltersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnBack.setOnClickListener(v -> getParentFragmentManager().popBackStack());
        binding.btnDirections1.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Opening directions to Carriage Animal Clinic (1.8 KM)", Toast.LENGTH_SHORT).show());
        binding.btnDirections2.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Opening directions to PetPalace Animal Clinic (2.5 KM)", Toast.LENGTH_SHORT).show());
        binding.btnDirections3.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Opening directions to Hospital Haiwan (3.2 KM)", Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
