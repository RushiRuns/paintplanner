package com.paintplanner.app.presentation.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.databinding.BottomSheetEstimateFormBinding;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.paintplanner.app.utils.ToastUtils;

import java.util.ArrayList;
import java.util.List;

public class EstimateBottomSheetFragment extends BottomSheetDialogFragment {

    private BottomSheetEstimateFormBinding binding;
    private String selectedPainting = "";
    private String selectedRenovation = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = BottomSheetEstimateFormBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupBhkDropdown();
        setupServiceSelection();

        // Check if a service was passed from Dashboard
        if (getArguments() != null && getArguments().containsKey("selected_service")) {
            String selected = getArguments().getString("selected_service");
            preSelectService(selected);
        }

        binding.btnCalculate.setOnClickListener(v -> {
            String bhk = binding.spinnerBhk.getText().toString();
            String area = binding.etCarpetArea.getText() != null ? binding.etCarpetArea.getText().toString() : "0";
            
            if (bhk.isEmpty() || bhk.equals("Select BHK Type")) {
                ToastUtils.show(getContext(), "Please select BHK type");
                return;
            }

            if (selectedPainting.isEmpty() && selectedRenovation.isEmpty()) {
                ToastUtils.show(getContext(), "Please select at least one service");
                return;
            }

            saveTempData(bhk, area, selectedPainting, selectedRenovation);
            dismiss();
            
            try {
                Navigation.findNavController(requireActivity(), R.id.nav_host_fragment)
                        .navigate(R.id.action_dashboard_to_locationPicker);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private void saveTempData(String bhk, String area, String painting, String renovation) {
        android.content.SharedPreferences prefs = requireContext().getSharedPreferences("TempBooking", android.content.Context.MODE_PRIVATE);
        prefs.edit()
                .putString("bhk_type", bhk)
                .putString("carpet_area", area)
                .putString("painting", painting)
                .putString("home_renovation", renovation)
                .apply();
    }

    private void setupBhkDropdown() {
        String[] bhkTypes = {"1 RK","1 BHK", "2 BHK", "3 BHK", "4 BHK"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), R.layout.item_paint_dropdown, R.id.tv_paint_item, bhkTypes);
        binding.spinnerBhk.setAdapter(adapter);
    }

    private void setupServiceSelection() {
        // Tapping the Painting dropdown opens a multi-select dialog
        binding.etPaintingDropdown.setOnClickListener(v -> {
            if (binding.tilPainting.isEnabled()) showPaintingDialog();
        });
        binding.tilPainting.setEndIconOnClickListener(v -> {
            if (binding.tilPainting.isEnabled()) showPaintingDialog();
        });

        // Tapping the Renovation dropdown opens a multi-select dialog
        binding.etRenovationDropdown.setOnClickListener(v -> {
            if (binding.tilRenovation.isEnabled()) showRenovationDialog();
        });
        binding.tilRenovation.setEndIconOnClickListener(v -> {
            if (binding.tilRenovation.isEnabled()) showRenovationDialog();
        });
    }

    private void preSelectService(String serviceName) {
        if (serviceName == null) return;
        
        String[] paintingServices = {"Interior Painting", "Exterior Painting"};
        boolean isPainting = false;
        for (String s : paintingServices) {
            if (s.equalsIgnoreCase(serviceName)) {
                isPainting = true;
                break;
            }
        }
        
        if (isPainting) {
            selectedPainting = serviceName;
            binding.etPaintingDropdown.setText("1 Selected");
        } else {
            selectedRenovation = serviceName;
            binding.etRenovationDropdown.setText("1 Selected");
        }
        updateSummary();
    }

    private void showPaintingDialog() {
        String[] services = {"Interior Painting", "Exterior Painting"};
        boolean[] checkedItems = new boolean[services.length];
        
        // Restore previous selections
        for (int i = 0; i < services.length; i++) {
            if (selectedPainting.contains(services[i])) checkedItems[i] = true;
        }

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("Select Painting Services")
                .setMultiChoiceItems(services, checkedItems, (dialog, which, isChecked) -> {
                    checkedItems[which] = isChecked;
                })
                .setPositiveButton("Apply", (dialog, which) -> {
                    StringBuilder sb = new StringBuilder();
                    int count = 0;
                    for (int i = 0; i < services.length; i++) {
                        if (checkedItems[i]) {
                            if (sb.length() > 0) sb.append(", ");
                            sb.append(services[i]);
                            count++;
                        }
                    }
                    selectedPainting = sb.toString();
                    binding.etPaintingDropdown.setText(count > 0 ? count + " Selected" : "Select Painting");
                    updateSummary();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showRenovationDialog() {
        String[] services = {"POP Work", "Kitchen Renovation", "Kitchen Modular", "Electrical Work", "Tiles Work", "Fabrication Work", "Pigeon Net Fixing", "Internal Civil Work", "Carpentry Work"};
        boolean[] checkedItems = new boolean[services.length];

        // Restore previous selections
        for (int i = 0; i < services.length; i++) {
            if (selectedRenovation.contains(services[i])) checkedItems[i] = true;
        }

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("Select Renovation Services")
                .setMultiChoiceItems(services, checkedItems, (dialog, which, isChecked) -> {
                    checkedItems[which] = isChecked;
                })
                .setPositiveButton("Apply", (dialog, which) -> {
                    StringBuilder sb = new StringBuilder();
                    int count = 0;
                    for (int i = 0; i < services.length; i++) {
                        if (checkedItems[i]) {
                            if (sb.length() > 0) sb.append(", ");
                            sb.append(services[i]);
                            count++;
                        }
                    }
                    selectedRenovation = sb.toString();
                    binding.etRenovationDropdown.setText(count > 0 ? count + " Selected" : "Select Renovation");
                    updateSummary();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateSummary() {
        // Enable/Disable sections based on selection
        boolean hasPainting = !selectedPainting.isEmpty();
        boolean hasRenovation = !selectedRenovation.isEmpty();

        binding.tilRenovation.setEnabled(!hasPainting);
        binding.tilPainting.setEnabled(!hasRenovation);

        // Visually indicate disabled state by changing alpha
        binding.tilRenovation.setAlpha(hasPainting ? 0.5f : 1.0f);
        binding.tilPainting.setAlpha(hasRenovation ? 0.5f : 1.0f);

        StringBuilder summary = new StringBuilder();
        if (hasPainting) summary.append(selectedPainting);
        if (hasRenovation) {
            if (summary.length() > 0) summary.append(", ");
            summary.append(selectedRenovation);
        }
        binding.tvSelectedServicesSummary.setText(summary.length() > 0 ? summary.toString() : "No services selected");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
