package com.paintplanner.app.presentation.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.RecyclerView;

import com.paintplanner.app.R;
import com.paintplanner.app.data.model.RoomConfigResponse;
import com.paintplanner.app.data.remote.ApiService;
import com.paintplanner.app.data.remote.RetrofitBuilder;
import com.paintplanner.app.databinding.FragmentInspectionMeasurementBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class InspectionMeasurementFragment extends BaseFragment<FragmentInspectionMeasurementBinding> {

    private RoomAdapter adapter;
    private final List<String> roomList = new ArrayList<>();
    private final java.util.Set<String> completedRooms = new java.util.HashSet<>();
    private SharedInspectionViewModel viewModel;

    @Override
    protected FragmentInspectionMeasurementBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        return FragmentInspectionMeasurementBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        viewModel = new androidx.lifecycle.ViewModelProvider(requireActivity()).get(SharedInspectionViewModel.class);
        viewModel.setLastStep("measurement");
        
        Bundle args = getArguments();
        String enquiryId = "1";
        if (args != null) {
            enquiryId = args.getString("enquiryId");
            if (enquiryId == null || enquiryId.isEmpty()) {
                enquiryId = args.getString("enquiry_id", "1");
            }
        }
        
        final String finalEnquiryId = enquiryId;
        final boolean isUpdate = getArguments() != null && getArguments().getBoolean("isUpdate", false);
        final boolean isContinue = getArguments() != null && getArguments().getBoolean("isContinue", false);
        
        // Handle back navigation for the entire header (Arrow + Title)
        binding.header.setOnClickListener(v -> {
            if (isContinue) {
                // In Continue flow, "Back" should go to the previous step (BHK Selection)
                Bundle b = new Bundle();
                if (getArguments() != null) b.putAll(getArguments());
                b.putBoolean("isContinue", true);
                Navigation.findNavController(v).navigate(R.id.inspectionBhkFragment, b);
            } else {
                // Default back behavior
                Navigation.findNavController(v).navigateUp();
            }
        });
        
        // Ensure arrow also triggers the same logic
        binding.btnBack.setOnClickListener(v -> binding.header.performClick());

        String bhkTypeArg = getArguments() != null ? getArguments().getString("bhkType", "") : "";
        binding.tvCurrentBhk.setText("Configuration: " + (bhkTypeArg.isEmpty() ? "Standard" : bhkTypeArg));
        
        binding.btnChangeBhk.setOnClickListener(v -> {
            // Show BHK Selection Dialog
            String[] options = {"1 RK", "1 BHK", "2 BHK", "3 BHK", "4 BHK"};
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("Select New Configuration")
                .setItems(options, (dialog, which) -> {
                    String newBhk = options[which];
                    getArguments().putString("bhkType", newBhk);
                    binding.tvCurrentBhk.setText("Configuration: " + newBhk);
                    fetchRoomsFromServer(newBhk);
                })
                .show();
        });

        // Show BHK configuration card ONLY in Update Quotation mode as requested
        binding.cardBhkSelection.setVisibility(isUpdate ? View.VISIBLE : View.GONE);
        
        if (isUpdate) {
            binding.btnContinueMeasurement.setText("Update");
        } else if (isContinue) {
            binding.btnContinueMeasurement.setText("Proceed to Quotation");
        }

        binding.btnContinueMeasurement.setOnClickListener(v -> {
            // Check if we have any data to move forward
            if (completedRooms.isEmpty() && viewModel.getAllRoomData().isEmpty() && viewModel.getAddonData() == null) {
                ToastUtils.show(getContext(), "Please complete at least one room");
                return;
            }
            
            if (!finalEnquiryId.equals("0") && !finalEnquiryId.equals("1")) {
                // Real enquiry: Sync the Configuration and Save to DB before moving to quotation
                syncAndSaveAll(finalEnquiryId);
            } else {
                // Unsaved/New flow: Just navigate, using ViewModel data
                navigateToQuotation(finalEnquiryId);
            }
        });

        adapter = new RoomAdapter(roomList, completedRooms, new RoomAdapter.OnRoomActionListener() {
            @Override
            public void onRoomClick(String room) {
                if ("Add Extra Room".equalsIgnoreCase(room)) {
                    showAddExtraRoomBottomSheet();
                } else if ("Painting Addon".equalsIgnoreCase(room) || "Addon".equalsIgnoreCase(room)) {
                    android.os.Bundle bundle = new android.os.Bundle();
                    if (getArguments() != null) {
                        bundle.putAll(getArguments());
                    }
                    Navigation.findNavController(binding.rvRooms).navigate(R.id.action_measurement_to_paintingAddons, bundle);
                } else {
                    viewModel.setLastStep("measurement"); // Measurement step
                    android.os.Bundle bundle = new android.os.Bundle();
                    if (getArguments() != null) {
                        bundle.putAll(getArguments());
                    }
                    bundle.putString("roomName", room);
                    Navigation.findNavController(binding.rvRooms).navigate(R.id.action_measurement_to_roomDetails, bundle);
                }
            }

            @Override
            public void onRoomRemove(String room) {
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Remove Room")
                    .setMessage("Are you sure you want to remove " + room + "? All measurements for this room will be cleared from database.")
                    .setPositiveButton("Remove", (dialog, which) -> {
                        // 1. Remove from local UI/ViewModel
                        roomList.remove(room);
                        completedRooms.remove(room);
                        viewModel.getAllRoomData().remove(room);
                        
                        // Update config list in ViewModel immediately
                        viewModel.setRoomConfigList(new ArrayList<>(roomList));

                        adapter.notifyDataSetChanged();
                        
                        // 2. Remove from Database
                        deleteRoomFromDatabase(finalEnquiryId, room);
                        
                        // 3. Update local persistence
                        viewModel.persistToLocal(requireContext(), finalEnquiryId);
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            }
        });
        binding.rvRooms.setAdapter(adapter);

        getParentFragmentManager().setFragmentResultListener("room_completed", this, (requestKey, result) -> {
            String roomName = result.getString("roomName");
            if (roomName != null) {
                completedRooms.add(roomName);
                adapter.notifyDataSetChanged();
            }
        });

        // Sync completed state from ViewModel
        if (viewModel != null) {
            completedRooms.addAll(viewModel.getAllRoomData().keySet());
            if (viewModel.getAddonData() != null) {
                List<?> addonsList = (List<?>) viewModel.getAddonData().get("addons");
                if (addonsList != null && !addonsList.isEmpty()) {
                    completedRooms.add("Painting Addon");
                }
            }

            // Restore room list configuration if available in ViewModel
            if (!viewModel.getRoomConfigList().isEmpty()) {
                roomList.clear();
                roomList.addAll(viewModel.getRoomConfigList());
                adapter.notifyDataSetChanged();
            }
        }

        String bhkType = getArguments() != null ? getArguments().getString("bhkType", "") : "";

        // If we are updating an existing enquiry, fetch the full data to populate ViewModel
        // ONLY if the ViewModel is currently empty
        if (!enquiryId.equals("0") && !enquiryId.equals("1")) {
            // If roomList is empty (could be cleared by InspectionBhkFragment), always fetch standard rooms for the selected BHK
            if (roomList.isEmpty() && !bhkType.isEmpty()) {
                fetchRoomsFromServer(bhkType);
            } else if (viewModel.getAllRoomData().isEmpty() && viewModel.getAddonData() == null && viewModel.getRoomConfigList().isEmpty()) {
                fetchAndPopulateExistingData(enquiryId);
            } else if (roomList.isEmpty() && !viewModel.getRoomConfigList().isEmpty()) {
                // We have data in ViewModel but roomList is empty
                roomList.clear();
                roomList.addAll(viewModel.getRoomConfigList());
                adapter.notifyDataSetChanged();
            }
        } else {
            // New enquiry flow
            if (roomList.isEmpty() && !bhkType.isEmpty()) {
                fetchRoomsFromServer(bhkType);
            }
            fetchCompletedRooms(enquiryId);
        }
    }

    private void fetchAndPopulateExistingData(String enquiryId) {
        binding.progressBar.setVisibility(View.VISIBLE);
        
        // 1. Fetch saved room configuration list
        com.paintplanner.app.data.remote.ApiClient.getApiService().getJobFullDetails(enquiryId)
                .enqueue(new Callback<com.paintplanner.app.data.model.JobDetailsResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<com.paintplanner.app.data.model.JobDetailsResponse> call, @NonNull Response<com.paintplanner.app.data.model.JobDetailsResponse> response) {
                        if (isAdded() && response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            com.paintplanner.app.data.model.JobDetailsResponse.JobData data = response.body().getData();
                            if (data != null && data.rooms != null && !data.rooms.isEmpty()) {
                                roomList.clear();
                                for (String r : data.rooms) {
                                    roomList.add("Addon".equalsIgnoreCase(r) ? "Painting Addon" : r);
                                }
                                if (!roomList.contains("Add Extra Room")) roomList.add("Add Extra Room");
                                if (!roomList.contains("Painting Addon")) roomList.add("Painting Addon");
                                
                                // Ensure standard order
                                roomList.remove("Add Extra Room");
                                roomList.remove("Painting Addon");
                                roomList.add("Add Extra Room");
                                roomList.add("Painting Addon");
                                
                                viewModel.setRoomConfigList(roomList);
                                adapter.notifyDataSetChanged();
                            }
                        }
                        
                        // 2. Fetch measurements (Quotation)
                        fetchMeasurementsOnly(enquiryId);
                    }

                    @Override
                    public void onFailure(@NonNull Call<com.paintplanner.app.data.model.JobDetailsResponse> call, @NonNull Throwable t) {
                        fetchMeasurementsOnly(enquiryId);
                    }
                });
    }

    private void fetchMeasurementsOnly(String enquiryId) {
        com.paintplanner.app.data.remote.RetrofitBuilder.getRetrofitInstance()
            .create(ApiService.class)
            .getFullQuotation(enquiryId)
            .enqueue(new Callback<com.paintplanner.app.data.model.QuotationResponse>() {
                @Override
                public void onResponse(@NonNull Call<com.paintplanner.app.data.model.QuotationResponse> call, @NonNull Response<com.paintplanner.app.data.model.QuotationResponse> response) {
                    if (isAdded() && binding != null) {
                        binding.progressBar.setVisibility(View.GONE);
                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            if (response.body().getRates() != null) {
                                viewModel.setPaintRates(response.body().getRates());
                            }
                            populateViewModelFromQuotation(response.body());
                        }
                    }
                }

                @Override
                public void onFailure(@NonNull Call<com.paintplanner.app.data.model.QuotationResponse> call, @NonNull Throwable t) {
                    if (isAdded() && binding != null) binding.progressBar.setVisibility(View.GONE);
                }
            });
    }

    private void populateViewModelFromQuotation(com.paintplanner.app.data.model.QuotationResponse response) {
        if (response.getQuotation() == null) return;
        
        com.paintplanner.app.utils.PreferenceManager pref = new com.paintplanner.app.utils.PreferenceManager(requireContext());
        String currentUserId = pref.getUserId();
        if (currentUserId == null || currentUserId.isEmpty() || currentUserId.equals("No ID")) {
            currentUserId = pref.getUserEmail();
        }
        
        List<String> existingRooms = new ArrayList<>();
        for (com.paintplanner.app.data.model.QuotationResponse.RoomQuotation room : response.getQuotation()) {
            if ("Requirement Summary".equalsIgnoreCase(room.roomName)) continue;

            if ("Painting Addon".equalsIgnoreCase(room.roomName) || "Addon".equalsIgnoreCase(room.roomName)) {
                Map<String, Object> addonRequest = new HashMap<>();
                addonRequest.put("enquiry_id", getArguments() != null ? getArguments().getString("enquiryId") : "");
                addonRequest.put("user_id", currentUserId);
                List<Map<String, Object>> addonsList = new ArrayList<>();
                if (room.walls != null) {
                    for (com.paintplanner.app.data.model.QuotationResponse.WallQuotation w : room.walls) {
                        Map<String, Object> a = new HashMap<>();
                        a.put("name", w.wallName);
                        a.put("area", w.length); 
                        a.put("paint_type", w.paintType);
                        
                        double rate = w.rate;
                        if (rate <= 0 && w.length > 0) {
                            rate = w.storedCost / w.length;
                        }
                        if (rate <= 0) {
                            rate = viewModel.getRate(w.paintType);
                        }
                        a.put("rate", rate);
                        
                        double totalPrice = w.storedCost;
                        if (totalPrice <= 0 && w.length > 0 && rate > 0) {
                            totalPrice = w.length * rate;
                        }
                        a.put("total_price", totalPrice);
                        
                        addonsList.add(a);
                    }
                }
                addonRequest.put("addons", addonsList);
                viewModel.saveAddonData(addonRequest);
                if (!addonsList.isEmpty()) {
                    completedRooms.add("Painting Addon");
                }
            } else {
                // Map to RoomDetailsRequest structure
                com.paintplanner.app.data.model.RoomDetailsRequest req = new com.paintplanner.app.data.model.RoomDetailsRequest();
                req.enquiryId = getArguments() != null ? getArguments().getString("enquiryId") : "";
                req.userId = currentUserId;
                req.roomName = room.roomName;
                // ...
                req.length = room.length;
                req.width = room.width;
                req.height = room.height;
                req.walls = new ArrayList<>();
                if (room.walls != null) {
                    for (com.paintplanner.app.data.model.QuotationResponse.WallQuotation w : room.walls) {
                        com.paintplanner.app.data.model.RoomDetailsRequest.WallRequest wr = new com.paintplanner.app.data.model.RoomDetailsRequest.WallRequest();
                        wr.wallName = w.wallName;
                        wr.paintType = w.paintType;
                        wr.length = w.length;
                        if (w.wallName != null && w.wallName.toLowerCase().contains("ceiling") && w.height <= 0) {
                            wr.height = w.width;
                        } else {
                            wr.height = w.height;
                        }
                        wr.coatType = w.coatType;
                        wr.hasBaseRequirement = w.hasBaseRequirement;
                        wr.colorDecided = w.colorDecidedVal;
                        
                        // Map exclusions back
                        wr.exclusions = new ArrayList<>();
                        if (w.exclusions != null) {
                            for (com.paintplanner.app.data.model.QuotationResponse.ExclusionQuotation eq : w.exclusions) {
                                com.paintplanner.app.data.model.RoomDetailsRequest.ExclusionRequest er = new com.paintplanner.app.data.model.RoomDetailsRequest.ExclusionRequest();
                                er.itemType = eq.itemType;
                                er.length = eq.length;
                                er.width = eq.width;
                                wr.exclusions.add(er);
                            }
                        }

                        req.walls.add(wr);
                    }
                }
                viewModel.saveRoomData(room.roomName, req);
                completedRooms.add(room.roomName);
                existingRooms.add(room.roomName);
            }
        }
        
        // Merge with current room list
        for (String room : existingRooms) {
            if (!roomList.contains(room)) {
                int index = roomList.indexOf("Add Extra Room");
                if (index != -1) {
                    roomList.add(index, room);
                } else {
                    roomList.add(room);
                }
            }
        }
        
        // Ensure special items are at the bottom
        if (!roomList.contains("Add Extra Room")) roomList.add("Add Extra Room");
        if (!roomList.contains("Painting Addon")) roomList.add("Painting Addon");
        
        roomList.remove("Add Extra Room");
        roomList.remove("Painting Addon");
        roomList.add("Add Extra Room");
        roomList.add("Painting Addon");

        viewModel.setRoomConfigList(roomList);
        adapter.notifyDataSetChanged();
    }

    private void syncAndSaveAll(String enquiryId) {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnContinueMeasurement.setEnabled(false);

        List<String> currentRooms = new ArrayList<>();
        for (String r : roomList) {
            if (!"Add Extra Room".equalsIgnoreCase(r) && !"Painting Addon".equalsIgnoreCase(r)) {
                currentRooms.add(r);
            }
        }

        Map<String, Object> syncReq = new HashMap<>();
        syncReq.put("enquiry_id", enquiryId);
        syncReq.put("rooms", currentRooms);
        syncReq.put("bhk_type", getArguments() != null ? getArguments().getString("bhkType", "") : "");

        com.paintplanner.app.data.remote.ApiClient.getApiService().syncRoomConfiguration(syncReq)
            .enqueue(new Callback<com.paintplanner.app.data.model.AuthResponse>() {
                @Override
                public void onResponse(@NonNull Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Response<com.paintplanner.app.data.model.AuthResponse> response) {
                    if (isAdded()) {
                        // After syncing, proceed to save individual room details
                        saveAllRoomsToServer(viewModel.getAllRoomData(), viewModel.getAddonData(), enquiryId);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Throwable t) {
                    if (isAdded()) {
                        saveAllRoomsToServer(viewModel.getAllRoomData(), viewModel.getAddonData(), enquiryId);
                    }
                }
            });
    }

    private void saveAllRoomsToServer(Map<String, com.paintplanner.app.data.model.RoomDetailsRequest> allData, Map<String, Object> addonData, String enquiryId) {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnContinueMeasurement.setEnabled(false);
        
        // Use roomList to ensure even rooms with no measurements are saved to maintain configuration
        List<String> roomsToSave = new ArrayList<>();
        for (String r : roomList) {
            if (!"Add Extra Room".equalsIgnoreCase(r) && !"Painting Addon".equalsIgnoreCase(r)) {
                roomsToSave.add(r);
            }
        }

        final int totalToSave = roomsToSave.size() + (addonData != null ? 1 : 0);
        final java.util.concurrent.atomic.AtomicInteger count = new java.util.concurrent.atomic.AtomicInteger(0);
        final java.util.concurrent.atomic.AtomicInteger successCount = new java.util.concurrent.atomic.AtomicInteger(0);

        if (totalToSave == 0) {
            handleSaveComplete(1, 0, enquiryId); // Assume success if nothing to save
            return;
        }

        com.paintplanner.app.utils.PreferenceManager pref = new com.paintplanner.app.utils.PreferenceManager(requireContext());
        String currentUserId = pref.getUserId();
        if (currentUserId == null || currentUserId.isEmpty() || currentUserId.equals("No ID")) {
            currentUserId = pref.getUserEmail();
        }
        
        String bhkType = getArguments() != null ? getArguments().getString("bhkType", "") : "";

        for (String roomName : roomsToSave) {
            com.paintplanner.app.data.model.RoomDetailsRequest request = allData.get(roomName);
            if (request == null) {
                // Create a dummy request for rooms with no measurements yet
                request = new com.paintplanner.app.data.model.RoomDetailsRequest();
                request.enquiryId = enquiryId;
                request.userId = currentUserId;
                request.roomName = roomName;
                request.length = 0;
                request.width = 0;
                request.height = 0;
                request.walls = new ArrayList<>();
            }
            request.bhkType = bhkType; // Ensure BHK type is updated

            com.paintplanner.app.data.remote.ApiClient.getApiService().saveRoomDetails(request)
                .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.AuthResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Response<com.paintplanner.app.data.model.AuthResponse> response) {
                        int current = count.incrementAndGet();
                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            successCount.incrementAndGet();
                        }
                        if (current == totalToSave) handleSaveComplete(successCount.get(), totalToSave, enquiryId);
                    }

                    @Override
                    public void onFailure(@NonNull Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Throwable t) {
                        int current = count.incrementAndGet();
                        if (current == totalToSave) handleSaveComplete(successCount.get(), totalToSave, enquiryId);
                    }
                });
        }

        if (addonData != null) {
            com.paintplanner.app.data.remote.ApiClient.getApiService().savePaintingAddons(addonData)
                .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.AuthResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Response<com.paintplanner.app.data.model.AuthResponse> response) {
                        int current = count.incrementAndGet();
                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            successCount.incrementAndGet();
                        }
                        if (current == totalToSave) handleSaveComplete(successCount.get(), totalToSave, enquiryId);
                    }

                    @Override
                    public void onFailure(@NonNull Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Throwable t) {
                        int current = count.incrementAndGet();
                        if (current == totalToSave) handleSaveComplete(successCount.get(), totalToSave, enquiryId);
                    }
                });
        }
    }

    private void deleteRoomFromDatabase(String enquiryId, String roomName) {
        if (enquiryId == null || enquiryId.equals("0") || enquiryId.equals("1")) return;
        
        binding.progressBar.setVisibility(View.VISIBLE);
        com.paintplanner.app.data.remote.ApiClient.getApiService().deleteRoomDetails(enquiryId, roomName)
                .enqueue(new Callback<com.paintplanner.app.data.model.AuthResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Response<com.paintplanner.app.data.model.AuthResponse> response) {
                        if (isAdded() && binding != null) {
                            binding.progressBar.setVisibility(View.GONE);
                            if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                                ToastUtils.show(getContext(), roomName + " removed from database");
                                
                                // Sync the room configuration too after individual room deletion
                                List<String> currentRooms = new ArrayList<>();
                                for (String r : roomList) {
                                    if (!"Add Extra Room".equalsIgnoreCase(r) && !"Painting Addon".equalsIgnoreCase(r)) {
                                        currentRooms.add(r);
                                    }
                                }
                                Map<String, Object> syncReq = new HashMap<>();
                                syncReq.put("enquiry_id", enquiryId);
                                syncReq.put("rooms", currentRooms);
                                syncReq.put("bhk_type", getArguments() != null ? getArguments().getString("bhkType", "") : "");
                                
                                viewModel.setRoomConfigList(roomList);
                                com.paintplanner.app.data.remote.ApiClient.getApiService().syncRoomConfiguration(syncReq).enqueue(new Callback<com.paintplanner.app.data.model.AuthResponse>() {
                                    @Override public void onResponse(Call<com.paintplanner.app.data.model.AuthResponse> call, Response<com.paintplanner.app.data.model.AuthResponse> response) {}
                                    @Override public void onFailure(Call<com.paintplanner.app.data.model.AuthResponse> call, Throwable t) {}
                                });
                            }
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<com.paintplanner.app.data.model.AuthResponse> call, @NonNull Throwable t) {
                        if (isAdded() && binding != null) {
                            binding.progressBar.setVisibility(View.GONE);
                            ToastUtils.show(getContext(), "Failed to delete from database");
                        }
                    }
                });
    }

    private void handleSaveComplete(int success, int total, String enquiryId) {
        if (isAdded() && binding != null) {
            binding.progressBar.setVisibility(View.GONE);
            binding.btnContinueMeasurement.setEnabled(true);
            
            if (success > 0) {
                ToastUtils.show(getContext(), "Quotation Updated Successfully");
                
                // Update local persistence after successful server sync
                if (viewModel != null && !enquiryId.isEmpty()) {
                    viewModel.persistToLocal(requireContext(), enquiryId.replaceAll("[^0-9]", ""));
                }
                
                Bundle bundle = new Bundle();
                bundle.putString("enquiryId", enquiryId);
                bundle.putBoolean("autoGeneratePdf", false);
                bundle.putBoolean("shouldAutoShare", false);
                if (getArguments() != null) {
                    bundle.putString("customerPhone", getArguments().getString("phoneNumber"));
                    bundle.putString("customerName", getArguments().getString("customerName"));
                    bundle.putBoolean("isUpdate", getArguments().getBoolean("isUpdate", false));
                }
                Navigation.findNavController(requireView()).navigate(R.id.action_measurement_to_fullQuotation, bundle);
            } else {
                ToastUtils.show(getContext(), "Failed to save. Please try again.");
            }
        }
    }

    private void navigateToQuotation(String enquiryId) {
        Bundle bundle = new Bundle();
        bundle.putString("enquiryId", enquiryId);
        if (getArguments() != null) {
            bundle.putString("customerPhone", getArguments().getString("phoneNumber"));
            bundle.putString("customerName", getArguments().getString("customerName"));
            bundle.putBoolean("isUpdate", getArguments().getBoolean("isUpdate", false));
        }
        Navigation.findNavController(requireView()).navigate(R.id.action_measurement_to_fullQuotation, bundle);
    }

    private void fetchCompletedRooms(String enquiryId) {
        ApiService apiService = RetrofitBuilder.getRetrofitInstance().create(ApiService.class);
        apiService.getCompletedRooms(enquiryId).enqueue(new Callback<com.paintplanner.app.data.model.CompletedRoomsResponse>() {
            @Override
            public void onResponse(Call<com.paintplanner.app.data.model.CompletedRoomsResponse> call, Response<com.paintplanner.app.data.model.CompletedRoomsResponse> response) {
                if (isAdded() && binding != null && response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    List<String> completed = response.body().getCompletedRooms();
                    if (completed != null) {
                        completedRooms.addAll(completed);
                        adapter.notifyDataSetChanged();
                    }
                }
            }

            @Override
            public void onFailure(Call<com.paintplanner.app.data.model.CompletedRoomsResponse> call, Throwable t) {}
        });
    }

    private void showAddExtraRoomBottomSheet() {
        AddExtraRoomBottomSheetFragment bottomSheet = new AddExtraRoomBottomSheetFragment();
        bottomSheet.setOnRoomSelectedListener(roomName -> {
            if (roomList.contains(roomName)) {
                ToastUtils.show(getContext(), roomName + " already exists");
                return;
            }
            int insertIndex = 0;
            for (int i = 0; i < roomList.size(); i++) {
                if ("Add Extra Room".equalsIgnoreCase(roomList.get(i))) {
                    insertIndex = i;
                    break;
                }
            }
            roomList.add(insertIndex, roomName);
            adapter.notifyItemInserted(insertIndex);
            binding.rvRooms.scrollToPosition(insertIndex);
        });
        bottomSheet.show(getChildFragmentManager(), "AddExtraRoom");
    }

    private void fetchRoomsFromServer(String bhkType) {
        if (binding == null) return;
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.tvEmptyError.setVisibility(View.GONE);
        
        ApiService apiService = RetrofitBuilder.getRetrofitInstance().create(ApiService.class);
        apiService.getRoomConfiguration(bhkType).enqueue(new Callback<RoomConfigResponse>() {
            @Override
            public void onResponse(Call<RoomConfigResponse> call, Response<RoomConfigResponse> response) {
                if (!isAdded() || binding == null) return;
                binding.progressBar.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    List<String> newStandardRooms = new ArrayList<>();
                    for (String room : response.body().getRooms()) {
                        newStandardRooms.add("Addon".equalsIgnoreCase(room) ? "Painting Addon" : room);
                    }

                    // To handle 1 BHK -> 1 RK correctly, we replace standard rooms 
                    // but keep rooms that have already been measured (completed)
                    List<String> updatedList = new ArrayList<>(newStandardRooms);
                    
                    for (String existingRoom : roomList) {
                        // If an existing room is NOT in the new config but IS completed, 
                        // it means it's an extra room or previously measured room we should keep.
                        if (!updatedList.contains(existingRoom) && 
                            completedRooms.contains(existingRoom) && 
                            !"Add Extra Room".equals(existingRoom) && 
                            !"Painting Addon".equals(existingRoom)) {
                            updatedList.add(existingRoom);
                        }
                    }
                    
                    // Ensure special actions are always at the end
                    updatedList.remove("Add Extra Room");
                    updatedList.remove("Painting Addon");
                    updatedList.add("Add Extra Room");
                    updatedList.add("Painting Addon");

                    roomList.clear();
                    roomList.addAll(updatedList);
                    viewModel.setRoomConfigList(roomList);
                    adapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onFailure(Call<RoomConfigResponse> call, Throwable t) {
                if (isAdded()) binding.progressBar.setVisibility(View.GONE);
            }
        });
    }

    private static class RoomAdapter extends RecyclerView.Adapter<RoomAdapter.ViewHolder> {
        private final List<String> rooms;
        private final java.util.Set<String> completedRooms;
        private final OnRoomActionListener listener;

        public interface OnRoomActionListener { 
            void onRoomClick(String room);
            void onRoomRemove(String room);
        }
        
        public RoomAdapter(List<String> rooms, java.util.Set<String> completedRooms, OnRoomActionListener listener) {
            this.rooms = rooms;
            this.completedRooms = completedRooms;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_room_selection, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String room = rooms.get(position);
            holder.tvRoomName.setText(room);
            
            boolean isSpecialItem = "Add Extra Room".equalsIgnoreCase(room) || 
                                  "Painting Addon".equalsIgnoreCase(room) || 
                                  "Addon".equalsIgnoreCase(room);
                                  
            if ("Add Extra Room".equalsIgnoreCase(room)) {
                holder.ivRoomIcon.setImageResource(R.drawable.ic_add_circle);
                holder.ivArrowNext.setVisibility(View.GONE);
                holder.ivRemoveRoom.setVisibility(View.GONE);
            } else if (room != null && room.startsWith("Service:")) {
                holder.ivRoomIcon.setImageResource(R.drawable.ic_edit);
                holder.ivArrowNext.setVisibility(View.GONE);
                holder.ivRemoveRoom.setVisibility(View.GONE);
            } else {
                holder.ivRoomIcon.setImageResource(R.drawable.ic_home);
                holder.ivArrowNext.setVisibility(View.VISIBLE);
                // Only show remove for standard rooms, not special buttons
                holder.ivRemoveRoom.setVisibility(isSpecialItem ? View.GONE : View.VISIBLE);
            }
            
            holder.ivStatusComplete.setVisibility(completedRooms.contains(room) ? View.VISIBLE : View.GONE);
            
            holder.itemView.setOnClickListener(v -> listener.onRoomClick(room));
            
            holder.ivRemoveRoom.setOnClickListener(v -> {
                if (listener != null) listener.onRoomRemove(room);
            });
        }

        @Override public int getItemCount() { return rooms.size(); }

        public static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvRoomName;
            ImageView ivRoomIcon, ivRemoveRoom;
            View ivStatusComplete, ivArrowNext;
            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvRoomName = itemView.findViewById(R.id.tv_room_name);
                ivRoomIcon = itemView.findViewById(R.id.iv_room_icon);
                ivStatusComplete = itemView.findViewById(R.id.iv_status_complete);
                ivArrowNext = itemView.findViewById(R.id.iv_arrow_next);
                ivRemoveRoom = itemView.findViewById(R.id.iv_remove_room);
            }
        }
    }
}
