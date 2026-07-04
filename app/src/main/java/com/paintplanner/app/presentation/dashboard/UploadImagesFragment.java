package com.paintplanner.app.presentation.dashboard;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.Navigation;

import com.bumptech.glide.Glide;
import com.paintplanner.app.R;
import com.paintplanner.app.data.model.AuthResponse;
import com.paintplanner.app.data.remote.ApiClient;
import com.paintplanner.app.databinding.FragmentUploadImagesBinding;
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

public class UploadImagesFragment extends BaseFragment<FragmentUploadImagesBinding> {

    private String currentSlotKey;
    private SharedInspectionViewModel viewModel;

    private final ActivityResultLauncher<Void> cameraLauncher = 
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    String path = saveCapturedBitmap(bitmap, currentSlotKey);
                    if (path != null) {
                        viewModel.saveImagePath(currentSlotKey, path);
                        updateSlotUI(currentSlotKey, path);
                        checkAllImagesUploaded();
                        
                        String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
                        if (!enquiryId.isEmpty()) {
                            viewModel.persistToLocal(requireContext(), enquiryId.replaceAll("[^0-9]", ""));
                        }
                    }
                } else {
                    ToastUtils.show(getContext(), "Failed to capture image");
                }
            });

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    try {
                        cameraLauncher.launch(null);
                    } catch (Exception e) {
                        ToastUtils.show(getContext(), "Error opening camera");
                    }
                } else {
                    ToastUtils.show(getContext(), "Camera permission is required to take photos");
                }
            });

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new androidx.lifecycle.ViewModelProvider(requireActivity()).get(SharedInspectionViewModel.class);
        if (savedInstanceState != null) {
            currentSlotKey = savedInstanceState.getString("currentSlotKey");
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("currentSlotKey", currentSlotKey);
    }

    @Override
    protected FragmentUploadImagesBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        return FragmentUploadImagesBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        viewModel.setLastStep("photos");
        final boolean isContinue = getArguments() != null && getArguments().getBoolean("isContinue", false);

        // Handle back navigation for the entire header
        binding.header.setOnClickListener(v -> {
            Navigation.findNavController(v).navigateUp();
        });

        binding.btnBack.setOnClickListener(v -> binding.header.performClick());
        
        setupCameraSlots();
        
        if (viewModel.getImagePaths().isEmpty()) {
            fetchExistingImages();
        } else {
            restoreImagesFromMap();
        }

        binding.btnContinue.setOnClickListener(v -> {
            if (viewModel.getImagePaths().isEmpty()) {
                ToastUtils.show(getContext(), "Please upload at least one image");
                return;
            }
            uploadAllImagesToServerAndContinue();
        });
    }

    private void fetchExistingImages() {
        String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "1") : "1";
        String cleanId = enquiryId.replaceAll("[^0-9]", "");
        
        ApiClient.getApiService().getInspectionImages(cleanId).enqueue(new Callback<com.paintplanner.app.data.model.InspectionImagesResponse>() {
            @Override
            public void onResponse(@NonNull Call<com.paintplanner.app.data.model.InspectionImagesResponse> call, @NonNull Response<com.paintplanner.app.data.model.InspectionImagesResponse> response) {
                if (isAdded() && response.isSuccessful() && response.body() != null) {
                    java.util.List<com.paintplanner.app.data.model.InspectionImagesResponse.InspectionImage> images = response.body().getImages();
                    if (images != null) {
                        for (com.paintplanner.app.data.model.InspectionImagesResponse.InspectionImage img : images) {
                            String type = img.getImageType();
                            String url = "http://tsm.ecssofttech.com/paint_planner/" + img.getImagePath();
                            // Note: for existing images, we store the URL. restoreImagesFromMap handles it via Glide.
                            viewModel.saveImagePath(type, url);
                            updateSlotUI(type, url);
                        }
                    }
                }
            }
            @Override public void onFailure(@NonNull Call<com.paintplanner.app.data.model.InspectionImagesResponse> call, @NonNull Throwable t) {}
        });
    }

    private void uploadAllImagesToServerAndContinue() {
        String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "1") : "1";
        final String cleanId = enquiryId.replaceAll("[^0-9]", "");
        
        java.util.List<Map.Entry<String, String>> imagesToUpload = new java.util.ArrayList<>(viewModel.getImagePaths().entrySet());
        if (imagesToUpload.isEmpty()) {
            saveToViewModelAndContinue();
            return;
        }

        binding.btnContinue.setEnabled(false);
        binding.btnContinue.setText("Syncing Images...");
        
        final java.util.concurrent.atomic.AtomicInteger count = new java.util.concurrent.atomic.AtomicInteger(0);
        final int total = imagesToUpload.size();

        for (Map.Entry<String, String> entry : imagesToUpload) {
            File file = new File(entry.getValue());
            if (!file.exists()) {
                if (count.incrementAndGet() == total) saveToViewModelAndContinue();
                continue;
            }

            RequestBody requestFile = RequestBody.create(MediaType.parse("image/jpeg"), file);
            MultipartBody.Part body = MultipartBody.Part.createFormData("image", file.getName(), requestFile);
            RequestBody idPart = RequestBody.create(MediaType.parse("text/plain"), cleanId);
            RequestBody typePart = RequestBody.create(MediaType.parse("text/plain"), entry.getKey());

            ApiClient.getApiService().uploadInspectionImage(idPart, typePart, body)
                    .enqueue(new Callback<AuthResponse>() {
                        @Override
                        public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                            if (count.incrementAndGet() == total) {
                                if (isAdded()) saveToViewModelAndContinue();
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                            if (count.incrementAndGet() == total) {
                                if (isAdded()) {
                                    ToastUtils.show(getContext(), "Local save only (Sync failed)");
                                    saveToViewModelAndContinue();
                                }
                            }
                        }
                    });
        }
    }

    private void setupCameraSlots() {
        // T-Shirt Slots
        binding.slotTshirt1.getRoot().setOnClickListener(v -> openCamera("tshirt_1"));
        binding.slotTshirt2.getRoot().setOnClickListener(v -> openCamera("tshirt_2"));
        binding.slotTshirt3.getRoot().setOnClickListener(v -> openCamera("tshirt_3"));
        binding.slotTshirt4.getRoot().setOnClickListener(v -> openCamera("tshirt_4"));
        binding.slotTshirt5.getRoot().setOnClickListener(v -> openCamera("tshirt_5"));

        // Shade Card Slots
        binding.slotShade1.getRoot().setOnClickListener(v -> openCamera("shade_1"));
        binding.slotShade2.getRoot().setOnClickListener(v -> openCamera("shade_2"));
        binding.slotShade3.getRoot().setOnClickListener(v -> openCamera("shade_3"));
        binding.slotShade4.getRoot().setOnClickListener(v -> openCamera("shade_4"));
        binding.slotShade5.getRoot().setOnClickListener(v -> openCamera("shade_5"));
    }

    private void restoreImagesFromMap() {
        Map<String, String> paths = viewModel.getImagePaths();
        if (paths == null) return;
        for (Map.Entry<String, String> entry : paths.entrySet()) {
            if (entry.getValue() != null) {
                updateSlotUI(entry.getKey(), entry.getValue());
            }
        }
    }

    private void updateSlotUI(String key, String path) {
        ItemUploadPlaceholderBinding slot = getSlotBinding(key);
        if (slot != null && path != null) {
            slot.ivPreview.setVisibility(View.VISIBLE);
            slot.layoutPlaceholder.setVisibility(View.GONE);
            
            Glide.with(this)
                .load(path)
                .centerCrop()
                .into(slot.ivPreview);
        }
    }

    private ItemUploadPlaceholderBinding getSlotBinding(String key) {
        if (key == null || binding == null) return null;
        switch (key) {
            case "tshirt_1": return binding.slotTshirt1;
            case "tshirt_2": return binding.slotTshirt2;
            case "tshirt_3": return binding.slotTshirt3;
            case "tshirt_4": return binding.slotTshirt4;
            case "tshirt_5": return binding.slotTshirt5;
            case "shade_1": return binding.slotShade1;
            case "shade_2": return binding.slotShade2;
            case "shade_3": return binding.slotShade3;
            case "shade_4": return binding.slotShade4;
            case "shade_5": return binding.slotShade5;
            default: return null;
        }
    }

    private void openCamera(String key) {
        this.currentSlotKey = key;
        if (androidx.core.content.ContextCompat.checkSelfPermission(requireContext(), android.Manifest.permission.CAMERA) 
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            try {
                cameraLauncher.launch(null);
            } catch (Exception e) {
                ToastUtils.show(getContext(), "Camera app not found");
            }
        } else {
            permissionLauncher.launch(android.Manifest.permission.CAMERA);
        }
    }

    private String saveCapturedBitmap(Bitmap bitmap, String key) {
        try {
            File cacheDir = requireContext().getCacheDir();
            File file = new File(cacheDir, "cap_" + key + "_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream out = new FileOutputStream(file)) {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out);
            }
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void saveToViewModelAndContinue() {
        viewModel.setLastStep("questionnaire"); // Next step is questionnaire selection
        String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "") : "";
        if (!enquiryId.isEmpty()) {
            viewModel.persistToLocal(requireContext(), enquiryId.replaceAll("[^0-9]", ""));
        }

        Bundle nextArgs = new Bundle();
        if (getArguments() != null) {
            nextArgs.putAll(getArguments());
        }
        Navigation.findNavController(requireView()).navigate(R.id.action_uploadImages_to_inspectionForm, nextArgs);
    }

    private void checkAllImagesUploaded() {
        binding.btnContinue.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                getResources().getColor(R.color.primary, null)));
        binding.btnContinue.setTextColor(android.graphics.Color.WHITE);
    }
}
