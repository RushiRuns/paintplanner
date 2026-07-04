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
import com.paintplanner.app.databinding.BottomSheetAddExtraRoomBinding;

import java.util.Arrays;
import java.util.List;

public class AddExtraRoomBottomSheetFragment extends BottomSheetDialogFragment {

    public interface OnRoomSelectedListener {
        void onRoomSelected(String roomName);
    }

    private BottomSheetAddExtraRoomBinding binding;
    private OnRoomSelectedListener listener;

    public void setOnRoomSelectedListener(OnRoomSelectedListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = BottomSheetAddExtraRoomBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        List<String> predefinedRooms = Arrays.asList("Living Room", "Bedroom", "Bathroom", "Kitchen", "Study Room");
        
        PredefinedRoomAdapter adapter = new PredefinedRoomAdapter(predefinedRooms, room -> {
            if (listener != null) {
                listener.onRoomSelected(room);
                dismiss();
            }
        });
        binding.rvPredefinedRooms.setAdapter(adapter);

        binding.btnCreateCustom.setOnClickListener(v -> {
            String customName = binding.etCustomRoomName.getText().toString().trim();
            if (!customName.isEmpty()) {
                if (listener != null) {
                    listener.onRoomSelected(customName);
                    dismiss();
                }
            } else {
                binding.tilCustomRoom.setError("Enter room name");
            }
        });
    }

    private static class PredefinedRoomAdapter extends RecyclerView.Adapter<PredefinedRoomAdapter.ViewHolder> {
        private final List<String> rooms;
        private final OnRoomClickListener listener;

        interface OnRoomClickListener {
            void onRoomClick(String room);
        }

        public PredefinedRoomAdapter(List<String> rooms, OnRoomClickListener listener) {
            this.rooms = rooms;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_predefined_room, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String room = rooms.get(position);
            holder.tvName.setText(room);
            holder.itemView.setOnClickListener(v -> listener.onRoomClick(room));
        }

        @Override
        public int getItemCount() {
            return rooms.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName;
            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tv_predefined_room_name);
            }
        }
    }
}
