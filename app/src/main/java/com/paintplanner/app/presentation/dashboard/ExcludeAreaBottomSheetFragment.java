package com.paintplanner.app.presentation.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import com.paintplanner.app.utils.ToastUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.paintplanner.app.R;
import com.paintplanner.app.databinding.BottomSheetExcludeAreaBinding;

public class ExcludeAreaBottomSheetFragment extends BottomSheetDialogFragment {

    public interface OnExclusionAddedListener {
        void onExclusionAdded(String type, String length, String width);
    }

    private BottomSheetExcludeAreaBinding binding;
    private String selectedType = "Door";
    private OnExclusionAddedListener listener;

    public void setOnExclusionAddedListener(OnExclusionAddedListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = BottomSheetExcludeAreaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupTypeSelection();

        binding.btnAddExclusion.setOnClickListener(v -> {
            String l = binding.etLength.getText() != null ? binding.etLength.getText().toString().trim() : "";
            String w = binding.etWidth.getText() != null ? binding.etWidth.getText().toString().trim() : "";
            
            if (l.isEmpty() || w.isEmpty()) {
                ToastUtils.show(getContext(), "Please enter dimensions");
                return;
            }
            
            if (listener != null) {
                listener.onExclusionAdded(selectedType, l, w);
            }
            dismiss();
        });
    }

    private void setupTypeSelection() {
        TextView[] types = {binding.typeWindow, binding.typeDoor, binding.typeTv, binding.typeOther};
        
        for (TextView tv : types) {
            tv.setOnClickListener(v -> {
                selectedType = tv.getText().toString();
                updateUI(types, tv);
            });
        }
        // Set Door as default selected
        updateUI(types, binding.typeDoor);
    }

    private void updateUI(TextView[] all, TextView selected) {
        for (TextView tv : all) {
            if (tv == selected) {
                tv.setTextColor(android.graphics.Color.parseColor("#0D9488")); // Teal
                tv.setBackgroundResource(R.drawable.bg_status_badge);
                tv.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#ECFDF5")));
                tv.setTypeface(null, android.graphics.Typeface.BOLD);
            } else {
                tv.setTextColor(android.graphics.Color.parseColor("#94A3B8")); // Grey
                tv.setBackgroundResource(0);
                tv.setBackgroundTintList(null);
                tv.setTypeface(null, android.graphics.Typeface.NORMAL);
            }
        }
    }
}
