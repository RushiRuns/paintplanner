package com.paintplanner.app.presentation.dashboard;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.paintplanner.app.data.model.DashboardOption;
import com.paintplanner.app.databinding.ItemDashboardOptionBinding;

import java.util.List;

public class DashboardAdapter extends RecyclerView.Adapter<DashboardAdapter.ViewHolder> {

    private final List<DashboardOption> options;
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(DashboardOption option);
    }

    public DashboardAdapter(List<DashboardOption> options, OnItemClickListener listener) {
        this.options = options;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemDashboardOptionBinding binding = ItemDashboardOptionBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DashboardOption option = options.get(position);
        holder.binding.optionTitle.setText(option.getTitle());
        holder.binding.optionDescription.setText(option.getDescription());
        holder.itemView.setOnClickListener(v -> listener.onItemClick(option));
    }

    @Override
    public int getItemCount() {
        return options.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemDashboardOptionBinding binding;

        public ViewHolder(ItemDashboardOptionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
