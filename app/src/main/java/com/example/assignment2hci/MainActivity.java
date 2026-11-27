package com.example.assignment2hci;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.example.assignment2hci.media.SampleGallerySeeder;
import com.example.assignment2hci.ui.AnimalConditionFragment;
import com.example.assignment2hci.ui.HelpSummaryFragment;
import com.example.assignment2hci.ui.RescueScannerFragment;
import com.example.assignment2hci.ui.RescueViewModel;

/**
 * Single-activity host for the three-screen PawsConnect Rescue functional prototype:
 * Rescue Scanner -> Animal Condition -> Help.
 */
public class MainActivity extends AppCompatActivity {

    private RescueViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        viewModel = new ViewModelProvider(this).get(RescueViewModel.class);
        SampleGallerySeeder.seedIfNeeded(getApplicationContext());

        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .setReorderingAllowed(true)
                    .replace(R.id.fragment_container, new RescueScannerFragment())
                    .commit();
        }

        viewModel.getNavigationEvent().observe(this, event -> {
            if (event == null) {
                return;
            }
            RescueViewModel.NavigationTarget target = event.getContentIfNotHandled();
            if (target != null) {
                handleNavigationTarget(target);
            }
        });
    }

    private void handleNavigationTarget(@NonNull RescueViewModel.NavigationTarget target) {
        FragmentManager fm = getSupportFragmentManager();
        Fragment current = fm.findFragmentById(R.id.fragment_container);

        switch (target) {
            case SCANNER_ROOT:
                fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
                if (!(current instanceof RescueScannerFragment)) {
                    fm.beginTransaction()
                            .setReorderingAllowed(true)
                            .replace(R.id.fragment_container, new RescueScannerFragment())
                            .commit();
                }
                break;

            case ANIMAL_CONDITION:
                if (!(current instanceof AnimalConditionFragment)) {
                    fm.beginTransaction()
                            .setReorderingAllowed(true)
                            .replace(R.id.fragment_container, new AnimalConditionFragment())
                            .addToBackStack("animal_condition")
                            .commit();
                }
                break;

            case HELP_SUMMARY:
                if (!(current instanceof HelpSummaryFragment)) {
                    fm.beginTransaction()
                            .setReorderingAllowed(true)
                            .replace(R.id.fragment_container, new HelpSummaryFragment())
                            .addToBackStack("help_summary")
                            .commit();
                }
                break;
        }
    }
}
