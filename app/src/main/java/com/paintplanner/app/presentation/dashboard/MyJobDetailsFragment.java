package com.paintplanner.app.presentation.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.data.remote.ApiClient;
import com.paintplanner.app.databinding.FragmentMyJobDetailsBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

import java.util.List;

public class MyJobDetailsFragment extends BaseFragment<FragmentMyJobDetailsBinding> {

    private String currentBhkType = "";
    private String currentPreferences = "";
    private boolean hasRooms = false;
    private boolean hasImages = false;
    private boolean hasForm = false;

    @Override
    protected FragmentMyJobDetailsBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        return FragmentMyJobDetailsBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        Bundle args = getArguments();
        if (args != null) {
            String status = args.getString("status", "Pending");
            String name = args.getString("name", "Customer Name");
            if (name == null || name.isEmpty() || name.equalsIgnoreCase("Unknown") || name.equalsIgnoreCase("Unknown Customer")) {
                name = args.getString("workType", "New Job");
            }
            binding.tvDetailCustomerName.setText(name);
            
            String displayStatus = status;
            if ("Accepted".equalsIgnoreCase(status) || "Inspected".equalsIgnoreCase(status) || "Inspection Completed".equalsIgnoreCase(status)) {
                displayStatus = "Pending";
            }
            binding.tvDetailStatus.setText(displayStatus);
            updateStatusBadge(displayStatus);

            binding.tvDetailWorkType.setText(args.getString("workType", "Inspection"));
            binding.tvDetailAddress.setText(args.getString("address", "Address detail"));
            String initialService = args.getString("service", "Painting");
            binding.tvDetailService.setText(initialService);
            binding.tvDetailInterested.setText(classifyService(initialService));
            binding.tvDetailDatetime.setText(args.getString("dateTime", "Date detail"));
            binding.tvDetailPhone.setText(args.getString("phone", "Not provided"));
            
            String area = args.getString("area", "Not set");
            if (area != null && !area.isEmpty() && !area.toLowerCase().contains("sqft") && !area.equalsIgnoreCase("Not set")) {
                area = area + " sqft";
            }
            binding.tvDetailArea.setText(area);

            String enquiryId = args.getString("enquiryId", "");
            if (!enquiryId.isEmpty()) {
                binding.tvDetailId.setText(enquiryId.startsWith("#") ? enquiryId : "#" + enquiryId);
                fetchJobDetails(enquiryId);
                
                // Also check local storage for My Jobs flow
                String cleanId = enquiryId.replaceAll("[^0-9]", "");
                if (SharedInspectionViewModel.hasLocalData(requireContext(), cleanId)) {
                    binding.btnStartWork.setVisibility(View.GONE);
                    binding.btnContinueInspection.setVisibility(View.VISIBLE);
                    updateInspectionButtonState(status);
                }
            } else {
                binding.tvDetailId.setVisibility(android.view.View.GONE);
            }

            boolean isCompleted = "Completed".equalsIgnoreCase(status) || "Complete".equalsIgnoreCase(status) || 
                                  "Finished".equalsIgnoreCase(status) || "Done".equalsIgnoreCase(status) ||
                                  "Finish".equalsIgnoreCase(status) || "Success".equalsIgnoreCase(status) ||
                                  "Work Completed".equalsIgnoreCase(status) || "Work Finished".equalsIgnoreCase(status) ||
                                  "Closed".equalsIgnoreCase(status) || "Job Done".equalsIgnoreCase(status);

            // Button Visibility Logic
            if (isCompleted) {
                binding.btnCompleteJob.setVisibility(android.view.View.GONE);
                binding.btnStartWork.setVisibility(android.view.View.GONE);
                binding.btnCancelJob.setVisibility(android.view.View.GONE);
                binding.btnUpdateQuotation.setVisibility(android.view.View.GONE);
                binding.btnContinueInspection.setVisibility(android.view.View.GONE);
                binding.btnShowFullWork.setVisibility(android.view.View.GONE);
            } else if ("Ongoing".equalsIgnoreCase(status) || "In Progress".equalsIgnoreCase(status)) {
                binding.btnCompleteJob.setVisibility(android.view.View.VISIBLE);
                binding.btnStartWork.setVisibility(android.view.View.GONE);
                binding.btnCancelJob.setVisibility(android.view.View.GONE);
                binding.btnUpdateQuotation.setVisibility(android.view.View.GONE);
                binding.btnContinueInspection.setVisibility(android.view.View.GONE);
                binding.btnShowFullWork.setVisibility(android.view.View.VISIBLE);
                updateInspectionButtonState(status);
            } else if ("Inspected".equalsIgnoreCase(status) || "Inspection Completed".equalsIgnoreCase(status) || "Accepted".equalsIgnoreCase(status) || "Pending".equalsIgnoreCase(status) || "New".equalsIgnoreCase(status)) {
                binding.btnCompleteJob.setVisibility(android.view.View.GONE);
                binding.btnStartWork.setVisibility(android.view.View.VISIBLE);
                binding.btnCancelJob.setVisibility(android.view.View.VISIBLE);
                binding.btnContinueInspection.setVisibility(android.view.View.GONE);
                binding.btnShowFullWork.setVisibility(android.view.View.VISIBLE);
                
                // Show Update Quotation button by default in these states
                binding.btnUpdateQuotation.setVisibility(android.view.View.VISIBLE);
                updateInspectionButtonState(status);
            }
        }

