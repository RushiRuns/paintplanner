package com.paintplanner.app.presentation.dashboard;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.data.model.AuthResponse;
import com.paintplanner.app.data.remote.ApiClient;
import com.paintplanner.app.databinding.FragmentPaintingAddonsBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;
import com.paintplanner.app.utils.PreferenceManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PaintingAddonsFragment extends BaseFragment<FragmentPaintingAddonsBinding> {

    private SharedInspectionViewModel viewModel;
    private final List<View> exteriorPaintViews = new ArrayList<>();
    private final List<View> extraServiceViews = new ArrayList<>();
    private List<com.paintplanner.app.data.model.PaintRateResponse.PaintItem> exteriorPaints = new ArrayList<>();
    private List<com.paintplanner.app.data.model.PaintRateResponse.PaintItem> grillPaints = new ArrayList<>();
    private final List<com.paintplanner.app.data.model.PaintRateResponse.PaintItem> renovationServices = new ArrayList<>();
    private int activeCalls = 0;

    private void showLoading() {
        activeCalls++;
        if (binding != null) binding.progressBar.setVisibility(View.VISIBLE);
    }

    private void hideLoading() {
        activeCalls--;
        if (activeCalls <= 0 && binding != null) {
            binding.progressBar.setVisibility(View.GONE);
        }
    }

    @Override
    protected FragmentPaintingAddonsBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        return FragmentPaintingAddonsBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        viewModel = new androidx.lifecycle.ViewModelProvider(requireActivity()).get(SharedInspectionViewModel.class);
        
        final boolean isRenovation = getArguments() != null && getArguments().getBoolean("isRenovation", false);
        final boolean isUpdate = getArguments() != null && getArguments().getBoolean("isUpdate", false);
        final String workDone = getArguments() != null ? getArguments().getString("workDone", "") : "";

        // Header back button: Go to previous page (Questionnaire)
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.header.setOnClickListener(v -> binding.btnBack.performClick());

        // System back button: Go to "Cards" (Job Details)
        requireActivity().getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                boolean handled = false;
                try {
                    // Try popping back to Partner Job Details
                    handled = Navigation.findNavController(binding.getRoot()).popBackStack(R.id.partnerJobDetailsFragment, false);
                    if (!handled) {
                        // Try popping back to My Job Details
                        handled = Navigation.findNavController(binding.getRoot()).popBackStack(R.id.myJobDetailsFragment, false);
                    }
                } catch (Exception ignored) {}
                
                if (!handled) {
                    Navigation.findNavController(binding.getRoot()).navigateUp();
                }
            }
        });

        if (isRenovation) {
            binding.tvTitle.setText("Selected Services");
            // Hide standard painting addons for renovation
            binding.layoutStandardAddons.setVisibility(View.GONE);
            
            // Make extra services expanded and titled appropriately
            binding.detailsExtraService.setVisibility(View.VISIBLE);
            binding.cbExtraService.setChecked(true);
            binding.cbExtraService.setVisibility(View.GONE);
            
            binding.btnSave.setText("Proceed to Quotation");
        }

        // Initialize default/fallback paints so dropdowns are always functional
        exteriorPaints.clear();
        com.paintplanner.app.data.model.PaintRateResponse.PaintItem ext1 = new com.paintplanner.app.data.model.PaintRateResponse.PaintItem();
        ext1.name = "Apex Ultima";
        ext1.rate = 18;
        ext1.category = "Exterior";
        exteriorPaints.add(ext1);

        com.paintplanner.app.data.model.PaintRateResponse.PaintItem ext2 = new com.paintplanner.app.data.model.PaintRateResponse.PaintItem();
        ext2.name = "Apex Emulsion";
        ext2.rate = 15;
        ext2.category = "Exterior";
        exteriorPaints.add(ext2);

        com.paintplanner.app.data.model.PaintRateResponse.PaintItem ext3 = new com.paintplanner.app.data.model.PaintRateResponse.PaintItem();
        ext3.name = "Tractor Exterior";
        ext3.rate = 12;
        ext3.category = "Exterior";
        exteriorPaints.add(ext3);

        grillPaints.clear();
        com.paintplanner.app.data.model.PaintRateResponse.PaintItem grill1 = new com.paintplanner.app.data.model.PaintRateResponse.PaintItem();
        grill1.name = "Apcolite Gloss Enamel";
        grill1.rate = 10;
        grill1.category = "Grill";
        grillPaints.add(grill1);

        com.paintplanner.app.data.model.PaintRateResponse.PaintItem grill2 = new com.paintplanner.app.data.model.PaintRateResponse.PaintItem();
        grill2.name = "Premium Satin Enamel";
        grill2.rate = 14;
        grill2.category = "Grill";
        grillPaints.add(grill2);

        com.paintplanner.app.data.model.PaintRateResponse.PaintItem grill3 = new com.paintplanner.app.data.model.PaintRateResponse.PaintItem();
        grill3.name = "Apcolite Rust Shield";
        grill3.rate = 16;
        grill3.category = "Grill";
        grillPaints.add(grill3);

        setupCheckboxes();
        updateAdapters(); // Set adapters initially with fallback values
        fetchPaintRates();
        fetchMaterialPrices();

        // Restore data from ViewModel if exists
        Map<String, Object> cached = viewModel.getAddonData();
        if (cached != null) {
            restoreUI(cached);
            if (isRenovation) {
                binding.detailsExtraService.setVisibility(View.VISIBLE);
                binding.cbExtraService.setChecked(true);
            }
        } else if (isUpdate) {
            // Fetch from DB instead of showing empty items
            String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
            if (!enquiryId.isEmpty()) {
                fetchSavedAddonData(enquiryId);
            } else {
                addDefaultRows(isRenovation, workDone);
            }
        } else {
            addDefaultRows(isRenovation, workDone);
        }

        binding.btnAddExterior.setOnClickListener(v -> addExteriorPaintItem());
        binding.btnAddExtraService.setOnClickListener(v -> addExtraServiceItem());

        binding.btnSave.setOnClickListener(v -> {
            if (isRenovation) {
                saveAddonsAndGoToQuotation();
            } else {
                saveAddonsToLocal();
            }
        });

        setupCalculations();
    }

    private void addDefaultRows(boolean isRenovation, String workDone) {
        if (!isRenovation) {
            addExteriorPaintItem();
        }
        addExtraServiceItem();
        
        if (isRenovation && !workDone.isEmpty() && !extraServiceViews.isEmpty()) {
            android.widget.AutoCompleteTextView etName = extraServiceViews.get(0).findViewById(R.id.et_service_name);
            if (etName != null) etName.setText(workDone, false);
        }
    }

    private void fetchSavedAddonData(String enquiryId) {
        if (binding == null) return;
        showLoading();
        
        final boolean isRenovation = getArguments() != null && getArguments().getBoolean("isRenovation", false);
        android.util.Log.d("PaintAddons", "Fetching saved addon details for ID: " + enquiryId + " isRenovation=" + isRenovation);

        // Use different endpoint based on whether this is a renovation or standard painting job
        retrofit2.Call<java.util.Map<String, Object>> apiCall = isRenovation
            ? ApiClient.getApiService().getHomeRenovationDetails(enquiryId)
            : ApiClient.getApiService().getPaintingAddons(enquiryId);

        apiCall.enqueue(new retrofit2.Callback<java.util.Map<String, Object>>() {
            @Override
            public void onResponse(@NonNull retrofit2.Call<java.util.Map<String, Object>> call, @NonNull retrofit2.Response<java.util.Map<String, Object>> response) {
                if (!isAdded() || binding == null) return;
                hideLoading();
                
                if (response.isSuccessful() && response.body() != null && response.body().containsKey("data")) {
                    List<Map<String, Object>> services = (List<Map<String, Object>>) response.body().get("data");
                    if (services != null && !services.isEmpty()) {
                        android.util.Log.d("PaintAddons", "Fetched " + services.size() + " items from database");
                        
                        // Clear ANY initial empty rows before populating from database
                        binding.layoutExtraServicesContainer.removeAllViews();
                        extraServiceViews.clear();
                        binding.layoutExteriorPaintsContainer.removeAllViews();
                        exteriorPaintViews.clear();

                        List<Map<String, Object>> addons = new ArrayList<>();
                        for (Map<String, Object> s : services) {
                            Map<String, Object> addon = new HashMap<>();
                            String sName = s.get("service_name") != null ? String.valueOf(s.get("service_name")) : "";
                            
                            // Keep paint_type CLEAN - strip any legacy rate suffixes
                            String paintType = s.get("paint_type") != null ? String.valueOf(s.get("paint_type")) : sName;
                            if (paintType.contains(" (₹")) {
                                paintType = paintType.substring(0, paintType.indexOf(" (₹")).trim();
                            }

                            double area = 0;
                            if (s.get("area") != null) {
                                try { area = Double.parseDouble(s.get("area").toString()); } catch (Exception ignored) {}
                            }
                            double totalPrice = 0;
                            if (s.get("total_price") != null) {
                                try { totalPrice = Double.parseDouble(s.get("total_price").toString()); } catch (Exception ignored) {}
                            }
                            double rate = 0;
                            if (s.get("rate") != null) {
                                try { rate = Double.parseDouble(s.get("rate").toString()); } catch (Exception ignored) {}
                            }
                            if (rate <= 0 && area > 0) {
                                rate = totalPrice / area;
                            }
                            if (rate <= 0) {
                                if (sName.contains("Door Painting")) rate = 888;
                                else if (sName.contains("Grouting")) rate = 516;
                                else if (sName.contains("Waterproofing")) rate = 45;
                                else if (sName.contains("Wallpaper")) rate = 25;
                                else if (sName.contains("Exterior")) {
                                    rate = getPaintRateFallback(paintType, "Exterior");
                                } else if (sName.contains("Grill")) {
                                    rate = getPaintRateFallback(paintType, "Grill");
                                }
                            }
                            if (totalPrice <= 0 && rate > 0 && area > 0) {
                                totalPrice = area * rate;
                            }

                            // Use raw service name so restoreUI can correctly categorize (Exterior, Grill, etc.)
                            addon.put("name", sName); 
                            addon.put("service_name", sName);
                            addon.put("area", area);
                            addon.put("rate", rate);
                            addon.put("total_price", totalPrice);
                            addon.put("paint_type", paintType);
                            addons.add(addon);
                        }
                        Map<String, Object> request = new HashMap<>();
                        request.put("enquiry_id", enquiryId);
                        request.put("addons", addons);
                        viewModel.saveAddonData(request);
                        restoreUI(request);
                        
                        // Ensure visibility based on content
                        for (Map<String, Object> addon : addons) {
                            String name = String.valueOf(addon.get("name"));
                            if (name.startsWith("Exterior Paint")) binding.cbExteriorPaint.setChecked(true);
                            else if (name.startsWith("Grill Painting")) binding.cbGrillPainting.setChecked(true);
                            else if (name.contains("Service") || (!name.startsWith("Exterior") && !name.startsWith("Grill") && !name.contains("Door") && !name.contains("Waterproofing"))) {
                                binding.detailsExtraService.setVisibility(View.VISIBLE);
                                binding.cbExtraService.setChecked(true);
                            }
                        }
                    } else {
                        addDefaultRows(isRenovation, "");
                    }
                } else {
                    addDefaultRows(isRenovation, "");
                }
            }

            @Override public void onFailure(@NonNull retrofit2.Call<java.util.Map<String, Object>> call, @NonNull Throwable t) {
                if (isAdded() && binding != null) {
                    binding.progressBar.setVisibility(View.GONE);
                    addDefaultRows(isRenovation, "");
                }
            }
        });
    }

    private void fetchPaintRates() {
        if (getContext() == null) return;
        
        showLoading();
        showLoading();
        showLoading();
        
        // Fetch Exterior Paints from Database using specific API
        ApiClient.getApiService().getExteriorPaints().enqueue(new Callback<com.paintplanner.app.data.model.PaintRateResponse>() {
            @Override
            public void onResponse(@NonNull Call<com.paintplanner.app.data.model.PaintRateResponse> call, @NonNull Response<com.paintplanner.app.data.model.PaintRateResponse> response) {
                if (isAdded()) {
                    hideLoading();
                    if (response.isSuccessful() && response.body() != null) {
                        List<com.paintplanner.app.data.model.PaintRateResponse.PaintItem> items = response.body().getPaints();
                        if (items != null && !items.isEmpty()) {
                            exteriorPaints.clear();
                            exteriorPaints.addAll(items);
                            updateAdapters();
                        }
                    }
                }
            }
            @Override public void onFailure(@NonNull Call<com.paintplanner.app.data.model.PaintRateResponse> call, @NonNull Throwable t) {
                if (isAdded()) hideLoading();
            }
        });

        // Fetch Grill Paints from Database using specific API
        ApiClient.getApiService().getGrillPaints().enqueue(new Callback<com.paintplanner.app.data.model.PaintRateResponse>() {
            @Override
            public void onResponse(@NonNull Call<com.paintplanner.app.data.model.PaintRateResponse> call, @NonNull Response<com.paintplanner.app.data.model.PaintRateResponse> response) {
                if (isAdded()) {
                    hideLoading();
                    if (response.isSuccessful() && response.body() != null) {
                        List<com.paintplanner.app.data.model.PaintRateResponse.PaintItem> items = response.body().getPaints();
                        if (items != null && !items.isEmpty()) {
                            grillPaints.clear();
                            grillPaints.addAll(items);
                            updateAdapters();
                        }
                    }
                }
            }
            @Override public void onFailure(@NonNull Call<com.paintplanner.app.data.model.PaintRateResponse> call, @NonNull Throwable t) {
                if (isAdded()) hideLoading();
            }
        });

        // Fetch Extra Services/Renovation works from Database
        ApiClient.getApiService().getPaintRates("Extra").enqueue(new Callback<com.paintplanner.app.data.model.PaintRateResponse>() {
            @Override
            public void onResponse(@NonNull Call<com.paintplanner.app.data.model.PaintRateResponse> call, @NonNull Response<com.paintplanner.app.data.model.PaintRateResponse> response) {
                if (isAdded()) {
                    hideLoading();
                    if (response.isSuccessful() && response.body() != null) {
                        List<com.paintplanner.app.data.model.PaintRateResponse.PaintItem> items = response.body().getPaints();
                        if (items != null && !items.isEmpty()) {
                            renovationServices.clear();
                            renovationServices.addAll(items);
                            updateAdapters();
                        }
                    }
                }
            }
            @Override public void onFailure(@NonNull Call<com.paintplanner.app.data.model.PaintRateResponse> call, @NonNull Throwable t) {
                if (isAdded()) hideLoading();
            }
        });
    }

    private void updateAdapters() {
        if (binding == null) return;
        
        binding.etGrillPaintName.setAdapter(getPaintAdapter(grillPaints));
        binding.etGrillPaintName.setThreshold(0);
        
        binding.etGrillPaintName.setOnClickListener(v -> binding.etGrillPaintName.showDropDown());
        binding.tilGrillPaintName.setEndIconOnClickListener(v -> binding.etGrillPaintName.showDropDown());
        
        binding.etGrillPaintName.setOnItemClickListener((parent, view, position, id) -> {
            com.paintplanner.app.data.model.PaintRateResponse.PaintItem selected = 
                (com.paintplanner.app.data.model.PaintRateResponse.PaintItem) parent.getItemAtPosition(position);
            if (selected != null) {
                binding.etGrillPaintName.setText(selected.name, false);
                binding.etGrillRate.setText(String.valueOf(selected.rate));
                calculateGrillPrice();
            }
        });

        for (View v : exteriorPaintViews) {
            setupExteriorAdapter(v);
        }
        
        for (View v : extraServiceViews) {
            setupExtraServiceAdapter(v);
        }

        updateExteriorRatesFromLoadedList();
        updateGrillRateFromLoadedList();
    }

    private void updateExteriorRatesFromLoadedList() {
        for (View v : exteriorPaintViews) {
            android.widget.AutoCompleteTextView etName = v.findViewById(R.id.et_paint_name);
            com.google.android.material.textfield.TextInputEditText etRate = v.findViewById(R.id.et_rate);
            
            String paintName = etName != null ? etName.getText().toString().trim() : "";
            String rateStr = etRate != null ? etRate.getText().toString().trim() : "";
            
            if (!paintName.isEmpty() && (rateStr.isEmpty() || "0".equals(rateStr) || "0.0".equals(rateStr) || "0.00".equals(rateStr))) {
                double rate = getPaintRateFallback(paintName, "Exterior");
                if (rate > 0 && etRate != null) {
                    etRate.setText(String.valueOf(rate));
                    calculateExteriorPrice(v);
                }
            }
        }
    }

    private void updateGrillRateFromLoadedList() {
        String paintName = binding.etGrillPaintName.getText().toString().trim();
        String rateStr = binding.etGrillRate.getText().toString().trim();
        
        if (!paintName.isEmpty() && (rateStr.isEmpty() || "0".equals(rateStr) || "0.0".equals(rateStr) || "0.00".equals(rateStr))) {
            double rate = getPaintRateFallback(paintName, "Grill");
            if (rate > 0) {
                binding.etGrillRate.setText(String.valueOf(rate));
                calculateGrillPrice();
            }
        }
    }

    private void setupExtraServiceAdapter(View v) {
        android.widget.AutoCompleteTextView spinner = v.findViewById(R.id.et_service_name);
        com.google.android.material.textfield.TextInputEditText etRate = v.findViewById(R.id.et_service_rate);
        
        if (spinner != null && !renovationServices.isEmpty()) {
            spinner.setAdapter(getPaintAdapter(renovationServices));
            spinner.setThreshold(0);
            
            spinner.setOnClickListener(view -> spinner.showDropDown());
            spinner.setOnItemClickListener((parent, view, position, id) -> {
                com.paintplanner.app.data.model.PaintRateResponse.PaintItem selected = 
                    (com.paintplanner.app.data.model.PaintRateResponse.PaintItem) parent.getItemAtPosition(position);
                if (selected != null) {
                    spinner.setText(selected.name, false);
                    if (etRate != null) etRate.setText(String.valueOf(selected.rate));
                    calculateExtraServicePrice(v);
                }
            });
        }
    }

    private void setupExteriorAdapter(View v) {
        android.widget.AutoCompleteTextView spinner = v.findViewById(R.id.et_paint_name);
        com.google.android.material.textfield.TextInputLayout til = v.findViewById(R.id.til_exterior_paint);
        com.google.android.material.textfield.TextInputEditText etRate = v.findViewById(R.id.et_rate);
        if (spinner != null) {
            spinner.setAdapter(getPaintAdapter(exteriorPaints));
            spinner.setThreshold(0);
            
            spinner.setOnClickListener(view -> spinner.showDropDown());
            if (til != null) til.setEndIconOnClickListener(view -> spinner.showDropDown());
            
            spinner.setOnItemClickListener((parent, view, position, id) -> {
                com.paintplanner.app.data.model.PaintRateResponse.PaintItem selected = 
                    (com.paintplanner.app.data.model.PaintRateResponse.PaintItem) parent.getItemAtPosition(position);
                if (selected != null) {
                    spinner.setText(selected.name, false);
                    if (etRate != null) etRate.setText(String.valueOf(selected.rate));
                    calculateExteriorPrice(v);
                }
            });
        }
    }

    private android.widget.ArrayAdapter<com.paintplanner.app.data.model.PaintRateResponse.PaintItem> getPaintAdapter(List<com.paintplanner.app.data.model.PaintRateResponse.PaintItem> list) {
        return new android.widget.ArrayAdapter<com.paintplanner.app.data.model.PaintRateResponse.PaintItem>(requireContext(), R.layout.item_paint_dropdown, list) {
            @Override
            public boolean isEnabled(int position) {
                com.paintplanner.app.data.model.PaintRateResponse.PaintItem item = getItem(position);
                return item != null && !item.isHeader;
            }
            
            @NonNull
            @Override
            public android.widget.Filter getFilter() {
                // Disable filtering so all items are shown when dropdown is clicked
                return new android.widget.Filter() {
                    @Override
                    protected FilterResults performFiltering(CharSequence constraint) {
                        FilterResults results = new FilterResults();
                        results.values = list;
                        results.count = list.size();
                        return results;
                    }
                    @Override
                    protected void publishResults(CharSequence constraint, FilterResults results) {
                        notifyDataSetChanged();
                    }
                };
            }

            @NonNull
            @Override
            public View getView(int position, @androidx.annotation.Nullable View convertView, @NonNull ViewGroup parent) {
                return createView(position, convertView, parent);
            }
            @Override
            public View getDropDownView(int position, @androidx.annotation.Nullable View convertView, @NonNull ViewGroup parent) {
                return createView(position, convertView, parent);
            }
            private View createView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                android.widget.TextView text = view.findViewById(R.id.tv_paint_item);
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

    private void setupCalculations() {
        TextWatcher textureWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                calculateTexturePrice();
            }
            @Override public void afterTextChanged(Editable s) {}
        };
        binding.etTextureArea.addTextChangedListener(textureWatcher);
        binding.etTextureRate.addTextChangedListener(textureWatcher);

        TextWatcher grillWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                calculateGrillPrice();
            }
            @Override public void afterTextChanged(Editable s) {}
        };
        binding.etGrillArea.addTextChangedListener(grillWatcher);
        binding.etGrillRate.addTextChangedListener(grillWatcher);
    }

    private void calculateTexturePrice() {
        try {
            String areaStr = binding.etTextureArea.getText().toString();
            String rateStr = binding.etTextureRate.getText().toString();
            if (!areaStr.isEmpty() && !rateStr.isEmpty()) {
                double area = Double.parseDouble(areaStr);
                double rate = Double.parseDouble(rateStr);
                binding.etTexturePrice.setText(String.format(java.util.Locale.US, "%.2f", area * rate));
            } else {
                binding.etTexturePrice.setText("");
            }
        } catch (Exception e) {
            binding.etTexturePrice.setText("");
        }
    }

    private void calculateGrillPrice() {
        try {
            String areaStr = binding.etGrillArea.getText().toString();
            String rateStr = binding.etGrillRate.getText().toString();
            if (!areaStr.isEmpty() && !rateStr.isEmpty()) {
                double area = Double.parseDouble(areaStr);
                double rate = Double.parseDouble(rateStr);
                binding.etGrillTotalPrice.setText(String.format(java.util.Locale.US, "%.2f", area * rate));
            } else {
                binding.etGrillTotalPrice.setText("");
            }
        } catch (Exception e) {
            binding.etGrillTotalPrice.setText("");
        }
    }

    private void calculateExteriorPrice(View view) {
        com.google.android.material.textfield.TextInputEditText etArea = view.findViewById(R.id.et_area);
        com.google.android.material.textfield.TextInputEditText etRate = view.findViewById(R.id.et_rate);
        com.google.android.material.textfield.TextInputEditText etTotalPrice = view.findViewById(R.id.et_total_price);

        try {
            String areaStr = etArea.getText().toString();
            String rateStr = etRate.getText().toString();
            if (!areaStr.isEmpty() && !rateStr.isEmpty()) {
                double area = Double.parseDouble(areaStr);
                double rate = Double.parseDouble(rateStr);
                etTotalPrice.setText(String.format(java.util.Locale.US, "%.2f", area * rate));
            } else {
                etTotalPrice.setText("");
            }
        } catch (Exception e) {
            etTotalPrice.setText("");
        }
    }

    private void setupExteriorCalculation(View view) {
        com.google.android.material.textfield.TextInputEditText etArea = view.findViewById(R.id.et_area);
        com.google.android.material.textfield.TextInputEditText etRate = view.findViewById(R.id.et_rate);

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                calculateExteriorPrice(view);
            }
            @Override public void afterTextChanged(Editable s) {}
        };
        etArea.addTextChangedListener(watcher);
        etRate.addTextChangedListener(watcher);
    }

    private void calculateExtraServicePrice(View view) {
        com.google.android.material.textfield.TextInputEditText etArea = view.findViewById(R.id.et_service_area);
        com.google.android.material.textfield.TextInputEditText etRate = view.findViewById(R.id.et_service_rate);
        com.google.android.material.textfield.TextInputEditText etTotalPrice = view.findViewById(R.id.et_service_price);

        try {
            String areaStr = etArea.getText().toString();
            String rateStr = etRate.getText().toString();
            if (!areaStr.isEmpty() && !rateStr.isEmpty()) {
                double area = Double.parseDouble(areaStr);
                double rate = Double.parseDouble(rateStr);
                etTotalPrice.setText(String.format(java.util.Locale.US, "%.2f", area * rate));
            } else {
                etTotalPrice.setText("");
            }
        } catch (Exception e) {
            etTotalPrice.setText("");
        }
    }

    private void setupExtraServiceCalculation(View view) {
        com.google.android.material.textfield.TextInputEditText etArea = view.findViewById(R.id.et_service_area);
        com.google.android.material.textfield.TextInputEditText etRate = view.findViewById(R.id.et_service_rate);

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                calculateExtraServicePrice(view);
            }
            @Override public void afterTextChanged(Editable s) {}
        };
        etArea.addTextChangedListener(watcher);
        etRate.addTextChangedListener(watcher);
    }

    private void addExteriorPaintItem() {
        View view = getLayoutInflater().inflate(R.layout.item_exterior_paint, binding.layoutExteriorPaintsContainer, false);
        setupExteriorCalculation(view);
        binding.layoutExteriorPaintsContainer.addView(view);
        exteriorPaintViews.add(view);
        setupExteriorAdapter(view); // Set adapter immediately
    }

    private void addExtraServiceItem() {
        View view = getLayoutInflater().inflate(R.layout.item_extra_service, binding.layoutExtraServicesContainer, false);
        
        // Setup dropdown for service name with available renovation works
        android.widget.AutoCompleteTextView etName = view.findViewById(R.id.et_service_name);
        
        // Fallback hardcoded list if database fetch is pending or empty
        if (renovationServices.isEmpty()) {
            String[] renovationWorks = {
                "POP Work", "Kitchen Renovation", "Kitchen Modular", "Electrical Work", 
                "Tiles Work", "Fabrication Work", "Pigeon Net Fixing", "Internal Civil Work", 
                "Carpentry Work"
            };
            android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, renovationWorks);
            etName.setAdapter(adapter);
        } else {
            setupExtraServiceAdapter(view);
        }

        setupExtraServiceCalculation(view);

        // Setup delete button listener
        View btnDelete = view.findViewById(R.id.btn_delete_service);
        if (btnDelete != null) {
            btnDelete.setOnClickListener(v -> {
                binding.layoutExtraServicesContainer.removeView(view);
                extraServiceViews.remove(view);
            });
        }

        binding.layoutExtraServicesContainer.addView(view);
        extraServiceViews.add(view);
    }

    private void restoreUI(Map<String, Object> data) {
        if (data == null || !data.containsKey("addons")) return;
        List<Map<String, Object>> addons = (List<Map<String, Object>>) data.get("addons");
        if (addons == null) return;

        boolean firstExteriorFound = false;
        boolean firstExtraFound = false;

        for (Map<String, Object> addon : addons) {
            String name = addon.containsKey("service_name") ? String.valueOf(addon.get("service_name")) : String.valueOf(addon.get("name"));
            if (name == null || name.equals("null")) name = "";
            
            String area = String.valueOf(addon.get("area"));
            // Clean paint type: strip any legacy rate suffix like " (₹18.0/sqft)"
            String paint = addon.get("paint_type") != null ? String.valueOf(addon.get("paint_type")) : "";
            if (paint.contains(" (₹")) {
                paint = paint.substring(0, paint.indexOf(" (₹")).trim();
            }

            if (name.startsWith("Exterior Paint") || (addon.containsKey("name") && String.valueOf(addon.get("name")).startsWith("Exterior Paint"))) {
                binding.cbExteriorPaint.setChecked(true);
                View view;
                if (!firstExteriorFound) {
                    if (exteriorPaintViews.isEmpty()) addExteriorPaintItem();
                    view = exteriorPaintViews.get(0);
                    firstExteriorFound = true;
                } else {
                    view = getLayoutInflater().inflate(R.layout.item_exterior_paint, binding.layoutExteriorPaintsContainer, false);
                    setupExteriorCalculation(view);
                    binding.layoutExteriorPaintsContainer.addView(view);
                    exteriorPaintViews.add(view);
                }
                setupExteriorAdapter(view);
                
                android.widget.AutoCompleteTextView etName = view.findViewById(R.id.et_paint_name);
                com.google.android.material.textfield.TextInputEditText etArea = view.findViewById(R.id.et_area);
                com.google.android.material.textfield.TextInputEditText etRate = view.findViewById(R.id.et_rate);
                com.google.android.material.textfield.TextInputEditText etTotalPrice = view.findViewById(R.id.et_total_price);
                
                if (etName != null) etName.setText(paint, false);
                if (etArea != null) etArea.setText(area);
                if (etRate != null && addon.containsKey("rate")) etRate.setText(String.valueOf(addon.get("rate")));
                if (etTotalPrice != null && addon.containsKey("total_price")) etTotalPrice.setText(String.valueOf(addon.get("total_price")));
                
            } else if (name.startsWith("Grill Painting") || (addon.containsKey("name") && String.valueOf(addon.get("name")).startsWith("Grill Painting"))) {
                binding.cbGrillPainting.setChecked(true);
                binding.detailsGrillPainting.setVisibility(View.VISIBLE);
                // paint_type holds the paint name (e.g. "same shade") without the rate suffix
                binding.etGrillPaintName.setText(paint, false);
                binding.etGrillArea.setText(area);
                if (addon.containsKey("rate")) binding.etGrillRate.setText(String.valueOf(addon.get("rate")));
                if (addon.containsKey("total_price")) binding.etGrillTotalPrice.setText(String.valueOf(addon.get("total_price")));
            } else if (name.contains("Door Painting")) {
                binding.cbDoorPainting.setChecked(true);
                binding.etDoorUnits.setText(area);
            } else if (name.contains("Waterproofing")) {
                binding.cbWaterproofing.setChecked(true);
                binding.etWaterproofingArea.setText(area);
            } else if (name.contains("Grouting")) {
                binding.cbGrouting.setChecked(true);
                binding.etGroutingUnits.setText(area);
            } else if (name.contains("Wallpaper Installation")) {
                binding.cbWallpaper.setChecked(true);
                binding.etWallpaperArea.setText(area);
            } else if (name.contains("Texture")) {
                binding.cbTexture.setChecked(true);
                binding.etTextureArea.setText(area);
                binding.etTextureType.setText(paint);
                if (addon.containsKey("rate")) binding.etTextureRate.setText(String.valueOf(addon.get("rate")));
                if (addon.containsKey("total_price")) binding.etTexturePrice.setText(String.valueOf(addon.get("total_price")));
            } else {
                // Default to Extra Service for any other names
                binding.cbExtraService.setChecked(true);
                String displayName = name.replace("Service: ", "");
                
                View view;
                if (!firstExtraFound) {
                    if (extraServiceViews.isEmpty()) addExtraServiceItem();
                    view = extraServiceViews.get(0);
                    firstExtraFound = true;
                } else {
                    addExtraServiceItem();
                    view = extraServiceViews.get(extraServiceViews.size() - 1);
                }
                
                android.widget.AutoCompleteTextView etServiceName = view.findViewById(R.id.et_service_name);
                if (etServiceName != null) {
                    etServiceName.setText(displayName, false);
                }

                com.google.android.material.textfield.TextInputEditText etArea = view.findViewById(R.id.et_service_area);
                com.google.android.material.textfield.TextInputEditText etRate = view.findViewById(R.id.et_service_rate);
                com.google.android.material.textfield.TextInputEditText etServicePrice = view.findViewById(R.id.et_service_price);
                
                if (etArea != null) etArea.setText(area);
                if (etRate != null && addon.containsKey("rate")) etRate.setText(String.valueOf(addon.get("rate")));
                if (etServicePrice != null) {
                    if (addon.containsKey("total_price")) etServicePrice.setText(String.valueOf(addon.get("total_price")));
                    else if (addon.containsKey("manual_price")) etServicePrice.setText(String.valueOf(addon.get("manual_price")));
                }
            }
        }
    }

    private void fetchMaterialPrices() {
        ApiClient.getApiService().getMaterialPrices().enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(@NonNull Call<Map<String, Object>> call, @NonNull Response<Map<String, Object>> response) {
                if (isAdded() && response.isSuccessful() && response.body() != null) {
                    Map<String, Object> body = response.body();
                    if (Boolean.TRUE.equals(body.get("success")) && body.get("prices") instanceof Map) {
                        Map<String, Double> prices = (Map<String, Double>) body.get("prices");
                        if (prices.containsKey("Door")) binding.tilDoorUnits.setHelperText("Rate: ₹" + prices.get("Door").intValue() + " / unit");
                        if (prices.containsKey("Grouting")) binding.tilGroutingUnits.setHelperText("Rate: ₹" + prices.get("Grouting").intValue() + " / unit");
                        if (prices.containsKey("Waterproofing")) binding.tilWaterproofingArea.setHelperText("Rate: ₹" + prices.get("Waterproofing").intValue() + " / sqft");
                        if (prices.containsKey("Wallpaper")) binding.tilWallpaperArea.setHelperText("Rate: ₹" + prices.get("Wallpaper").intValue() + " / sqft");
                    }
                }
            }
            @Override public void onFailure(@NonNull Call<Map<String, Object>> call, @NonNull Throwable t) {}
        });
    }

    private void setupCheckboxes() {
        binding.cbExteriorPaint.setOnCheckedChangeListener((v, checked) -> binding.detailsExteriorPaint.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.cbGrillPainting.setOnCheckedChangeListener((v, checked) -> binding.detailsGrillPainting.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.cbDoorPainting.setOnCheckedChangeListener((v, checked) -> binding.detailsDoorPainting.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.cbWaterproofing.setOnCheckedChangeListener((v, checked) -> binding.detailsWaterproofing.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.cbGrouting.setOnCheckedChangeListener((v, checked) -> binding.detailsGrouting.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.cbWallpaper.setOnCheckedChangeListener((v, checked) -> binding.detailsWallpaper.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.cbTexture.setOnCheckedChangeListener((v, checked) -> binding.detailsTexture.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.cbExtraService.setOnCheckedChangeListener((v, checked) -> binding.detailsExtraService.setVisibility(checked ? View.VISIBLE : View.GONE));
    }

    private void saveAddonsAndGoToQuotation() {
        saveAddonsToLocal();
        
        Bundle args = getArguments();
        String enquiryId = "1";
        if (args != null) {
            enquiryId = args.getString("enquiryId", args.getString("enquiry_id", "1"));
        }
        final String finalEnquiryId = enquiryId;
        final String customerName = args != null ? args.getString("customerName", "Customer") : "Customer";
        final String phoneNumber = args != null ? args.getString("phoneNumber", "") : "";
        final boolean isRenovation = args != null && args.getBoolean("isRenovation", false);
        // isUpdate = true means the partner is editing an existing quotation, NOT completing a new inspection
        final boolean isUpdate = args != null && args.getBoolean("isUpdate", false);

        Map<String, Object> addonData = viewModel.getAddonData();
        if (addonData == null) {
            navigateToQuotation(finalEnquiryId, customerName, phoneNumber, isRenovation);
            return;
        }

        binding.btnSave.setEnabled(false);
        binding.btnSave.setText("Saving...");

        if (isRenovation) {
            // Collect addons and ensure they have the full ID and status
            List<Map<String, Object>> addons = (List<Map<String, Object>>) addonData.get("addons");
            if (addons != null) {
                for (Map<String, Object> addon : addons) {
                    addon.put("enquiry_id", finalEnquiryId);
                    addon.put("status", "pending");
                }
            }

            Map<String, Object> renovationRequest = new HashMap<>();
            renovationRequest.put("enquiry_id", finalEnquiryId);
            renovationRequest.put("addons", addons);

            // Save Renovation Details to DB
            ApiClient.getApiService().saveHomeRenovation(renovationRequest).enqueue(new Callback<AuthResponse>() {
                @Override
                public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                    if (isAdded()) {
                        if (isUpdate) {
                            // Update mode: just navigate to quotation, don't change lead status
                            navigateToQuotation(finalEnquiryId, customerName, phoneNumber, true);
                        } else {
                            // Fresh inspection: update status to "Inspection Completed" so it moves to Done in Leads and My Jobs Pending
                            ApiClient.getApiService().updateEnquiryStatus(finalEnquiryId, "Inspection Completed").enqueue(new Callback<AuthResponse>() {
                                @Override public void onResponse(Call<AuthResponse> c, Response<AuthResponse> r) {
                                    if (isAdded()) navigateToQuotation(finalEnquiryId, customerName, phoneNumber, true);
                                }
                                @Override public void onFailure(Call<AuthResponse> c, Throwable t) {
                                    if (isAdded()) navigateToQuotation(finalEnquiryId, customerName, phoneNumber, true);
                                }
                            });
                        }
                    }
                }
                @Override
                public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                    if (isAdded()) {
                        ToastUtils.show(getContext(), "Local save only (Server sync failed)");
                        navigateToQuotation(finalEnquiryId, customerName, phoneNumber, true);
                    }
                }
            });
        } else {
            if (!finalEnquiryId.equals("1") && !finalEnquiryId.equals("0")) {
                ApiClient.getApiService().savePaintingAddons(addonData).enqueue(new Callback<com.paintplanner.app.data.model.AuthResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Response<com.paintplanner.app.data.model.AuthResponse> response) {
                        if (isAdded()) {
                            if (isUpdate) {
                                // Update mode: just navigate to quotation, don't change lead status
                                navigateToQuotation(finalEnquiryId, customerName, phoneNumber, false);
                            } else {
                                // Fresh inspection: update status so it moves to Done in Leads and Pending in My Jobs
                                ApiClient.getApiService().updateEnquiryStatus(finalEnquiryId, "Inspection Completed").enqueue(new Callback<AuthResponse>() {
                                    @Override public void onResponse(Call<AuthResponse> c, Response<AuthResponse> r) {
                                        if (isAdded()) navigateToQuotation(finalEnquiryId, customerName, phoneNumber, false);
                                    }
                                    @Override public void onFailure(Call<AuthResponse> c, Throwable t) {
                                        if (isAdded()) navigateToQuotation(finalEnquiryId, customerName, phoneNumber, false);
                                    }
                                });
                            }
                        }
                    }
                    @Override
                    public void onFailure(@NonNull Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Throwable t) {
                        if (isAdded()) {
                            navigateToQuotation(finalEnquiryId, customerName, phoneNumber, false);
                        }
                    }
                });
            } else {
                navigateToQuotation(finalEnquiryId, customerName, phoneNumber, false);
            }
        }
    }

    private void navigateToQuotation(String enquiryId, String customerName, String phoneNumber, boolean isQuickQuotation) {
        Bundle bundle = new Bundle();
        bundle.putString("enquiryId", enquiryId);
        bundle.putString("customerName", customerName);
        bundle.putString("customerPhone", phoneNumber);
        bundle.putBoolean("shouldAutoShare", false);
        bundle.putBoolean("autoGeneratePdf", false);
        bundle.putBoolean("isQuickQuotation", isQuickQuotation);
        bundle.putBoolean("isUpdate", getArguments() != null && getArguments().getBoolean("isUpdate", false));
        
        Navigation.findNavController(binding.getRoot()).navigate(R.id.fullQuotationFragment, bundle);
    }

    private void saveAddonsToLocal() {
        Bundle args = getArguments();
        String enquiryId = "1";
        if (args != null) {
            enquiryId = args.getString("enquiryId", args.getString("enquiry_id", "1"));
        }
        
        PreferenceManager pref = new PreferenceManager(requireContext());
        String userId = pref.getUserId();
        String customerName = "Customer";
        if (args != null) customerName = args.getString("customerName", args.getString("name", "Customer"));

        List<Map<String, Object>> addons = new ArrayList<>();

        if (binding.cbExteriorPaint.isChecked()) {
            for (View v : exteriorPaintViews) {
                android.widget.AutoCompleteTextView etName = v.findViewById(R.id.et_paint_name);
                com.google.android.material.textfield.TextInputEditText etArea = v.findViewById(R.id.et_area);
                com.google.android.material.textfield.TextInputEditText etRate = v.findViewById(R.id.et_rate);
                com.google.android.material.textfield.TextInputEditText etTotalPrice = v.findViewById(R.id.et_total_price);
                
                String nameStr = etName != null && etName.getText() != null ? etName.getText().toString().trim() : "";
                String areaStr = etArea != null && etArea.getText() != null ? etArea.getText().toString().trim() : "";
                if (!areaStr.isEmpty() && !nameStr.isEmpty()) {
                    Map<String, Object> addonMap = createAddonMap("Exterior Paint: " + nameStr, areaStr, nameStr);
                    try {
                        if (etRate != null && !etRate.getText().toString().isEmpty()) addonMap.put("rate", Double.parseDouble(etRate.getText().toString()));
                        if (etTotalPrice != null && !etTotalPrice.getText().toString().isEmpty()) addonMap.put("total_price", Double.parseDouble(etTotalPrice.getText().toString()));
                    } catch (Exception ignored) {}
                    addons.add(addonMap);
                }
            }
        }
        if (binding.cbGrillPainting.isChecked()) {
            String grillPaintName = binding.etGrillPaintName.getText() != null ? binding.etGrillPaintName.getText().toString().trim() : "";
            // Use clean service name "Grill Painting" so restoreUI always matches correctly
            // paint name is stored in paint_type field
            Map<String, Object> grill = createAddonMap("Grill Painting", binding.etGrillArea.getText(), grillPaintName);
            try {
                if (!binding.etGrillRate.getText().toString().isEmpty()) grill.put("rate", Double.parseDouble(binding.etGrillRate.getText().toString()));
                if (!binding.etGrillTotalPrice.getText().toString().isEmpty()) grill.put("total_price", Double.parseDouble(binding.etGrillTotalPrice.getText().toString()));
            } catch (Exception ignored) {}
            addons.add(grill);
        }
        if (binding.cbDoorPainting.isChecked()) {
            Map<String, Object> door = createAddonMap("Door Painting", binding.etDoorUnits.getText(), "Standard");
            double area = (Double) door.get("area");
            door.put("rate", 888.0);
            door.put("total_price", area * 888.0);
            addons.add(door);
        }
        if (binding.cbWaterproofing.isChecked()) {
            Map<String, Object> water = createAddonMap("Waterproofing", binding.etWaterproofingArea.getText(), "Waterproofing");
            double area = (Double) water.get("area");
            water.put("rate", 45.0);
            water.put("total_price", area * 45.0);
            addons.add(water);
        }
        if (binding.cbGrouting.isChecked()) {
            Map<String, Object> grout = createAddonMap("Grouting", binding.etGroutingUnits.getText(), "Standard");
            double area = (Double) grout.get("area");
            grout.put("rate", 516.0);
            grout.put("total_price", area * 516.0);
            addons.add(grout);
        }
        if (binding.cbWallpaper.isChecked()) {
            Map<String, Object> wallpaper = createAddonMap("Wallpaper Installation", binding.etWallpaperArea.getText(), "Wallpaper (Not Included)");
            double area = (Double) wallpaper.get("area");
            wallpaper.put("rate", 25.0);
            wallpaper.put("total_price", area * 25.0);
            addons.add(wallpaper);
        }
        if (binding.cbTexture.isChecked()) {
            Map<String, Object> texture = createAddonMap("Texture: " + binding.etTextureType.getText(), binding.etTextureArea.getText(), binding.etTextureType.getText());
            try {
                if (!binding.etTextureRate.getText().toString().isEmpty()) texture.put("rate", Double.parseDouble(binding.etTextureRate.getText().toString()));
                if (!binding.etTexturePrice.getText().toString().isEmpty()) texture.put("total_price", Double.parseDouble(binding.etTexturePrice.getText().toString()));
            } catch (Exception ignored) {}
            addons.add(texture);
        }
        if (binding.cbExtraService.isChecked()) {
            for (View v : extraServiceViews) {
                android.widget.AutoCompleteTextView etName = v.findViewById(R.id.et_service_name);
                com.google.android.material.textfield.TextInputEditText etArea = v.findViewById(R.id.et_service_area);
                com.google.android.material.textfield.TextInputEditText etRate = v.findViewById(R.id.et_service_rate);
                com.google.android.material.textfield.TextInputEditText etPrice = v.findViewById(R.id.et_service_price);
                
                String serviceName = etName != null && etName.getText() != null ? etName.getText().toString().trim() : "";
                if (!serviceName.isEmpty()) {
                    String areaStr = etArea != null && etArea.getText() != null ? etArea.getText().toString() : "1";
                    Map<String, Object> service = createAddonMap(serviceName, areaStr, serviceName);
                    service.put("display_name", "Service: " + serviceName);
                    try {
                        if (etRate != null && !etRate.getText().toString().isEmpty()) service.put("rate", Double.parseDouble(etRate.getText().toString()));
                        String priceStr = etPrice != null && etPrice.getText() != null ? etPrice.getText().toString().trim() : "";
                        service.put("total_price", priceStr.isEmpty() ? 0.0 : Double.parseDouble(priceStr));
                    } catch (Exception ignored) { service.put("total_price", 0.0); }
                    addons.add(service);
                }
            }
        }

        Map<String, Object> request = new HashMap<>();
        request.put("enquiry_id", enquiryId);
        request.put("user_id", userId);
        request.put("customer_name", customerName);
        
        // Inject enquiry_id into each addon row to match DB structure
        for (Map<String, Object> addon : addons) {
            addon.put("enquiry_id", enquiryId);
        }

        request.put("addons", addons);
        viewModel.saveAddonData(request);
        
        if (!enquiryId.isEmpty() && !enquiryId.equals("0")) {
            viewModel.persistToLocal(requireContext(), enquiryId);
        }
        
        ToastUtils.show(getContext(), "Addons updated");
        Bundle result = new Bundle();
        result.putString("roomName", "Painting Addon");
        if (!addons.isEmpty()) getParentFragmentManager().setFragmentResult("room_completed", result);
        
        final boolean isRenovation = getArguments() != null && getArguments().getBoolean("isRenovation", false);
        if (!isRenovation) {
            Navigation.findNavController(binding.getRoot()).navigateUp();
        }
    }

    private Map<String, Object> createAddonMap(String name, Object areaObj, Object paintObj) {
        Map<String, Object> map = new HashMap<>();
        map.put("name", name);
        map.put("service_name", name);
        String areaStr = areaObj != null ? areaObj.toString() : "0";
        String paint = paintObj != null ? paintObj.toString() : "";
        if (paint.contains("\n")) paint = paint.split("\n")[0].trim();
        else paint = paint.trim();
        double val = 0;
        try { val = Double.parseDouble(areaStr); } catch (Exception ignored) {}
        map.put("area", val);
        map.put("paint_type", paint);
        return map;
    }

    private double getPaintRateFallback(String paintName, String category) {
        if (paintName == null || paintName.isEmpty()) return 0;
        if ("Exterior".equalsIgnoreCase(category)) {
            for (com.paintplanner.app.data.model.PaintRateResponse.PaintItem p : exteriorPaints) {
                if (paintName.equalsIgnoreCase(p.name)) return p.rate;
            }
        } else if ("Grill".equalsIgnoreCase(category)) {
            for (com.paintplanner.app.data.model.PaintRateResponse.PaintItem p : grillPaints) {
                if (paintName.equalsIgnoreCase(p.name)) return p.rate;
            }
        }
        return 0;
    }
}
