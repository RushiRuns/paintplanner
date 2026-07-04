package com.paintplanner.app.presentation.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentInspectionBhkBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

public class InspectionBhkFragment extends BaseFragment<FragmentInspectionBhkBinding> {

    @Override
    protected FragmentInspectionBhkBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        return FragmentInspectionBhkBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        SharedInspectionViewModel viewModel = new androidx.lifecycle.ViewModelProvider(requireActivity()).get(SharedInspectionViewModel.class);
        viewModel.setLastStep("bhk");
        final boolean isContinue = getArguments() != null && getArguments().getBoolean("isContinue", false);

        // Handle back navigation for the entire header
        binding.header.setOnClickListener(v -> {
            if (isContinue) {
                // In Continue flow, "Back" should go to the previous step (Inspection Form)
                Bundle b = new Bundle();
                if (getArguments() != null) b.putAll(getArguments());
                b.putBoolean("isContinue", true);
                Navigation.findNavController(v).navigate(R.id.inspectionFormFragment, b);
            } else {
                // User requested that on BHK selection page, Back should go direct to Job Details
                boolean handled = false;
                try {
                    // Try popping back to Partner Job Details
                    handled = Navigation.findNavController(v).popBackStack(R.id.partnerJobDetailsFragment, false);
                    if (!handled) {
                        // Try popping back to My Job Details
                        handled = Navigation.findNavController(v).popBackStack(R.id.myJobDetailsFragment, false);
                    }
                } catch (Exception ignored) {}
                
                if (!handled) {
                    Navigation.findNavController(v).navigateUp();
                }
            }
        });

        binding.btnBack.setOnClickListener(v -> binding.header.performClick());

        binding.btnContinueBhk.setOnClickListener(v -> {
            int selectedId = binding.rgBhkSelection.getCheckedRadioButtonId();
            if (selectedId == -1) {
                ToastUtils.show(getContext(), "Please select apartment type");
                return;
            }

            String bhkType = "";
            if (selectedId == R.id.rb_1rk) bhkType = "1 RK";
            else if (selectedId == R.id.rb_1bhk) bhkType = "1 BHK";
            else if (selectedId == R.id.rb_2bhk) bhkType = "2 BHK";
            else if (selectedId == R.id.rb_3bhk) bhkType = "3 BHK";
            else if (selectedId == R.id.rb_4bhk) bhkType = "4 BHK";

            // If BHK type changed, clear the existing room list to force a refresh in the next screen
            if (viewModel.getBhkType() != null && !viewModel.getBhkType().equals(bhkType)) {
                viewModel.getRoomConfigList().clear();
                viewModel.getAllRoomData().clear();
            }

            viewModel.setBhkType(bhkType);
            viewModel.setLastStep("measurement"); // Next step is measurement
            String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
            if (!enquiryId.isEmpty()) {
                viewModel.persistToLocal(requireContext(), enquiryId.replaceAll("[^0-9]", ""));
            }

            android.os.Bundle bundle = new android.os.Bundle();
            if (getArguments() != null) {
                bundle.putAll(getArguments());
            }
            bundle.putString("bhkType", bhkType);
            
            Navigation.findNavController(v).navigate(R.id.action_inspectionBhk_to_inspectionMeasurement, bundle);
        });
    }
}