        binding.btnContinueInspection.setOnClickListener(v -> {
            String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
            String phone = getArguments() != null ? getArguments().getString("phone", "") : "";
            String name = binding.tvDetailCustomerName.getText().toString();
            
            if (!enquiryId.isEmpty()) {
                String cleanId = enquiryId.replaceAll("[^0-9]", "");
                Bundle args2 = new Bundle();
                args2.putString("enquiryId", cleanId);
                args2.putString("phoneNumber", phone);
                args2.putString("customerName", name);
                args2.putString("bhkType", currentBhkType);
                args2.putString("preferences", currentPreferences);
                args2.putBoolean("isContinue", true);
                
                // If we have local data, load it and directly show the page where the user exited
                if (SharedInspectionViewModel.hasLocalData(requireContext(), cleanId)) {
                    SharedInspectionViewModel viewModel = new androidx.lifecycle.ViewModelProvider(requireActivity())
                            .get(SharedInspectionViewModel.class);
                    viewModel.loadFromLocal(requireContext(), cleanId);
                    
                    String lastStep = viewModel.getLastStep();
                    if ("renovation_addons".equals(lastStep)) {
                        args2.putBoolean("isRenovation", true);
                        Navigation.findNavController(v).navigate(R.id.paintingAddonsFragment, args2);
                    } else if ("measurement".equals(lastStep)) {
                        Navigation.findNavController(v).navigate(R.id.action_myJobDetails_to_inspectionMeasurement, args2);
                    } else if ("bhk".equals(lastStep)) {
                        Navigation.findNavController(v).navigate(R.id.action_myJobDetails_to_inspectionBhk, args2);
                    } else if ("questionnaire".equals(lastStep)) {
                        Navigation.findNavController(v).navigate(R.id.action_myJobDetails_to_inspectionForm, args2);
                    } else if ("photos".equals(lastStep)) {
                        Navigation.findNavController(v).navigate(R.id.action_myJobDetails_to_uploadImages, args2);
                    } else {
                        // Default fallback (first screen in flow)
                        Navigation.findNavController(v).navigate(R.id.action_myJobDetails_to_uploadImages, args2);
                    }
                    return;
                }
                
                if (hasRooms) {
                    // BHK selection and rooms completed, go to Measurement list
                    Navigation.findNavController(v).navigate(R.id.action_myJobDetails_to_inspectionMeasurement, args2);
                } else if (hasForm) {
                    // Questionnaire completed, go to BHK selection
                    Navigation.findNavController(v).navigate(R.id.action_myJobDetails_to_inspectionBhk, args2);
                } else if (hasImages) {
                    // Images uploaded, go to Questionnaire
                    Navigation.findNavController(v).navigate(R.id.action_myJobDetails_to_inspectionForm, args2);
                } else {
                    // Just started (no images yet), go to Upload Images
                    Navigation.findNavController(v).navigate(R.id.action_myJobDetails_to_uploadImages, args2);
                }
            }
        });

