package com.paintplanner.app.presentation.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.RadioButton;

import androidx.annotation.NonNull;
import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.data.model.AuthResponse;
import com.paintplanner.app.data.model.InspectionQuestionnaireRequest;
import com.paintplanner.app.data.remote.ApiClient;
import com.paintplanner.app.databinding.FragmentRenovationQuestionnaireBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RenovationQuestionnaireFragment extends BaseFragment<FragmentRenovationQuestionnaireBinding> {

    private SharedInspectionViewModel viewModel;

    @Override
    protected FragmentRenovationQuestionnaireBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        return FragmentRenovationQuestionnaireBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        viewModel = new androidx.lifecycle.ViewModelProvider(requireActivity()).get(SharedInspectionViewModel.class);

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.header.setOnClickListener(v -> binding.btnBack.performClick());

        setupSpinner();

        // Restore data if available
        InspectionQuestionnaireRequest stored = viewModel.getQuestionnaireData();
        if (stored != null) {
            restoreData(stored);
        }

        binding.btnSubmit.setOnClickListener(v -> {
            if (validateForm()) {
                saveData();
            }
        });
    }

    private void setupSpinner() {
        String[] renovationWorks = {
            "POP Work", "Kitchen Renovation", "Kitchen Modular", "Electrical Work", 
            "Tiles Work", "Fabrication Work", "Pigeon Net Fixing", "Internal Civil Work", 
            "Carpentry Work"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, renovationWorks);
        binding.spinnerWorkDone.setAdapter(adapter);
    }

    private boolean validateForm() {
        if (binding.rgTimeline.getCheckedRadioButtonId() == -1) {
            ToastUtils.show(getContext(), "Please select timeline");
            return false;
        }
        if (binding.spinnerWorkDone.getText().toString().isEmpty()) {
            binding.tilWorkDone.setError("Required");
            return false;
        }
        binding.tilWorkDone.setError(null);
        return true;
    }

    private void restoreData(InspectionQuestionnaireRequest data) {
        if (data.paintingTimeline != null) {
            for (int i = 0; i < binding.rgTimeline.getChildCount(); i++) {
                View v = binding.rgTimeline.getChildAt(i);
                if (v instanceof RadioButton) {
                    RadioButton rb = (RadioButton) v;
                    if (rb.getText().toString().equals(data.paintingTimeline)) {
                        rb.setChecked(true);
                        break;
                    }
                }
            }
        }
        if (data.workToBeDone != null) {
            binding.spinnerWorkDone.setText(data.workToBeDone, false);
        }
    }

    private void saveData() {
        String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "1") : "1";
        String cleanId = enquiryId.replaceAll("[^0-9]", "");

        InspectionQuestionnaireRequest request = new InspectionQuestionnaireRequest();
        request.enquiryId = cleanId;
        request.bhkType = getArguments() != null ? getArguments().getString("bhkType", "") : "Renovation";
        
        int selectedId = binding.rgTimeline.getCheckedRadioButtonId();
        if (selectedId != -1) {
            RadioButton rb = binding.getRoot().findViewById(selectedId);
            request.paintingTimeline = rb.getText().toString();
        }
        
        request.workToBeDone = binding.spinnerWorkDone.getText().toString();
        request.existingPaintType = "N/A";
        request.ongoingWork = "N/A";

        viewModel.setQuestionnaireData(request);
        viewModel.setLastStep("renovation_addons");
        viewModel.persistToLocal(requireContext(), cleanId);

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnSubmit.setEnabled(false);

        ApiClient.getApiService().saveInspectionForm(request).enqueue(new Callback<AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                if (isAdded()) {
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnSubmit.setEnabled(true);
                    
                    Bundle nextArgs = new Bundle();
                    if (getArguments() != null) nextArgs.putAll(getArguments());
                    nextArgs.putBoolean("isRenovation", true);
                    nextArgs.putString("workDone", request.workToBeDone);
                    
                    Navigation.findNavController(binding.btnSubmit).navigate(R.id.paintingAddonsFragment, nextArgs);
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                if (isAdded()) {
                    binding.progressBar.setVisibility(View.GONE);
                    binding.btnSubmit.setEnabled(true);
                    ToastUtils.show(getContext(), "Local save only (Sync failed)");
                    
                    Bundle nextArgs = new Bundle();
                    if (getArguments() != null) nextArgs.putAll(getArguments());
                    nextArgs.putBoolean("isRenovation", true);
                    nextArgs.putString("workDone", request.workToBeDone);
                    
                    Navigation.findNavController(binding.btnSubmit).navigate(R.id.paintingAddonsFragment, nextArgs);
                }
            }
        });
    }
}
