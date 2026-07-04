package com.paintplanner.app.presentation.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentRoomDetailsBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

import java.util.ArrayList;
import java.util.List;

public class RoomDetailsFragment extends BaseFragment<FragmentRoomDetailsBinding> {

    private List<com.paintplanner.app.data.model.PaintRateResponse.PaintItem> allPaints = new ArrayList<>();
    private SharedInspectionViewModel viewModel;

    @Override
    protected FragmentRoomDetailsBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        return FragmentRoomDetailsBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        viewModel = new androidx.lifecycle.ViewModelProvider(requireActivity()).get(SharedInspectionViewModel.class);
        
        String roomName = getArguments() != null ? getArguments().getString("roomName", "Room Details") : "Room Details";
        String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "0") : "0";
        binding.tvRoomName.setText(roomName);

        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        fetchAllPaintRates();
        setupDimensionWatchers();
        setupWallToggles();
        
        binding.btnAddExtraWall.setOnClickListener(v -> addExtraWallRow(null));

        // Check ViewModel for existing data first (to avoid wiping data when going back and forth)
        com.paintplanner.app.data.model.RoomDetailsRequest cachedData = viewModel.getRoomData(roomName);
        if (cachedData != null) {
            populateUI(cachedData);
        } else if (!enquiryId.equals("0")) {
            fetchRoomDetails(enquiryId, roomName);
        }

        binding.btnSave.setOnClickListener(v -> {
            saveRoomDataToLocal(enquiryId, roomName);
        });
    }

    private void fetchRoomDetails(String enquiryId, String roomName) {
        com.paintplanner.app.data.remote.ApiClient.getApiService().getRoomDetails(enquiryId, roomName)
                .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.RoomDetailsResponse>() {
                    @Override
                    public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.RoomDetailsResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.RoomDetailsResponse> response) {
                        if (isAdded() && response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            populateUI(response.body().getData());
                        }
                    }

                    @Override
                    public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.RoomDetailsResponse> call, @NonNull Throwable t) {
                    }
                });
    }

    private void populateUI(com.paintplanner.app.data.model.RoomDetailsRequest data) {
        if (data == null) return;

        binding.etLength.setText(String.valueOf(data.length));
        binding.etWidth.setText(String.valueOf(data.width));
        binding.etHeight.setText(String.valueOf(data.height));

        // Populate Color Decided (assuming same for all walls in this UI)
        if (data.walls != null && !data.walls.isEmpty()) {
            if (data.walls.get(0).colorDecided == 1) {
                binding.rbColorYes.setChecked(true);
            } else {
                binding.rbColorNo.setChecked(true);
            }
        }

        binding.containerExtraWalls.removeAllViews();

        if (data.walls != null) {
            for (com.paintplanner.app.data.model.RoomDetailsRequest.WallRequest wall : data.walls) {
                if ("Side Wall 1".equals(wall.wallName)) {
                    populateWall(binding.cbSideWall1, binding.spinnerPaintWall1, binding.etWall1Length, binding.etWall1Height, binding.cbWall1Base, binding.rgWall1Coat, binding.rbWall1Single, binding.rbWall1Double, binding.containerExclusionsWall1, wall);
                } else if ("Side Wall 2".equals(wall.wallName)) {
                    populateWall(binding.cbSideWall2, binding.spinnerPaintWall2, binding.etWall2Length, binding.etWall2Height, binding.cbWall2Base, binding.rgWall2Coat, binding.rbWall2Single, binding.rbWall2Double, binding.containerExclusionsWall2, wall);
                } else if ("Side Wall 3".equals(wall.wallName)) {
                    populateWall(binding.cbSideWall3, binding.spinnerPaintWall3, binding.etWall3Length, binding.etWall3Height, binding.cbWall3Base, binding.rgWall3Coat, binding.rbWall3Single, binding.rbWall3Double, binding.containerExclusionsWall3, wall);
                } else if ("Side Wall 4".equals(wall.wallName)) {
                    populateWall(binding.cbSideWall4, binding.spinnerPaintWall4, binding.etWall4Length, binding.etWall4Height, binding.cbWall4Base, binding.rgWall4Coat, binding.rbWall4Single, binding.rbWall4Double, binding.containerExclusionsWall4, wall);
                } else if ("Ceiling".equals(wall.wallName)) {
                    populateWall(binding.cbCeilingArea, binding.spinnerPaintCeiling, binding.etCeilingLength, binding.etCeilingWidth, binding.cbCeilingBase, binding.rgCeilingCoat, binding.rbCeilingSingle, binding.rbCeilingDouble, binding.containerExclusionsCeiling, wall);
                } else {
                    addExtraWallRow(wall);
                }
            }
        }
    }

    private void populateWall(com.google.android.material.checkbox.MaterialCheckBox cb, 
                              android.widget.AutoCompleteTextView spinner,
                              com.google.android.material.textfield.TextInputEditText etL,
                              com.google.android.material.textfield.TextInputEditText etH,
                              com.google.android.material.checkbox.MaterialCheckBox cbBase,
                              android.widget.RadioGroup rgCoat,
                              android.widget.RadioButton rbSingle,
                              android.widget.RadioButton rbDouble,
                              ViewGroup exclusionContainer,
                              com.paintplanner.app.data.model.RoomDetailsRequest.WallRequest wall) {
        cb.setChecked(true);
        spinner.setText(wall.paintType, false);
        etL.setText(String.valueOf(wall.length));
        etH.setText(String.valueOf(wall.height));
        cbBase.setChecked(wall.hasBaseRequirement == 1);
        if ("Single Coat".equals(wall.coatType)) rbSingle.setChecked(true);
        else rbDouble.setChecked(true);
        
        exclusionContainer.removeAllViews();
        if (wall.exclusions != null) {
            for (com.paintplanner.app.data.model.RoomDetailsRequest.ExclusionRequest ex : wall.exclusions) {
                addExclusionRowToContainer(exclusionContainer, ex.itemType, String.valueOf(ex.length), String.valueOf(ex.width));
            }
        }
    }

    private void addExtraWallRow(com.paintplanner.app.data.model.RoomDetailsRequest.WallRequest wallData) {
        View row = getLayoutInflater().inflate(R.layout.item_extra_wall, binding.containerExtraWalls, false);
        
        com.google.android.material.checkbox.MaterialCheckBox cb = row.findViewById(R.id.cb_extra_wall);
        View content = row.findViewById(R.id.layout_extra_wall_content);
        com.google.android.material.textfield.TextInputEditText etName = row.findViewById(R.id.et_extra_wall_name);
        android.widget.AutoCompleteTextView spinner = row.findViewById(R.id.spinner_paint_extra_wall);
        com.google.android.material.textfield.TextInputEditText etL = row.findViewById(R.id.et_extra_wall_length);
        com.google.android.material.textfield.TextInputEditText etH = row.findViewById(R.id.et_extra_wall_height);
        ViewGroup exclusionContainer = row.findViewById(R.id.container_exclusions_extra);
        com.google.android.material.checkbox.MaterialCheckBox cbBase = row.findViewById(R.id.cb_extra_wall_base);
        android.widget.RadioGroup rgCoat = row.findViewById(R.id.rg_extra_wall_coat);
        android.widget.RadioButton rbSingle = row.findViewById(R.id.rb_extra_wall_single);
        android.widget.RadioButton rbDouble = row.findViewById(R.id.rb_extra_wall_double);
        
        spinner.setAdapter(getPaintAdapter());
        
        cb.setOnCheckedChangeListener((v, checked) -> content.setVisibility(checked ? View.VISIBLE : View.GONE));
        cbBase.setOnCheckedChangeListener((v, checked) -> rgCoat.setVisibility(checked ? View.VISIBLE : View.GONE));
        
        row.findViewById(R.id.btn_add_exclude_extra).setOnClickListener(v -> {
            ExcludeAreaBottomSheetFragment bottomSheet = new ExcludeAreaBottomSheetFragment();
            bottomSheet.setOnExclusionAddedListener((type, length, width) -> addExclusionRowToContainer(exclusionContainer, type, length, width));
            bottomSheet.show(getChildFragmentManager(), "ExcludeAreaExtra");
        });
        
        row.findViewById(R.id.btn_delete_extra_wall).setOnClickListener(v -> binding.containerExtraWalls.removeView(row));
        
        if (wallData != null) {
            cb.setChecked(true);
            etName.setText(wallData.wallName);
            spinner.setText(wallData.paintType, false);
            etL.setText(String.valueOf(wallData.length));
            etH.setText(String.valueOf(wallData.height));
            cbBase.setChecked(wallData.hasBaseRequirement == 1);
            if ("Single Coat".equals(wallData.coatType)) rbSingle.setChecked(true);
            else rbDouble.setChecked(true);
            
            if (wallData.exclusions != null) {
                for (com.paintplanner.app.data.model.RoomDetailsRequest.ExclusionRequest ex : wallData.exclusions) {
                    addExclusionRowToContainer(exclusionContainer, ex.itemType, String.valueOf(ex.length), String.valueOf(ex.width));
                }
            }
        }
        
        binding.containerExtraWalls.addView(row);
    }

    private void saveRoomDataToLocal(String enquiryId, String roomName) {
        com.paintplanner.app.utils.PreferenceManager pref = new com.paintplanner.app.utils.PreferenceManager(requireContext());
        String currentUserId = pref.getUserId();
        String currentUserName = getArguments() != null ? getArguments().getString("customerName") : null;
        if (currentUserName == null || currentUserName.isEmpty()) {
            currentUserName = pref.getUserName();
        }
        
        if (currentUserId == null || currentUserId.isEmpty() || currentUserId.equals("No ID")) {
            currentUserId = pref.getUserEmail();
        }

        com.paintplanner.app.data.model.RoomDetailsRequest request = new com.paintplanner.app.data.model.RoomDetailsRequest();
        request.enquiryId = enquiryId;
        request.userId = currentUserId;
        request.customerName = currentUserName;
        request.roomName = roomName;
        request.bhkType = getArguments() != null ? getArguments().getString("bhkType", "") : "";
        request.length = getDoubleValue(binding.etLength);
        request.width = getDoubleValue(binding.etWidth);
        request.height = getDoubleValue(binding.etHeight);
        request.walls = new ArrayList<>();

        int isColorDecided = binding.rbColorYes.isChecked() ? 1 : 0;

        if (binding.cbSideWall1.isChecked()) request.walls.add(collectWallData(binding.spinnerPaintWall1, binding.etWall1Length, binding.etWall1Height, binding.cbWall1Base, binding.rgWall1Coat, binding.rbWall1Double, binding.containerExclusionsWall1, "Side Wall 1", isColorDecided));
        if (binding.cbSideWall2.isChecked()) request.walls.add(collectWallData(binding.spinnerPaintWall2, binding.etWall2Length, binding.etWall2Height, binding.cbWall2Base, binding.rgWall2Coat, binding.rbWall2Double, binding.containerExclusionsWall2, "Side Wall 2", isColorDecided));
        if (binding.cbSideWall3.isChecked()) request.walls.add(collectWallData(binding.spinnerPaintWall3, binding.etWall3Length, binding.etWall3Height, binding.cbWall3Base, binding.rgWall3Coat, binding.rbWall3Double, binding.containerExclusionsWall3, "Side Wall 3", isColorDecided));
        if (binding.cbSideWall4.isChecked()) request.walls.add(collectWallData(binding.spinnerPaintWall4, binding.etWall4Length, binding.etWall4Height, binding.cbWall4Base, binding.rgWall4Coat, binding.rbWall4Double, binding.containerExclusionsWall4, "Side Wall 4", isColorDecided));
        if (binding.cbCeilingArea.isChecked()) request.walls.add(collectWallData(binding.spinnerPaintCeiling, binding.etCeilingLength, binding.etCeilingWidth, binding.cbCeilingBase, binding.rgCeilingCoat, binding.rbCeilingDouble, binding.containerExclusionsCeiling, "Ceiling", isColorDecided));

        for (int i = 0; i < binding.containerExtraWalls.getChildCount(); i++) {
            View row = binding.containerExtraWalls.getChildAt(i);
            com.google.android.material.checkbox.MaterialCheckBox cb = row.findViewById(R.id.cb_extra_wall);
            if (cb.isChecked()) {
                com.google.android.material.textfield.TextInputEditText etName = row.findViewById(R.id.et_extra_wall_name);
                android.widget.AutoCompleteTextView spinner = row.findViewById(R.id.spinner_paint_extra_wall);
                com.google.android.material.textfield.TextInputEditText etL = row.findViewById(R.id.et_extra_wall_length);
                com.google.android.material.textfield.TextInputEditText etH = row.findViewById(R.id.et_extra_wall_height);
                com.google.android.material.checkbox.MaterialCheckBox cbBase = row.findViewById(R.id.cb_extra_wall_base);
                android.widget.RadioGroup rgCoat = row.findViewById(R.id.rg_extra_wall_coat);
                android.widget.RadioButton rbDouble = row.findViewById(R.id.rb_extra_wall_double);
                ViewGroup exclusionContainer = row.findViewById(R.id.container_exclusions_extra);
                
                String customName = etName.getText() != null ? etName.getText().toString().trim() : "";
                request.walls.add(collectWallData(spinner, etL, etH, cbBase, rgCoat, rbDouble, exclusionContainer, customName.isEmpty() ? "Extra Wall" : customName, isColorDecided));
            }
        }

        // Save to ViewModel instead of Server
        viewModel.setLastStep("measurement");
        viewModel.saveRoomData(roomName, request);
        if (!enquiryId.isEmpty() && !enquiryId.equals("0")) {
            viewModel.persistToLocal(requireContext(), enquiryId.replaceAll("[^0-9]", ""));
        }
        
        ToastUtils.show(getContext(), "Measurements saved");
        Bundle result = new Bundle();
        result.putString("roomName", roomName);
        getParentFragmentManager().setFragmentResult("room_completed", result);
        Navigation.findNavController(binding.getRoot()).navigateUp();
    }

    private com.paintplanner.app.data.model.RoomDetailsRequest.WallRequest collectWallData(
            android.widget.AutoCompleteTextView spinner,
            com.google.android.material.textfield.TextInputEditText etL,
            com.google.android.material.textfield.TextInputEditText etH,
            com.google.android.material.checkbox.MaterialCheckBox cbBase,
            android.widget.RadioGroup rgCoat,
            android.widget.RadioButton rbDouble,
            ViewGroup exclusionContainer,
            String name,
            int colorDecided) {
        com.paintplanner.app.data.model.RoomDetailsRequest.WallRequest wall = new com.paintplanner.app.data.model.RoomDetailsRequest.WallRequest();
        wall.wallName = name;
        
        // Extract only the paint name (before the newline/price info)
        String fullPaintText = spinner.getText().toString();
        if (fullPaintText.contains("\n")) {
            wall.paintType = fullPaintText.split("\n")[0].trim();
        } else {
            wall.paintType = fullPaintText.trim();
        }

        wall.length = getDoubleValue(etL);
        wall.height = getDoubleValue(etH);
        wall.hasBaseRequirement = cbBase.isChecked() ? 1 : 0;
        wall.colorDecided = colorDecided;
        wall.coatType = rbDouble.isChecked() ? "Double Coat" : "Single Coat";
        wall.exclusions = collectExclusions(exclusionContainer);
        return wall;
    }

    private List<com.paintplanner.app.data.model.RoomDetailsRequest.ExclusionRequest> collectExclusions(ViewGroup container) {
        List<com.paintplanner.app.data.model.RoomDetailsRequest.ExclusionRequest> list = new ArrayList<>();
        for (int i = 0; i < container.getChildCount(); i++) {
            View row = container.getChildAt(i);
            com.google.android.material.textfield.TextInputLayout tilL = row.findViewById(R.id.til_exclusion_length);
            com.google.android.material.textfield.TextInputEditText etL = row.findViewById(R.id.et_exclusion_length);
            com.google.android.material.textfield.TextInputEditText etW = row.findViewById(R.id.et_exclusion_width);
            
            com.paintplanner.app.data.model.RoomDetailsRequest.ExclusionRequest ex = new com.paintplanner.app.data.model.RoomDetailsRequest.ExclusionRequest();
            String hint = tilL.getHint() != null ? tilL.getHint().toString() : "Other";
            ex.itemType = hint.split(" ")[0];
            ex.length = getDoubleValue(etL);
            ex.width = getDoubleValue(etW);
            list.add(ex);
        }
        return list;
    }

    private double getDoubleValue(com.google.android.material.textfield.TextInputEditText et) {
        String val = et.getText() != null ? et.getText().toString().trim() : "0";
        try {
            return val.isEmpty() ? 0 : Double.parseDouble(val);
        } catch (Exception e) {
            return 0;
        }
    }

    private void setupWallToggles() {
        binding.cbSideWall1.setOnCheckedChangeListener((v, checked) -> binding.layoutWall1Extra.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.cbSideWall2.setOnCheckedChangeListener((v, checked) -> binding.layoutWall2Extra.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.cbSideWall3.setOnCheckedChangeListener((v, checked) -> binding.layoutWall3Extra.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.cbSideWall4.setOnCheckedChangeListener((v, checked) -> binding.layoutWall4Extra.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.cbCeilingArea.setOnCheckedChangeListener((v, checked) -> binding.layoutCeilingExtra.setVisibility(checked ? View.VISIBLE : View.GONE));

        binding.cbWall1Base.setOnCheckedChangeListener((v, checked) -> binding.rgWall1Coat.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.cbWall2Base.setOnCheckedChangeListener((v, checked) -> binding.rgWall2Coat.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.cbWall3Base.setOnCheckedChangeListener((v, checked) -> binding.rgWall3Coat.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.cbWall4Base.setOnCheckedChangeListener((v, checked) -> binding.rgWall4Coat.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.cbCeilingBase.setOnCheckedChangeListener((v, checked) -> binding.rgCeilingCoat.setVisibility(checked ? View.VISIBLE : View.GONE));

        binding.btnAddExclude1.setOnClickListener(v -> showExcludeAreaBottomSheet(1));
        binding.btnAddExclude2.setOnClickListener(v -> showExcludeAreaBottomSheet(2));
        binding.btnAddExclude3.setOnClickListener(v -> showExcludeAreaBottomSheet(3));
        binding.btnAddExclude4.setOnClickListener(v -> showExcludeAreaBottomSheet(4));
        binding.btnAddExcludeCeiling.setOnClickListener(v -> showExcludeAreaBottomSheet(5));
    }

    private void showExcludeAreaBottomSheet(int wallIndex) {
        ExcludeAreaBottomSheetFragment bottomSheet = new ExcludeAreaBottomSheetFragment();
        ViewGroup container = null;
        switch (wallIndex) {
            case 1: container = binding.containerExclusionsWall1; break;
            case 2: container = binding.containerExclusionsWall2; break;
            case 3: container = binding.containerExclusionsWall3; break;
            case 4: container = binding.containerExclusionsWall4; break;
            case 5: container = binding.containerExclusionsCeiling; break;
        }
        final ViewGroup finalContainer = container;
        bottomSheet.setOnExclusionAddedListener((type, length, width) -> addExclusionRowToContainer(finalContainer, type, length, width));
        bottomSheet.show(getChildFragmentManager(), "ExcludeArea");
    }

    private void addExclusionRowToContainer(ViewGroup container, String type, String length, String width) {
        if (container == null) return;
        View rowView = getLayoutInflater().inflate(R.layout.item_exclusion_row, container, false);
        com.google.android.material.textfield.TextInputLayout tilL = rowView.findViewById(R.id.til_exclusion_length);
        com.google.android.material.textfield.TextInputLayout tilW = rowView.findViewById(R.id.til_exclusion_width);
        com.google.android.material.textfield.TextInputEditText etL = rowView.findViewById(R.id.et_exclusion_length);
        com.google.android.material.textfield.TextInputEditText etW = rowView.findViewById(R.id.et_exclusion_width);
        
        tilL.setHint(type + " Length (ft)");
        tilW.setHint(type + " Width (ft)");
        etL.setText(length);
        etW.setText(width);

        rowView.findViewById(R.id.btn_delete_exclusion).setOnClickListener(v -> container.removeView(rowView));
        container.addView(rowView);
    }

    private void fetchAllPaintRates() {
        // Fetch only Interior paints for room details as requested
        com.paintplanner.app.data.remote.ApiClient.getApiService().getPaintRates("Interior")
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.PaintRateResponse>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.PaintRateResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.PaintRateResponse> response) {
                    if (response.isSuccessful() && response.body() != null && response.body().getPaints() != null) {
                        allPaints = response.body().getPaints();
                        
                        // Store rates in ViewModel for FullQuotation calculation
                        java.util.Map<String, Double> ratesMap = viewModel.getPaintRates();
                        for (com.paintplanner.app.data.model.PaintRateResponse.PaintItem item : allPaints) {
                            if (!item.isHeader) {
                                ratesMap.put(item.name, item.rate);
                            }
                        }
                        viewModel.setPaintRates(ratesMap);

                        updateMainSpinners();
                    }
                }

                @Override
                public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.PaintRateResponse> call, @NonNull Throwable t) {
                }
            });
    }

    private void updateMainSpinners() {
        ArrayAdapter<com.paintplanner.app.data.model.PaintRateResponse.PaintItem> adapter = getPaintAdapter();
        binding.spinnerPaintType.setAdapter(adapter);
        binding.spinnerPaintWall1.setAdapter(adapter);
        binding.spinnerPaintWall2.setAdapter(adapter);
        binding.spinnerPaintWall3.setAdapter(adapter);
        binding.spinnerPaintWall4.setAdapter(adapter);
        binding.spinnerPaintCeiling.setAdapter(adapter);

        binding.spinnerPaintType.setOnItemClickListener((parent, view, position, id) -> {
            com.paintplanner.app.data.model.PaintRateResponse.PaintItem selected = (com.paintplanner.app.data.model.PaintRateResponse.PaintItem) parent.getItemAtPosition(position);
            if (selected != null && !selected.isHeader) {
                String name = selected.name;
                binding.spinnerPaintWall1.setText(name, false);
                binding.spinnerPaintWall2.setText(name, false);
                binding.spinnerPaintWall3.setText(name, false);
                binding.spinnerPaintWall4.setText(name, false);
                binding.spinnerPaintCeiling.setText(name, false);
                
                for (int i = 0; i < binding.containerExtraWalls.getChildCount(); i++) {
                    android.widget.AutoCompleteTextView sp = binding.containerExtraWalls.getChildAt(i).findViewById(R.id.spinner_paint_extra_wall);
                    sp.setText(name, false);
                }
            }
        });
    }

    private ArrayAdapter<com.paintplanner.app.data.model.PaintRateResponse.PaintItem> getPaintAdapter() {
        List<com.paintplanner.app.data.model.PaintRateResponse.PaintItem> categorizedList = new ArrayList<>();
        
        // Only show Interior paints in this list as requested
        boolean hasInterior = false;
        for (com.paintplanner.app.data.model.PaintRateResponse.PaintItem item : allPaints) {
            if ("Interior".equalsIgnoreCase(item.category)) {
                if (!hasInterior) {
                    categorizedList.add(new com.paintplanner.app.data.model.PaintRateResponse.PaintItem("--- INTERIOR PAINTS ---"));
                    hasInterior = true;
                }
                categorizedList.add(item);
            }
        }

        return new ArrayAdapter<com.paintplanner.app.data.model.PaintRateResponse.PaintItem>(requireContext(), R.layout.item_paint_dropdown, categorizedList) {
            @Override
            public boolean isEnabled(int position) {
                com.paintplanner.app.data.model.PaintRateResponse.PaintItem item = getItem(position);
                return item != null && !item.isHeader;
            }
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                return createView(position, convertView, parent);
            }
            @Override
            public View getDropDownView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                return createView(position, convertView, parent);
            }
            private View createView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView text = view.findViewById(R.id.tv_paint_item);
                com.paintplanner.app.data.model.PaintRateResponse.PaintItem item = getItem(position);
                if (item != null) {
                    text.setText(item.toString());
                    if (item.isHeader) {
                        text.setTextColor(android.graphics.Color.parseColor("#2196F3"));
                        text.setTypeface(null, android.graphics.Typeface.BOLD);
                        text.setBackgroundColor(android.graphics.Color.parseColor("#F1F5F9"));
                    } else {
                        text.setTextColor(android.graphics.Color.BLACK);
                        text.setTypeface(null, android.graphics.Typeface.NORMAL);
                        text.setBackgroundColor(android.graphics.Color.WHITE);
                    }
                }
                return view;
            }
        };
    }

    private void setupDimensionWatchers() {
        android.text.TextWatcher watcher = new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateWallDimensions();
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        };
        binding.etLength.addTextChangedListener(watcher);
        binding.etWidth.addTextChangedListener(watcher);
        binding.etHeight.addTextChangedListener(watcher);
    }

    private void updateWallDimensions() {
        String l = getSafeText(binding.etLength);
        String w = getSafeText(binding.etWidth);
        String h = getSafeText(binding.etHeight);

        binding.tvDimWall1.setText(String.format("%s X %s", l, h));
        binding.tvDimWall2.setText(String.format("%s X %s", w, h));
        binding.tvDimWall3.setText(String.format("%s X %s", l, h));
        binding.tvDimWall4.setText(String.format("%s X %s", w, h));
        binding.tvDimCeiling.setText(String.format("%s X %s", l, w));

        // Also update the hidden edit texts so they are saved even if not manually edited
        binding.etWall1Length.setText(l);
        binding.etWall1Height.setText(h);
        
        binding.etWall2Length.setText(w);
        binding.etWall2Height.setText(h);
        
        binding.etWall3Length.setText(l);
        binding.etWall3Height.setText(h);
        
        binding.etWall4Length.setText(w);
        binding.etWall4Height.setText(h);
        
        binding.etCeilingLength.setText(l);
        binding.etCeilingWidth.setText(w);
    }

    private String getSafeText(com.google.android.material.textfield.TextInputEditText et) {
        return (et.getText() == null || et.getText().toString().trim().isEmpty()) ? "0" : et.getText().toString().trim();
    }
}
