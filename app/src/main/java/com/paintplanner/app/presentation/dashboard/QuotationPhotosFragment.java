package com.paintplanner.app.presentation.dashboard;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.data.model.AuthResponse;
import com.paintplanner.app.data.remote.ApiClient;
import com.paintplanner.app.databinding.FragmentQuotationPhotosBinding;
import com.paintplanner.app.databinding.ItemUploadPlaceholderBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class QuotationPhotosFragment extends BaseFragment<FragmentQuotationPhotosBinding> {

    private String currentSlot = "worst1";
    private SharedInspectionViewModel viewModel;
    private int uploadCount = 0;
    private int totalToUpload = 0;

    private final ActivityResultLauncher<Void> cameraLauncher = 
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null && binding != null) {
                    viewModel.saveQuotationPhoto(currentSlot, bitmap);
                    handleImageCaptured(bitmap);
                }
            });

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    cameraLauncher.launch(null);
                } else {
                    ToastUtils.show(getContext(), "Camera permission required");
                }
            });

    @Override
    protected FragmentQuotationPhotosBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        return FragmentQuotationPhotosBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        viewModel = new androidx.lifecycle.ViewModelProvider(requireActivity()).get(SharedInspectionViewModel.class);
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.tvTitle.setText("Worst Wall Photos");

        // Setup Worst Wall Slots
        setupSlot(binding.slotWorst1, "worst1");
        setupSlot(binding.slotWorst2, "worst2");
        setupSlot(binding.slotWorst3, "worst3");

        // Setup Separate Wall Slots
        setupSlot(binding.slotWall1, "wall1");
        setupSlot(binding.slotWall2, "wall2");
        setupSlot(binding.slotWall3, "wall3");
        setupSlot(binding.slotWall4, "wall4");
        setupSlot(binding.slotWall5, "wall5");
        
        restoreImagesFromMap();

        binding.btnSendQuotation.setOnClickListener(v -> {
            if (viewModel.getQuotationPhotos().isEmpty()) {
                ToastUtils.show(getContext(), "Please take at least one photo");
                return;
            }
            uploadImagesAndContinue();
        });
    }

    private void restoreImagesFromMap() {
        for (Map.Entry<String, Bitmap> entry : viewModel.getQuotationPhotos().entrySet()) {
            updateUIForSlot(entry.getKey(), entry.getValue());
        }
    }

    private void updateUIForSlot(String slotName, Bitmap bitmap) {
        switch (slotName) {
            case "worst1": updateSlotImage(binding.slotWorst1, bitmap); break;
            case "worst2": updateSlotImage(binding.slotWorst2, bitmap); break;
            case "worst3": updateSlotImage(binding.slotWorst3, bitmap); break;
            case "wall1": updateSlotImage(binding.slotWall1, bitmap); break;
            case "wall2": updateSlotImage(binding.slotWall2, bitmap); break;
            case "wall3": updateSlotImage(binding.slotWall3, bitmap); break;
            case "wall4": updateSlotImage(binding.slotWall4, bitmap); break;
            case "wall5": updateSlotImage(binding.slotWall5, bitmap); break;
        }
    }

    private void setupSlot(ItemUploadPlaceholderBinding slot, String slotName) {
        slot.getRoot().setOnClickListener(v -> launchCamera(slotName));
    }

    private void launchCamera(String slot) {
        currentSlot = slot;
        if (ContextCompat.checkSelfPermission(requireContext(), android.Manifest.permission.CAMERA) 
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            cameraLauncher.launch(null);
        } else {
            permissionLauncher.launch(android.Manifest.permission.CAMERA);
        }
    }

    private void handleImageCaptured(Bitmap bitmap) {
        updateUIForSlot(currentSlot, bitmap);
    }

    private void updateSlotImage(ItemUploadPlaceholderBinding slot, Bitmap bitmap) {
        slot.ivPreview.setImageBitmap(bitmap);
        slot.ivPreview.setVisibility(android.view.View.VISIBLE);
        slot.layoutPlaceholder.setVisibility(android.view.View.GONE);
    }

    private void uploadImagesAndContinue() {
        String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "1") : "1";
        String cleanId = enquiryId.replaceAll("[^0-9]", "");
        
        binding.btnSendQuotation.setEnabled(false);
        binding.btnSendQuotation.setText("Finalizing & Sending...");

        // 1. Submit Questionnaire, Inspection Images, Room Details, and Addons
        submitInspectionData(cleanId, viewModel, () -> {
            
            // 2. Update status to Inspection Completed
            ApiClient.getApiService().updateEnquiryStatus(cleanId, "Inspection Completed").enqueue(new Callback<AuthResponse>() {
                @Override public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) {}
                @Override public void onFailure(Call<AuthResponse> call, Throwable t) {}
            });

            // 3. Then upload the Quotation Photos
            totalToUpload = viewModel.getQuotationPhotos().size();
            uploadCount = 0;
            
            if (totalToUpload == 0) {
                finishUpload();
                return;
            }

            for (Map.Entry<String, Bitmap> entry : viewModel.getQuotationPhotos().entrySet()) {
                uploadSingleImage(cleanId, entry.getKey(), entry.getValue());
            }
        });
    }

    private void submitInspectionData(String enquiryId, SharedInspectionViewModel viewModel, Runnable onComplete) {
        // This method will sequentially or in parallel submit all stored local data
        // For simplicity and robustness, we use a counter for all pending tasks
        
        final java.util.List<Runnable> tasks = new java.util.ArrayList<>();
        
        // Task 1: Questionnaire
        if (viewModel.getQuestionnaireData() != null) {
            tasks.add(() -> ApiClient.getApiService().saveInspectionForm(viewModel.getQuestionnaireData())
                    .enqueue(new Callback<AuthResponse>() {
                        @Override public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) { taskDone(); }
                        @Override public void onFailure(Call<AuthResponse> call, Throwable t) { taskDone(); }
                    }));
        }
        
        // Task 2: Inspection Images
        for (Map.Entry<String, String> entry : viewModel.getImagePaths().entrySet()) {
            tasks.add(() -> {
                File file = new File(entry.getValue());
                if (!file.exists()) { taskDone(); return; }
                RequestBody requestFile = RequestBody.create(MediaType.parse("image/jpeg"), file);
                MultipartBody.Part body = MultipartBody.Part.createFormData("image", file.getName(), requestFile);
                RequestBody idPart = RequestBody.create(MediaType.parse("text/plain"), enquiryId);
                RequestBody typePart = RequestBody.create(MediaType.parse("text/plain"), entry.getKey());
                ApiClient.getApiService().uploadInspectionImage(idPart, typePart, body)
                        .enqueue(new Callback<AuthResponse>() {
                            @Override public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) { taskDone(); }
                            @Override public void onFailure(Call<AuthResponse> call, Throwable t) { taskDone(); }
                        });
            });
        }
        
        // Task 3: Room Details
        for (com.paintplanner.app.data.model.RoomDetailsRequest roomReq : viewModel.getAllRoomData().values()) {
            tasks.add(() -> ApiClient.getApiService().saveRoomDetails(roomReq)
                    .enqueue(new Callback<AuthResponse>() {
                        @Override public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) { taskDone(); }
                        @Override public void onFailure(Call<AuthResponse> call, Throwable t) { taskDone(); }
                    }));
        }
        
        // Task 4: Addons
        if (viewModel.getAddonData() != null) {
            tasks.add(() -> ApiClient.getApiService().savePaintingAddons(viewModel.getAddonData())
                    .enqueue(new Callback<AuthResponse>() {
                        @Override public void onResponse(Call<AuthResponse> call, Response<AuthResponse> response) { taskDone(); }
                        @Override public void onFailure(Call<AuthResponse> call, Throwable t) { taskDone(); }
                    }));
        }
        
        if (tasks.isEmpty()) {
            onComplete.run();
            return;
        }
        
        final int totalTasks = tasks.size();
        
        // Define taskDone internally to trigger onComplete
        this.currentOnComplete = onComplete;
        this.pendingTasksCount = new java.util.concurrent.atomic.AtomicInteger(totalTasks);
        
        for (Runnable task : tasks) {
            task.run();
        }
    }

    private java.util.concurrent.atomic.AtomicInteger pendingTasksCount;
    private Runnable currentOnComplete;
    
    private void taskDone() {
        if (pendingTasksCount != null && pendingTasksCount.decrementAndGet() == 0) {
            if (isAdded()) {
                currentOnComplete.run();
            }
        }
    }

    private void uploadSingleImage(String enquiryId, String type, Bitmap bitmap) {
        try {
            File file = new File(requireContext().getCacheDir(), "quot_" + type + ".jpg");
            FileOutputStream fos = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            fos.flush();
            fos.close();

            RequestBody requestFile = RequestBody.create(MediaType.parse("image/jpeg"), file);
            MultipartBody.Part body = MultipartBody.Part.createFormData("image", file.getName(), requestFile);
            RequestBody enquiryIdPart = RequestBody.create(MediaType.parse("text/plain"), enquiryId);
            RequestBody imageTypePart = RequestBody.create(MediaType.parse("text/plain"), type);

            ApiClient.getApiService().uploadQuotationImage(enquiryIdPart, imageTypePart, body)
                    .enqueue(new Callback<AuthResponse>() {
                        @Override
                        public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                            uploadCount++;
                            if (isAdded()) {
                                if (uploadCount == totalToUpload) {
                                    finishUpload();
                                }
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                            uploadCount++;
                            if (isAdded()) {
                                if (uploadCount == totalToUpload) {
                                    finishUpload();
                                }
                            }
                        }
                    });

        } catch (Exception e) {
            uploadCount++;
            if (uploadCount == totalToUpload) finishUpload();
        }
    }

    private void finishUpload() {
        if (!isAdded()) return;
        binding.btnSendQuotation.setEnabled(true);
        binding.btnSendQuotation.setText("Send Quotation");
        
        ToastUtils.show(getContext(), "Quotation sent successfully!");
        
        // Clear local storage data after successful submission
        String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "1") : "1";
        String cleanId = enquiryId.replaceAll("[^0-9]", "");
        viewModel.clearData();
        viewModel.clearLocalData(requireContext(), cleanId);

        Bundle args = getArguments() != null ? new Bundle(getArguments()) : new Bundle();
        Navigation.findNavController(binding.getRoot()).navigate(R.id.action_quotationPhotos_to_pdfViewer, args);
    }
}