        binding.btnUpdateQuotation.setOnClickListener(v -> {
            String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
            String phone = getArguments() != null ? getArguments().getString("phone", "") : "";
            String name = binding.tvDetailCustomerName.getText().toString();
            String serviceText = binding.tvDetailService.getText().toString().toLowerCase();
            String preferencesText = binding.tvDetailInterested.getText().toString().toLowerCase();
            
            // Check if it's a renovation enquiry (comprehensive list of renovation keywords)
            boolean isRenovation = serviceText.contains("renovation") || 
                                 serviceText.contains("decoration") ||
                                 serviceText.contains("pop work") ||
                                 serviceText.contains("modular") ||
                                 serviceText.contains("civil") ||
                                 serviceText.contains("tiles") ||
                                 serviceText.contains("carpentry") ||
                                 preferencesText.contains("renovation") ||
                                 preferencesText.contains("decoration") ||
                                 preferencesText.contains("pop work") ||
                                 preferencesText.contains("modular");

            if (!enquiryId.isEmpty()) {
                String cleanId = enquiryId.replaceAll("[^0-9]", "");
                Bundle args2 = new Bundle();
                args2.putString("enquiryId", cleanId);
                args2.putString("phoneNumber", phone);
                args2.putString("customerName", name);
                args2.putString("bhkType", currentBhkType);
                args2.putBoolean("isUpdate", true);
                
                // Clear old inspection data for a clean update session
                new androidx.lifecycle.ViewModelProvider(requireActivity())
                        .get(SharedInspectionViewModel.class).clearData();

                if (isRenovation) {
                    args2.putBoolean("isRenovation", true);
                    // Pass the main service name as default workDone if possible
                    String mainWork = binding.tvDetailInterested.getText().toString();
                    args2.putString("workDone", mainWork);

                    Navigation.findNavController(v).navigate(R.id.paintingAddonsFragment, args2);
                } else {
                    // For standard painting, go to room-by-room measurements page
                    Navigation.findNavController(v).navigate(R.id.action_myJobDetails_to_inspectionMeasurement, args2);
                }
            }
        });

        binding.btnCancelJob.setOnClickListener(v -> {
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Cancel Job")
                    .setMessage("Are you sure you want to cancel this job?")
                    .setPositiveButton("Yes, Cancel", (dialog, which) -> {
                        String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
                        if (!enquiryId.isEmpty()) {
                            updateEnquiryStatus(enquiryId, "Cancelled");
                        }
                    })
                    .setNegativeButton("No", null)
                    .show();
        });

        binding.btnStartWork.setOnClickListener(v -> {
            if ("View Quotation".equalsIgnoreCase(binding.btnStartWork.getText().toString())) {
                String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
                if (!enquiryId.isEmpty()) {
                    fetchAndOpenQuotationPdf(enquiryId, v);
                }
                return;
            }

            String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
            String phone = getArguments() != null ? getArguments().getString("phone", "") : "";
            String name = binding.tvDetailCustomerName.getText().toString();
            
            if (!enquiryId.isEmpty()) {
                Bundle args2 = new Bundle();
                args2.putString("enquiryId", enquiryId.replaceAll("[^0-9]", ""));
                args2.putString("phoneNumber", phone);
                args2.putString("customerName", name);
                
                // Combine Service Type and Interested In for better keyword detection
                String combinedPrefs = binding.tvDetailService.getText().toString() + " | " + 
                                      binding.tvDetailInterested.getText().toString();
                args2.putString("preferences", combinedPrefs);
                args2.putBoolean("isStartWork", true);
                Navigation.findNavController(v).navigate(R.id.action_myJobDetails_to_inspectionOtp, args2);
            }
        });

