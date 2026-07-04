package com.paintplanner.app.presentation.dashboard;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentBankTransferBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

public class BankTransferFragment extends BaseFragment<FragmentBankTransferBinding> {

    @Override
    protected FragmentBankTransferBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        return FragmentBankTransferBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        
        setupBottomNav();
        updateBottomNav(R.id.nav_bank);

        binding.btnWithdraw.setOnClickListener(v -> {
            ToastUtils.show(getContext(), "Processing transfer...");
        });

        setupTransactions();
    }

    private void setupTransactions() {
        String[] dates = {"10 May", "08 May", "05 May"};
        String[] amounts = {"₹2,500", "₹1,800", "₹4,200"};
        
        for (int i = 0; i < dates.length; i++) {
            View item = getLayoutInflater().inflate(android.R.layout.simple_list_item_2, binding.layoutTransactions, false);
            ((TextView) item.findViewById(android.R.id.text1)).setText("Bank Transfer - " + dates[i]);
            ((TextView) item.findViewById(android.R.id.text2)).setText(amounts[i] + " • Completed");
            binding.layoutTransactions.addView(item);
        }
    }

    private void setupBottomNav() {
        binding.navBank.setOnClickListener(v -> { /* Already here */ });
        binding.navJobs.setOnClickListener(v -> {
            animateIconTap(v);
            Navigation.findNavController(v).navigate(R.id.action_bankTransfer_to_myJobs);
        });
        binding.navLeads.setOnClickListener(v -> {
            animateIconTap(v);
            Navigation.findNavController(v).navigate(R.id.action_bankTransfer_to_myLeads);
        });
    }

    private void animateIconTap(View view) {
        view.animate().scaleX(0.85f).scaleY(0.85f).setDuration(100).withEndAction(() -> 
            view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(200).start()).start();
    }


    private void updateBottomNav(int selectedId) {
        updateNavItem(binding.navBank, binding.textBank, selectedId == R.id.nav_bank);
        updateNavItem(binding.navJobs, binding.textJobs, selectedId == R.id.nav_jobs);
        updateNavItem(binding.navLeads, binding.textLeads, selectedId == R.id.nav_leads);
    }

    private void updateNavItem(LinearLayout layout, TextView text, boolean isSelected) {
        layout.setBackgroundResource(isSelected ? R.drawable.bg_toggle_selected : 0);
        text.setTextColor(isSelected ? android.graphics.Color.WHITE : getResources().getColor(R.color.learn_text_grey, null));
    }
}
