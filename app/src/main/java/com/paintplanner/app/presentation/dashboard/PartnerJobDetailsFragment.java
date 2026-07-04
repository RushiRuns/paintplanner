package com.paintplanner.app.presentation.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import static com.paintplanner.app.utils.ToastUtils.show;

import androidx.annotation.NonNull;
import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentPartnerJobDetailsBinding;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.paintplanner.app.data.remote.ApiClient;
import com.paintplanner.app.utils.BaseFragment;

public class PartnerJobDetailsFragment extends BaseFragment<FragmentPartnerJobDetailsBinding> {

    @Override
    protected FragmentPartnerJobDetailsBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        return FragmentPartnerJobDetailsBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        Bundle args = getArguments();
        if (args != null) {
            String status = args.getString("status", "Pending");
            String sourceTable = args.getString("sourceTable", "enquiry");
            String name = args.getString("name", "Nandkumar Waidande");
            if (name == null || name.isEmpty() || name.equalsIgnoreCase("Unknown") || name.equalsIgnoreCase("Unknown Customer")) {
                name = args.getString("workType", "New Job");
            }
            binding.tvDetailCustomerName.setText(name);
            
            String displayStatus = status;
            int badgeColor = android.graphics.Color.parseColor("#6366F1"); // Indigo (Queue) default
            
            if (("ongoing".equalsIgnoreCase(sourceTable) && "Pending".equalsIgnoreCase(status)) || "Inspected".equalsIgnoreCase(status) || "Inspection Completed".equalsIgnoreCase(status)) {
                displayStatus = "Done";
                badgeColor = android.graphics.Color.parseColor("#10B981"); // Green
            } else if ("Accepted".equalsIgnoreCase(status)) {
                displayStatus = "Process";
                badgeColor = android.graphics.Color.parseColor("#F59E0B"); // Orange
            } else if ("Pending".equalsIgnoreCase(status) || "New".equalsIgnoreCase(status) || "Enquiry".equalsIgnoreCase(status)) {
                displayStatus = "Queue";
                badgeColor = android.graphics.Color.parseColor("#6366F1"); // Indigo
            } else if ("Completed".equalsIgnoreCase(status)) {
                displayStatus = "Done";
                badgeColor = android.graphics.Color.parseColor("#10B981"); // Green
            } else if ("Cancelled".equalsIgnoreCase(status)) {
                displayStatus = "Cancelled";
                badgeColor = android.graphics.Color.parseColor("#EF4444"); // Red
            }
            
            binding.tvDetailStatus.setText(displayStatus);
            binding.tvDetailStatus.setBackgroundTintList(android.content.res.ColorStateList.valueOf(badgeColor));
            binding.tvDetailStatus.setTextColor(android.graphics.Color.WHITE);

            binding.tvDetailWorkType.setText(args.getString("workType", "Inspection"));
            binding.tvDetailAddress.setText(args.getString("address", "Address detail"));
            String service = args.getString("service", "Painting");
            binding.tvDetailService.setText(service);
            binding.tvDetailServiceChecklist.setText(service);
            binding.tvDetailInterested.setText(classifyService(service));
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
                String cleanId = enquiryId.replaceAll("[^0-9]", "");
                fetchJobDetails(cleanId);
                
                // Check for local data to show "Continue Inspection"
                if (SharedInspectionViewModel.hasLocalData(requireContext(), cleanId)) {
                    binding.btnStartInspection.setText("Continue Inspection");
                    binding.btnStartInspection.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                            android.graphics.Color.parseColor("#8B5CF6"))); // Purple color for Continue
                }
            } else {
                binding.tvDetailId.setVisibility(android.view.View.GONE);
            }

            // Button visibility logic
            if ("ongoing".equalsIgnoreCase(sourceTable)) {
                // Already inspected and moved to Jobs
                binding.btnStartInspection.setVisibility(android.view.View.GONE);
                binding.btnCompleteJob.setVisibility(android.view.View.GONE); 
                binding.btnCancelJob.setVisibility(android.view.View.GONE);
                binding.btnUpdateStatus.setVisibility(android.view.View.GONE);
            } else if ("New".equalsIgnoreCase(status) || "Enquiry".equalsIgnoreCase(status) || "Pending".equalsIgnoreCase(status) || "Accepted".equalsIgnoreCase(status)) {
                binding.btnStartInspection.setVisibility(android.view.View.VISIBLE);
                binding.btnCompleteJob.setVisibility(android.view.View.GONE);
                binding.btnCancelJob.setVisibility(android.view.View.VISIBLE);
                binding.btnUpdateStatus.setVisibility(android.view.View.VISIBLE);
                
                // Hide Update Quotation on Leads page as requested
                binding.btnUpdateQuotation.setVisibility(android.view.View.GONE);
            } else if ("Completed".equalsIgnoreCase(status)) {
                binding.btnStartInspection.setVisibility(android.view.View.GONE);
                binding.btnCompleteJob.setVisibility(android.view.View.GONE);
                binding.btnCancelJob.setVisibility(android.view.View.GONE);
                binding.btnUpdateStatus.setVisibility(android.view.View.GONE);
            } else {
                // Ongoing jobs
                binding.btnStartInspection.setVisibility(android.view.View.GONE);
                binding.btnCompleteJob.setVisibility(android.view.View.VISIBLE);
                binding.btnCancelJob.setVisibility(android.view.View.GONE);
                binding.btnUpdateStatus.setVisibility(android.view.View.GONE);
            }
        }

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

        binding.btnCompleteJob.setOnClickListener(v -> {
            String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
            String phone = getArguments() != null ? getArguments().getString("phone", "") : "";
            String name = binding.tvDetailCustomerName.getText().toString();

            if (!enquiryId.isEmpty()) {
                Bundle args2 = new Bundle();
                args2.putString("enquiryId", enquiryId.replaceAll("[^0-9]", ""));
                args2.putString("phoneNumber", phone);
                args2.putString("customerName", name);
                args2.putBoolean("isCompletion", true);
                Navigation.findNavController(v).navigate(R.id.action_jobDetails_to_inspectionOtp, args2);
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
                    show(getContext(), "Google Maps not installed");
                }
            }
        });

        binding.btnUpdateStatus.setOnClickListener(v -> {
            String[] options = {"Customer Reschedule", "Customer Cancelled", "Customer Unreachable"};
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Update Status")
                    .setItems(options, (dialog, which) -> {
                        if (which == 0) {
                            showReschedulePicker();
                        } else if (which == 1) {
                            String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
                            if (!enquiryId.isEmpty()) {
                                updateEnquiryStatus(enquiryId, "Cancelled");
                            }
                        } else if (which == 2) {
                            show(getContext(), "Customer unreachable logged");
                        }
                    })
                    .show();
        });

        binding.btnUpdateQuotation.setOnClickListener(v -> {
            String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
            String phone = getArguments() != null ? getArguments().getString("phone", "") : "";
            String name = binding.tvDetailCustomerName.getText().toString();
            String serviceText = binding.tvDetailService.getText().toString().toLowerCase();
            String interestedText = binding.tvDetailInterested.getText().toString().toLowerCase();

            if (!enquiryId.isEmpty()) {
                Bundle args2 = new Bundle();
                args2.putString("enquiryId", enquiryId.replaceAll("[^0-9]", ""));
                args2.putString("phoneNumber", phone);
                args2.putString("customerName", name);
                args2.putBoolean("isUpdate", true);

                // Clear old inspection data for a clean update session
                new androidx.lifecycle.ViewModelProvider(requireActivity())
                        .get(SharedInspectionViewModel.class).clearData();

                boolean isRenovation = serviceText.contains("renovation") || interestedText.contains("renovation") || 
                                     serviceText.contains("pop work") || interestedText.contains("pop work") ||
                                     serviceText.contains("modular") || interestedText.contains("modular");

                if (isRenovation) {
                    args2.putBoolean("isRenovation", true);
                    Navigation.findNavController(v).navigate(R.id.paintingAddonsFragment, args2);
                } else {
                    // For standard painting, go to room-by-room measurements page
                    Navigation.findNavController(v).navigate(R.id.action_jobDetails_to_inspectionMeasurement, args2);
                }
            }
        });

        binding.btnStartInspection.setOnClickListener(v -> {
            if ("View Quotation".equalsIgnoreCase(binding.btnStartInspection.getText().toString())) {
                String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
                if (!enquiryId.isEmpty()) {
                    fetchAndOpenQuotationPdf(enquiryId, v);
                }
                return;
            }

            String phone = "";
            if (getArguments() != null) {
                phone = getArguments().getString("phone", "");
            }
            
            // If phone is empty or not provided, fallback to a dummy for testing or show error
            if (phone == null || phone.trim().isEmpty()) {
                phone = "+919876543210"; // Default for testing if server doesn't return one
            }

            String name = binding.tvDetailCustomerName.getText().toString();
            String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "1") : "1";
            String cleanId = enquiryId.replaceAll("[^0-9]", "");
            
            SharedInspectionViewModel viewModel = new androidx.lifecycle.ViewModelProvider(requireActivity()).get(SharedInspectionViewModel.class);
            
            // Check if we are continuing from local data
            boolean isContinuing = SharedInspectionViewModel.hasLocalData(requireContext(), cleanId);
            if (isContinuing) {
                viewModel.loadFromLocal(requireContext(), cleanId);
            } else {
                // Update status to Accepted so it moves to My Jobs (Pending tab)
                updateEnquiryStatus(cleanId, "Accepted");
                // Clear any stale inspection data before starting a new one
                viewModel.clearData();
            }

            Bundle nextArgs = new Bundle();
            nextArgs.putString("phoneNumber", phone);
            nextArgs.putString("customerName", name);
            nextArgs.putString("enquiryId", cleanId);
            
            // Combine Service Type and Interested In for better keyword detection in next steps
            String combinedPrefs = binding.tvDetailService.getText().toString() + " | " + 
                                  binding.tvDetailInterested.getText().toString();
            nextArgs.putString("preferences", combinedPrefs);
            
            if (isContinuing) {
                nextArgs.putBoolean("isContinue", true);
                String lastStep = viewModel.getLastStep();
                if ("renovation_addons".equals(lastStep)) {
                    nextArgs.putBoolean("isRenovation", true);
                    Navigation.findNavController(v).navigate(R.id.paintingAddonsFragment, nextArgs);
                } else if ("measurement".equals(lastStep)) {
                    Navigation.findNavController(v).navigate(R.id.action_jobDetails_to_inspectionMeasurement, nextArgs);
                } else if ("bhk".equals(lastStep)) {
                    Navigation.findNavController(v).navigate(R.id.action_jobDetails_to_inspectionBhk, nextArgs);
                } else if ("questionnaire".equals(lastStep)) {
                    Navigation.findNavController(v).navigate(R.id.action_jobDetails_to_inspectionForm, nextArgs);
                } else if ("photos".equals(lastStep)) {
                    Navigation.findNavController(v).navigate(R.id.action_jobDetails_to_uploadImages, nextArgs);
                } else {
                    // Default to upload images (first step) if continuing
                    Navigation.findNavController(v).navigate(R.id.action_jobDetails_to_uploadImages, nextArgs);
                }
            } else {
                Navigation.findNavController(v).navigate(R.id.action_jobDetails_to_inspectionOtp, nextArgs);
            }
        });
    }

    private void fetchJobDetails(String enquiryId) {
        com.paintplanner.app.data.remote.ApiClient.getApiService()
            .getJobFullDetails(enquiryId)
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.JobDetailsResponse>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.JobDetailsResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.JobDetailsResponse> response) {
                    if (isAdded() && response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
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
        
        if (data.customerName != null && !data.customerName.isEmpty() && 
            !data.customerName.equalsIgnoreCase("Unknown") && 
            !data.customerName.equalsIgnoreCase("Unknown Customer")) {
            binding.tvDetailCustomerName.setText(data.customerName);
        }

        binding.tvDetailPhone.setText(data.customerPhone);
        binding.tvDetailAddress.setText(data.address);
        binding.tvDetailDatetime.setText(data.date);
        
        // Ensure service display is updated from server data
        String serviceStr = data.services != null ? data.services : "";
        if (!serviceStr.isEmpty()) {
            binding.tvDetailService.setText(serviceStr);
            binding.tvDetailServiceChecklist.setText(serviceStr);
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
        }

        if (data.latitude != null && !data.latitude.isEmpty() && data.longitude != null && !data.longitude.isEmpty()) {
            binding.layoutCoordinates.setVisibility(View.VISIBLE);
            binding.dividerLatLng.setVisibility(View.VISIBLE);
            binding.tvDetailLatitude.setText(data.latitude);
            binding.tvDetailLongitude.setText(data.longitude);
        }
        
        if (data.rooms != null && !data.rooms.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < data.rooms.size(); i++) {
                sb.append(data.rooms.get(i));
                if (i < data.rooms.size() - 1) sb.append(", ");
            }
            binding.tvDetailRoomsList.setText(sb.toString());
            
            // If rooms exist, show the "Full Work" button (it takes to quotation summary)
            binding.btnShowFullWork.setVisibility(View.VISIBLE);
            
            // Also show Update Quotation if it's already an inspected job (ongoing/accepted with rooms)
            binding.btnUpdateQuotation.setVisibility(View.VISIBLE);

            // If rooms exist, update Start Inspection button to View Quotation
            binding.btnStartInspection.setText("View Quotation");
            binding.btnStartInspection.setVisibility(View.VISIBLE);
            binding.btnStartInspection.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.parseColor("#10B981"))); // Green color for View Quotation
        } else {
            binding.tvDetailRoomsList.setText("None configured");
            binding.btnShowFullWork.setVisibility(View.GONE);
        }
    }

    private void updateEnquiryStatus(String enquiryId, String status) {
        com.paintplanner.app.data.remote.ApiClient.getApiService()
            .updateEnquiryStatus(enquiryId, status)
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.AuthResponse>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.AuthResponse> response) {
                    if (isAdded() && binding != null && response.isSuccessful()) {
                        show(getContext(), "Job marked as " + status);
                        binding.tvDetailStatus.setText(status);
                        binding.btnCompleteJob.setVisibility(android.view.View.GONE);
                        
                        if ("Completed".equalsIgnoreCase(status) || "Cancelled".equalsIgnoreCase(status)) {
                            // Navigate back to jobs list so they see it in proper tab
                            new android.os.Handler().postDelayed(() -> {
                                if (isAdded()) {
                                    Navigation.findNavController(binding.getRoot()).navigateUp();
                                }
                            }, 1200);
                        }
                    }
                }

                @Override
                public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Throwable t) {
                    if (isAdded()) {
                        show(getContext(), "Update failed");
                    }
                }
            });
    }

    private void showReschedulePicker() {
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        new android.app.DatePickerDialog(requireContext(), (view, year, month, dayOfMonth) -> {
            MaterialTimePicker picker = new MaterialTimePicker.Builder()
                    .setTimeFormat(TimeFormat.CLOCK_12H)
                    .setHour(calendar.get(java.util.Calendar.HOUR_OF_DAY))
                    .setMinute(calendar.get(java.util.Calendar.MINUTE))
                    .setTitleText("Select New Time")
                    .setInputMode(MaterialTimePicker.INPUT_MODE_KEYBOARD)
                    .build();

            picker.addOnPositiveButtonClickListener(v -> {
                int hourOfDay = picker.getHour();
                int minute = picker.getMinute();
                String newDateTime = dayOfMonth + "/" + (month + 1) + "/" + year + " " + String.format(java.util.Locale.US, "%02d:%02d", hourOfDay, minute);
                show(getContext(), "Rescheduled to: " + newDateTime);
                binding.tvDetailDatetime.setText(newDateTime);
            });

            picker.show(getParentFragmentManager(), "MATERIAL_TIME_PICKER");
        }, calendar.get(java.util.Calendar.YEAR), calendar.get(java.util.Calendar.MONTH), calendar.get(java.util.Calendar.DAY_OF_MONTH)).show();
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
        if (getArguments() != null) {
            nextArgs.putString("customerName", binding.tvDetailCustomerName.getText().toString());
            nextArgs.putString("customerPhone", getArguments().getString("phone"));
        }
        Navigation.findNavController(view).navigate(R.id.action_jobDetails_to_fullQuotation, nextArgs);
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
                        args.putString("customerPhone", getArguments() != null ? getArguments().getString("phone") : "Not provided");
                        Navigation.findNavController(view).navigate(R.id.action_jobDetails_to_pdfViewer, args);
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
}
