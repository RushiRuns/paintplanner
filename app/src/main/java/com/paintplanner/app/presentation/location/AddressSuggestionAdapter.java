package com.paintplanner.app.presentation.location;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.paintplanner.app.R;

import java.util.ArrayList;
import java.util.List;

public class AddressSuggestionAdapter extends RecyclerView.Adapter<AddressSuggestionAdapter.ViewHolder> {

    public interface OnAddressClickListener {
        void onAddressClick(String address);
    }

    private List<String> suggestions = new ArrayList<>();
    private final OnAddressClickListener listener;

    public AddressSuggestionAdapter(OnAddressClickListener listener) {
        this.listener = listener;
    }

    public void updateSuggestions(List<String> newSuggestions) {
        this.suggestions = newSuggestions;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_address_suggestion, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String address = suggestions.get(position);
        String title = address.contains(",") ? address.substring(0, address.indexOf(",")) : address;
        String subtitle = address.contains(",") ? address.substring(address.indexOf(",") + 1).trim() : "";

        holder.title.setText(title);
        holder.subtitle.setText(subtitle);
        holder.subtitle.setVisibility(subtitle.isEmpty() ? View.GONE : View.VISIBLE);

        holder.itemView.setOnClickListener(v -> listener.onAddressClick(address));
    }

    @Override
    public int getItemCount() {
        return suggestions.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title, subtitle;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tv_title);
            subtitle = itemView.findViewById(R.id.tv_subtitle);
        }
    }
}
