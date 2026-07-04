package com.paintplanner.app.presentation.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.paintplanner.app.R;
import com.paintplanner.app.data.model.PaintRateResponse.PaintItem;

import java.util.ArrayList;
import java.util.List;

public class PaintPickerFragment extends BottomSheetDialogFragment {

    public interface OnPaintSelectedListener {
        void onPaintSelected(PaintItem item);
    }

    private OnPaintSelectedListener listener;
    private List<PaintItem> paints = new ArrayList<>();
    private String title = "Select Color";

    public static PaintPickerFragment newInstance(String title, List<PaintItem> paints, OnPaintSelectedListener listener) {
        PaintPickerFragment fragment = new PaintPickerFragment();
        fragment.title = title;
        fragment.paints = paints;
        fragment.listener = listener;
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_paint_picker, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        TextView tvTitle = view.findViewById(R.id.tv_title);
        tvTitle.setText(title);

        RecyclerView rvPaints = view.findViewById(R.id.rv_paints);
        rvPaints.setAdapter(new PaintAdapter());
    }

    private class PaintAdapter extends RecyclerView.Adapter<PaintAdapter.ViewHolder> {
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_paint_picker, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            PaintItem item = paints.get(position);
            holder.tvName.setText(item.name);
            holder.tvPrice.setText("₹ " + String.format(java.util.Locale.US, "%.0f", item.rate));
            
            holder.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onPaintSelected(item);
                dismiss();
            });
        }

        @Override
        public int getItemCount() {
            return paints.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvPrice;
            ViewHolder(View v) {
                super(v);
                tvName = v.findViewById(R.id.tv_paint_name);
                tvPrice = v.findViewById(R.id.tv_paint_price);
            }
        }
    }
}