        binding.btnCompleteJob.setOnClickListener(v -> {
            String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
            String phone = getArguments() != null ? getArguments().getString("phone", "") : "";
            String name = binding.tvDetailCustomerName.getText().toString();
            
            if (!enquiryId.isEmpty()) {
                Bundle args2 = new Bundle();
                args2.putString("enquiryId", enquiryId.replaceAll("[^0-9]", ""));
                args2.putString("phoneNumber", phone);
                args2.putString("customerName", name);
                
                String combinedPrefs = binding.tvDetailService.getText().toString() + " | " + 
                                      binding.tvDetailInterested.getText().toString();
                args2.putString("preferences", combinedPrefs);
                args2.putBoolean("isCompletion", true);
                Navigation.findNavController(v).navigate(R.id.action_myJobDetails_to_inspectionOtp, args2);
            }
        });

        binding.btnShowFullWork.setOnClickListener(v -> {
            String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
            if (!enquiryId.isEmpty()) {
                navigateToFullQuotation(v);
            }
        });

        binding.btnMiniMap.setOnClickListener(v -> {
            String address = binding.tvDetailAddress.getText().toString();
            String lat = getArguments() != null ? getArguments().getString("latitude") : null;
            String lng = getArguments() != null ? getArguments().getString("longitude") : null;
            
            try {
                String mapUri;
                if (lat != null && !lat.isEmpty() && lng != null && !lng.isEmpty()) {
                    // Geo URI with labeled pin at exact coordinates
                    String label = android.net.Uri.encode(binding.tvDetailCustomerName.getText().toString() + " (" + lat + ", " + lng + ")");
                    mapUri = "geo:" + lat + "," + lng + "?q=" + lat + "," + lng + "(" + label + ")";
                } else {
                    mapUri = "geo:0,0?q=" + android.net.Uri.encode(address);
                }
                android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(mapUri));
                intent.setPackage("com.google.android.apps.maps");
                startActivity(intent);
            } catch (Exception e) {
                try {
                    String mapUri;
                    if (lat != null && !lat.isEmpty() && lng != null && !lng.isEmpty()) {
                        mapUri = "https://www.google.com/maps/search/?api=1&query=" + lat + "," + lng;
                    } else {
                        mapUri = "https://www.google.com/maps/search/?api=1&query=" + android.net.Uri.encode(address);
                    }
                    startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(mapUri)));
                } catch (Exception e2) {
                    ToastUtils.show(getContext(), "Google Maps not installed");
                }
            }
        });
    }

    private void fetchJobDetails(String enquiryId) {
        com.paintplanner.app.data.remote.ApiClient.getApiService()
            .getJobFullDetails(enquiryId)
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.JobDetailsResponse>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.JobDetailsResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.JobDetailsResponse> response) {
                    if (isAdded() && binding != null && response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                        populateFullDetails(response.body().getData());
                    }
                }

                @Override
                public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.JobDetailsResponse> call, @NonNull Throwable t) {
                }
            });
    }

    private void populateFullDetails(com.paintplanner.app.data.model.JobDetailsResponse.JobData data) {
        if (data == null) return;
        
        this.currentBhkType = data.bhkType;
        this.currentPreferences = data.preferences != null ? data.preferences : "";
        this.hasRooms = data.rooms != null && !data.rooms.isEmpty();
        
        // Detect if form has been filled (usually formatted with timeline/paint info)
        String prefs = data.preferences != null ? data.preferences : "";
        this.hasForm = prefs.toLowerCase().contains("timeline:") || 
                       prefs.toLowerCase().contains("paint:") || 
                       (prefs.length() > 50 && !prefs.equals("Painting & Renovation"));

        if (data.customerName != null && !data.customerName.isEmpty() && 
            !data.customerName.equalsIgnoreCase("Unknown") && 
            !data.customerName.equalsIgnoreCase("Unknown Customer")) {
            binding.tvDetailCustomerName.setText(data.customerName);
        }

        binding.tvDetailPhone.setText(data.customerPhone);
        binding.tvDetailAddress.setText(data.address);
        binding.tvDetailDatetime.setText(data.date);
        
        if (data.status != null) {
            String displayStatus = data.status;
            if ("Accepted".equalsIgnoreCase(data.status) || "Inspected".equalsIgnoreCase(data.status) || "Inspection Completed".equalsIgnoreCase(data.status)) {
                displayStatus = "Pending";
            }
            binding.tvDetailStatus.setText(displayStatus);
            updateStatusBadge(displayStatus);
        }
        
        // Ensure service display is updated from server data
        String serviceStr = data.services != null ? data.services : "";
        if (!serviceStr.isEmpty()) {
            binding.tvDetailService.setText(serviceStr);
        }

        // Logic to differentiate "Interested In" display
        String preferencesStr = data.preferences != null ? data.preferences : "";
        String classified = classifyService(serviceStr);
        if (classified.equals("Painting") && !preferencesStr.isEmpty()) {
            classified = classifyService(preferencesStr);
        }
        binding.tvDetailInterested.setText(classified);
        
        String area = data.carpetArea;
        if (area != null && !area.isEmpty() && !area.toLowerCase().contains("sqft")) {
            area = area + " sqft";
        }
        binding.tvDetailArea.setText(area != null ? area : "Not set");
        
        if (getArguments() != null) {
            getArguments().putString("latitude", data.latitude);
            getArguments().putString("longitude", data.longitude);
            if (data.customerEmail != null) {
                getArguments().putString("customerEmail", data.customerEmail);
            }
        }

        if (data.latitude != null && !data.latitude.isEmpty() && data.longitude != null && !data.longitude.isEmpty()) {
            binding.layoutCoordinates.setVisibility(View.VISIBLE);
            binding.dividerLatLng.setVisibility(View.VISIBLE);
            binding.tvDetailLatitude.setText(data.latitude);
            binding.tvDetailLongitude.setText(data.longitude);
        }
        
        boolean isCompleted = "Completed".equalsIgnoreCase(data.status) || "Complete".equalsIgnoreCase(data.status) || 
                              "Finished".equalsIgnoreCase(data.status) || "Done".equalsIgnoreCase(data.status) ||
                              "Finish".equalsIgnoreCase(data.status) || "Success".equalsIgnoreCase(data.status) ||
                              "Work Completed".equalsIgnoreCase(data.status) || "Work Finished".equalsIgnoreCase(data.status) ||
                              "Closed".equalsIgnoreCase(data.status) || "Job Done".equalsIgnoreCase(data.status);

        if (isCompleted) {
            binding.btnUpdateQuotation.setVisibility(View.GONE);
            binding.btnShowFullWork.setVisibility(View.GONE);
            binding.btnStartWork.setVisibility(View.GONE);
            binding.btnContinueInspection.setVisibility(View.GONE);
            binding.btnCompleteJob.setVisibility(View.GONE);
            binding.btnCancelJob.setVisibility(View.GONE);
            binding.tvDetailRoomsList.setText(hasRooms ? getRoomsString(data.rooms) : "None configured");
        } else {
            binding.btnShowFullWork.setVisibility(View.VISIBLE);
            if (hasRooms) {
                binding.tvDetailRoomsList.setText(getRoomsString(data.rooms));

                // If we have rooms, always allow updating the quotation
                binding.btnUpdateQuotation.setVisibility(View.VISIBLE);

                // If we have rooms, update Start Work button to View Quotation (green)
                binding.btnStartWork.setText("View Quotation");
                binding.btnStartWork.setVisibility(View.VISIBLE);
                binding.btnStartWork.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                        android.graphics.Color.parseColor("#10B981"))); // Green color
                
                binding.btnContinueInspection.setVisibility(View.GONE);
            } else {
                binding.tvDetailRoomsList.setText("None configured");
                
                // If no rooms, check for images to see if we should show Continue
                if ("Ongoing".equalsIgnoreCase(data.status) || "Accepted".equalsIgnoreCase(data.status) || "Pending".equalsIgnoreCase(data.status) || "New".equalsIgnoreCase(data.status)) {
                    checkImagesAndSetVisibility(data.id.replaceAll("[^0-9]", ""), data.status);
                }
            }
        }
    }

    private String getRoomsString(List<String> roomsList) {
        if (roomsList == null || roomsList.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < roomsList.size(); i++) {
            sb.append(roomsList.get(i));
            if (i < roomsList.size() - 1) sb.append(", ");
        }
        return sb.toString();
    }

    private void checkImagesAndSetVisibility(String cleanId, String status) {
        ApiClient.getApiService().getInspectionImages(cleanId)
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.InspectionImagesResponse>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.InspectionImagesResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.InspectionImagesResponse> response) {
                    if (isAdded() && response.isSuccessful() && response.body() != null) {
                        List<?> images = response.body().getImages();
                        hasImages = images != null && !images.isEmpty();
                        
                        // If we have images or form progress, and status is NOT Ongoing/In Progress, show Continue Inspection
                        if ((hasImages || hasForm) && !"Ongoing".equalsIgnoreCase(status) && !"In Progress".equalsIgnoreCase(status)) {
                            binding.btnStartWork.setVisibility(View.GONE);
                            binding.btnContinueInspection.setVisibility(View.VISIBLE);
                            updateInspectionButtonState(status);
                        } else {
                            binding.btnContinueInspection.setVisibility(View.GONE);
                        }
                    }
                }
                @Override public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.InspectionImagesResponse> call, @NonNull Throwable t) {}
            });
    }

    private void updateEnquiryStatus(String enquiryId, String status) {
        com.paintplanner.app.data.remote.ApiClient.getApiService()
            .updateEnquiryStatus(enquiryId, status)
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.AuthResponse>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.AuthResponse> response) {
                    if (isAdded() && binding != null && response.isSuccessful()) {
                        ToastUtils.show(getContext(), "Job marked as " + status);
                        binding.tvDetailStatus.setText(status);
                        updateStatusBadge(status);
                        
                        if ("Ongoing".equalsIgnoreCase(status)) {
                            binding.btnStartWork.setVisibility(View.GONE);
                            binding.btnCompleteJob.setVisibility(View.VISIBLE);
                            updateInspectionButtonState(status);
                        } else if ("Completed".equalsIgnoreCase(status)) {
                            binding.btnCompleteJob.setVisibility(View.GONE);
                            binding.btnStartWork.setVisibility(View.GONE);
                            // Navigate back to jobs list so they see it in "Done" tab
                            new android.os.Handler().postDelayed(() -> {
                                if (isAdded()) Navigation.findNavController(binding.getRoot()).navigateUp();
                            }, 1000);
                        }
                    }
                }

                @Override
                public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Throwable t) {
                    if (isAdded()) {
                        ToastUtils.show(getContext(), "Update failed");
                    }
                }
            });
    }

    private void updateInspectionButtonState(String status) {
        if (binding == null || binding.btnContinueInspection == null) return;
        binding.btnContinueInspection.setText("Continue Inspection");
    }

    public static String classifyService(String services) {
        if (services == null || services.isEmpty()) {
            return "Painting";
        }
        String lower = services.toLowerCase();
        if (lower.contains("renovation") || 
            lower.contains("pop work") || 
            lower.contains("modular") || 
            lower.contains("civil") || 
            lower.contains("tiles") || 
            lower.contains("carpentry") ||
            lower.contains("decoration") ||
            lower.contains("plumbing") ||
            lower.contains("electrical") ||
            lower.contains("kitchen") ||
            lower.contains("fabrication") ||
            lower.contains("pigeon net")) {
            return "Home Renovation";
        }
        return "Painting";
    }

    private void fetchAndOpenQuotationPdf(String enquiryId, View view) {
        if (!isAdded() || binding == null) return;

        final com.google.android.material.button.MaterialButton clickedBtn = 
            (view instanceof com.google.android.material.button.MaterialButton) ? 
            (com.google.android.material.button.MaterialButton) view : null;

        if (clickedBtn != null) {
            clickedBtn.setEnabled(false);
            clickedBtn.setTag(clickedBtn.getText().toString());
            clickedBtn.setText("Checking PDF...");
        }

        String numericId = enquiryId.replaceAll("[^0-9]", "");

        ApiClient.getApiService()
            .getQuotationPdfStatus(numericId)
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.QuotationPdfResponse>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.QuotationPdfResponse> call,
                                       @NonNull retrofit2.Response<com.paintplanner.app.data.model.QuotationPdfResponse> response) {
                    if (!isAdded() || binding == null) return;

                    if (clickedBtn != null) {
                        clickedBtn.setEnabled(true);
                        String originalText = (clickedBtn.getTag() != null) ? clickedBtn.getTag().toString() : "View Quotation";
                        clickedBtn.setText(originalText);
                    }

                    if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                        com.paintplanner.app.data.model.QuotationPdfResponse pdfResponse = response.body();

                        if (pdfResponse.isFound() && pdfResponse.getData() != null
                                && pdfResponse.getData().pdfUrl != null
                                && !pdfResponse.getData().pdfUrl.isEmpty()) {
                            String pdfUrl = pdfResponse.getData().pdfUrl;
                            downloadAndOpenPdf(pdfUrl, numericId, view);
                            return;
                        }
                    }
                    navigateToFullQuotation(view);
                }

                @Override
                public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.QuotationPdfResponse> call, @NonNull Throwable t) {
                    if (!isAdded() || binding == null) return;
                    if (clickedBtn != null) {
                        clickedBtn.setEnabled(true);
                        String originalText = (clickedBtn.getTag() != null) ? clickedBtn.getTag().toString() : "View Quotation";
                        clickedBtn.setText(originalText);
                    }
                    navigateToFullQuotation(view);
                }
            });
    }

    private void navigateToFullQuotation(View view) {
        String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
        if (enquiryId.isEmpty()) return;
        String cleanId = enquiryId.replaceAll("[^0-9]", "");
        Bundle nextArgs = new Bundle();
        nextArgs.putString("enquiryId", cleanId);
        nextArgs.putBoolean("isFromJobDetails", true);
        nextArgs.putBoolean("autoGeneratePdf", false);
        if (getArguments() != null) {
            nextArgs.putString("customerName", binding.tvDetailCustomerName.getText().toString());
            nextArgs.putString("customerPhone", getArguments().getString("phone", "Not provided"));
            nextArgs.putString("customerEmail", getArguments().getString("customerEmail", ""));
            nextArgs.putString("address", binding.tvDetailAddress.getText().toString());
            nextArgs.putString("dateTime", binding.tvDetailDatetime.getText().toString());
            nextArgs.putString("service", binding.tvDetailService.getText().toString());
            nextArgs.putString("area", binding.tvDetailArea.getText().toString());
            nextArgs.putString("workType", binding.tvDetailWorkType.getText().toString());
            nextArgs.putString("rooms", binding.tvDetailRoomsList.getText().toString());
            nextArgs.putString("preferences", binding.tvDetailInterested.getText().toString());
        }
        Navigation.findNavController(view).navigate(R.id.fullQuotationFragment, nextArgs);
    }

    private void downloadAndOpenPdf(String pdfUrl, String enquiryId, View view) {
        if (!isAdded() || binding == null) return;

        final com.google.android.material.button.MaterialButton clickedBtn = 
            (view instanceof com.google.android.material.button.MaterialButton) ? 
            (com.google.android.material.button.MaterialButton) view : null;

        if (clickedBtn != null) {
            clickedBtn.setEnabled(false);
            clickedBtn.setText("Downloading...");
        }

        new Thread(() -> {
            try {
                java.io.File cacheDir = requireContext().getCacheDir();
                java.io.File pdfFile = new java.io.File(cacheDir, "quotation_" + enquiryId + ".pdf");

                java.net.URL url = new java.net.URL(pdfUrl);
                java.net.HttpURLConnection connection = (java.net.HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(30000);
                connection.connect();

                if (connection.getResponseCode() == java.net.HttpURLConnection.HTTP_OK) {
                    java.io.InputStream inputStream = connection.getInputStream();
                    java.io.FileOutputStream outputStream = new java.io.FileOutputStream(pdfFile);
                    byte[] buffer = new byte[4096];
                    int bytesRead;
                    while ((bytesRead = inputStream.read(buffer)) != -1) {
                        outputStream.write(buffer, 0, bytesRead);
                    }
                    outputStream.close();
                    inputStream.close();
                    connection.disconnect();

                    requireActivity().runOnUiThread(() -> {
                        if (!isAdded() || binding == null) return;
                        if (clickedBtn != null) {
                            clickedBtn.setEnabled(true);
                            String originalText = (clickedBtn.getTag() != null) ? clickedBtn.getTag().toString() : "View Quotation";
                            clickedBtn.setText(originalText);
                        }

                        Bundle args = new Bundle();
                        args.putString("pdfPath", pdfFile.getAbsolutePath());
                        args.putString("enquiryId", enquiryId);
                        args.putBoolean("isFromJobDetails", true);
                        args.putString("customerPhone", getArguments() != null ? getArguments().getString("phone", "Not provided") : "Not provided");
                        Navigation.findNavController(view).navigate(R.id.action_myJobDetails_to_pdfViewer, args);
                    });
                } else {
                    connection.disconnect();
                    requireActivity().runOnUiThread(() -> {
                        if (!isAdded() || binding == null) return;
                        if (clickedBtn != null) {
                            clickedBtn.setEnabled(true);
                            String originalText = (clickedBtn.getTag() != null) ? clickedBtn.getTag().toString() : "View Quotation";
                            clickedBtn.setText(originalText);
                        }
                        navigateToFullQuotation(view);
                    });
                }
            } catch (Exception e) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        if (!isAdded() || binding == null) return;
                        if (clickedBtn != null) {
                            clickedBtn.setEnabled(true);
                            String originalText = (clickedBtn.getTag() != null) ? clickedBtn.getTag().toString() : "View Quotation";
                            clickedBtn.setText(originalText);
                        }
                        navigateToFullQuotation(view);
                    });
                }
            }
        }).start();
    }

    private void updateStatusBadge(String status) {
        if (getContext() == null) return;
        int badgeColor = android.graphics.Color.parseColor("#15A6DF"); // Default brand blue
        if (status != null) {
            String s = status.toLowerCase().trim();
            if (s.equals("completed") || s.equals("complete") || s.equals("finished") || s.equals("done") || s.equals("success") || s.equals("closed") || s.equals("job done")) {
                badgeColor = android.graphics.Color.parseColor("#10B981"); // Green
            } else if (s.equals("ongoing") || s.equals("in progress") || s.equals("working")) {
                badgeColor = android.graphics.Color.parseColor("#F59E0B"); // Orange
            } else if (s.equals("cancelled") || s.equals("rejected")) {
                badgeColor = android.graphics.Color.parseColor("#EF4444"); // Red
            }
        }
        binding.tvDetailStatus.setTextColor(badgeColor);
        binding.tvDetailStatus.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.WHITE));
    }
}
