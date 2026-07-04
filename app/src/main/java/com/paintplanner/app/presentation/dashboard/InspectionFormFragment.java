package com.paintplanner.app.presentation.dashboard;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.data.remote.ApiClient;
import com.paintplanner.app.databinding.FragmentInspectionFormBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class InspectionFormFragment extends BaseFragment<FragmentInspectionFormBinding> {

    @Override
    protected FragmentInspectionFormBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        return FragmentInspectionFormBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        final boolean isContinue = getArguments() != null && getArguments().getBoolean("isContinue", false);
        // Handle back navigation for the entire header
        binding.header.setOnClickListener(v -> {
            if (isContinue) {
                android.os.Bundle b = new android.os.Bundle();
                if (getArguments() != null) b.putAll(getArguments());
                b.putBoolean("isContinue", true);
                Navigation.findNavController(v).navigate(R.id.action_inspectionForm_to_uploadImages, b);
            } else {
                Navigation.findNavController(v).navigateUp();
            }
        });
        binding.btnBack.setOnClickListener(v -> binding.header.performClick());

        setupSpinners();
        
        // This fragment is now strictly for Painting Inspection
        binding.layoutTimeline.setVisibility(View.VISIBLE);
        binding.tvPaintTypeHeader.setVisibility(View.VISIBLE);
        binding.tilPaintType.setVisibility(View.VISIBLE);
        binding.tvOngoingWorkHeader.setVisibility(View.VISIBLE);
        binding.tilOngoingWork.setVisibility(View.VISIBLE);
        
        // Hide Renovation specific question (deprecated in this fragment)
        binding.layoutRenovationWork.setVisibility(View.GONE);
        
        // Restore data from ViewModel if exists
        SharedInspectionViewModel viewModel = new androidx.lifecycle.ViewModelProvider(requireActivity()).get(SharedInspectionViewModel.class);
        viewModel.setLastStep("questionnaire");
        com.paintplanner.app.data.model.InspectionQuestionnaireRequest storedData = viewModel.getQuestionnaireData();
        if (storedData != null) {
            restoreData(storedData);
        }

        binding.btnSubmitQuestionnaire.setOnClickListener(v -> {
            if (validateForm()) {
                saveDataToViewModel();
            }
        });
    }

    private void saveDataToViewModel() {
        String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "1") : "1";
        String cleanId = enquiryId.replaceAll("[^0-9]", "");
        
        com.paintplanner.app.data.model.InspectionQuestionnaireRequest request = new com.paintplanner.app.data.model.InspectionQuestionnaireRequest();
        request.enquiryId = cleanId;
        request.bhkType = getArguments() != null ? getArguments().getString("bhkType", "") : "";
        
        // 1. Timeline
        int timelineId = binding.rgTimeline.getCheckedRadioButtonId();
        if (timelineId != -1) {
            android.widget.RadioButton rb = binding.getRoot().findViewById(timelineId);
            request.paintingTimeline = rb.getText().toString();
        }

        // 2. Paint Type & Ongoing Work
        request.existingPaintType = binding.spinnerPaintType.getText().toString();
        request.ongoingWork = binding.spinnerOngoingWork.getText().toString();
        request.workToBeDone = "N/A";

        // Save to ViewModel
        SharedInspectionViewModel viewModel = new androidx.lifecycle.ViewModelProvider(requireActivity()).get(SharedInspectionViewModel.class);
        viewModel.setQuestionnaireData(request);
        viewModel.setLastStep("bhk"); // Next step is BHK selection
        
        viewModel.persistToLocal(requireContext(), cleanId);

        // ALSO Save to Server immediately for resumption support
        binding.btnSubmitQuestionnaire.setEnabled(false);
        binding.btnSubmitQuestionnaire.setText("Saving...");
        
        ApiClient.getApiService().saveInspectionForm(request).enqueue(new Callback<com.paintplanner.app.data.model.AuthResponse>() {
            @Override
            public void onResponse(@NonNull Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Response<com.paintplanner.app.data.model.AuthResponse> response) {
                if (isAdded()) {
                    binding.btnSubmitQuestionnaire.setEnabled(true);
                    binding.btnSubmitQuestionnaire.setText("Save & Continue");
                    
                    ToastUtils.show(getContext(), "Progress saved");
                    android.os.Bundle nextArgs = new android.os.Bundle();
                    if (getArguments() != null) {
                        nextArgs.putAll(getArguments());
                    }
                    
                    Navigation.findNavController(binding.btnSubmitQuestionnaire).navigate(R.id.action_inspectionForm_to_inspectionBhk, nextArgs);
                }
            }

            @Override
            public void onFailure(@NonNull Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Throwable t) {
                if (isAdded()) {
                    binding.btnSubmitQuestionnaire.setEnabled(true);
                    binding.btnSubmitQuestionnaire.setText("Save & Continue");
                    // Still move forward even if sync fails, but warn user
                    ToastUtils.show(getContext(), "Local save only (Sync failed)");
                    android.os.Bundle nextArgs = new android.os.Bundle();
                    if (getArguments() != null) {
                        nextArgs.putAll(getArguments());
                    }
                    
                    Navigation.findNavController(binding.btnSubmitQuestionnaire).navigate(R.id.action_inspectionForm_to_inspectionBhk, nextArgs);
                }
            }
        });
    }

    private void restoreData(com.paintplanner.app.data.model.InspectionQuestionnaireRequest data) {
        if (data.paintingTimeline != null && binding.layoutTimeline.getVisibility() == View.VISIBLE) {
            for (int i = 0; i < binding.rgTimeline.getChildCount(); i++) {
                View child = binding.rgTimeline.getChildAt(i);
                if (child instanceof android.widget.RadioButton) {
                    android.widget.RadioButton rb = (android.widget.RadioButton) child;
                    if (data.paintingTimeline.equals(rb.getText().toString())) {
                        rb.setChecked(true);
                        break;
                    }
                }
            }
        }
        
        if (data.existingPaintType != null && binding.tilPaintType.getVisibility() == View.VISIBLE) {
            binding.spinnerPaintType.setText(data.existingPaintType, false);
        }
        
        if (data.ongoingWork != null && binding.tilOngoingWork.getVisibility() == View.VISIBLE) {
            binding.spinnerOngoingWork.setText(data.ongoingWork, false);
        }

        if (data.workToBeDone != null && binding.layoutRenovationWork.getVisibility() == View.VISIBLE) {
            binding.spinnerWorkDone.setText(data.workToBeDone, false);
        }
    }

    private void setupSpinners() {
        String[] paintTypes = {"Tractor Uno", "Tractor Emulsion", "Premium Emulsion", "Royal", "Exterior Paint Type", "Freshly constructed property"};
        ArrayAdapter<String> adapter1 = new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, paintTypes);
        binding.spinnerPaintType.setAdapter(adapter1);

        String[] workStatus = {"None", "Carpentry", "Electrical", "Plumbing", "Civil Work", "Cleaning"};
        ArrayAdapter<String> adapter2 = new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, workStatus);
        binding.spinnerOngoingWork.setAdapter(adapter2);
        
        String[] renovationWorks = {"POP Work", "Tiles Work", "Electrical Work", "Plumbing Work", "Civil Work", "Carpentry Work", "Painting Work", "Interior Design"};
        ArrayAdapter<String> adapter3 = new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, renovationWorks);
        binding.spinnerWorkDone.setAdapter(adapter3);
    }

    private boolean validateForm() {
        if (binding.layoutRenovationWork.getVisibility() == View.VISIBLE) {
            if (binding.spinnerWorkDone.getText().toString().isEmpty()) {
                ToastUtils.show(getContext(), "Please select work to be done");
                return false;
            }
            return true;
        }

        if (binding.layoutTimeline.getVisibility() == View.VISIBLE && binding.rgTimeline.getCheckedRadioButtonId() == -1) {
            ToastUtils.show(getContext(), "Please select timeline");
            return false;
        }

        if (binding.spinnerPaintType.getText().toString().isEmpty()) {
            ToastUtils.show(getContext(), "Please select existing paint type");
            return false;
        }

        if (binding.spinnerOngoingWork.getText().toString().isEmpty()) {
            ToastUtils.show(getContext(), "Please select ongoing work status");
            return false;
        }

        return true;
    }
}
