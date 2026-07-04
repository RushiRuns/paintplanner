package com.paintplanner.app.presentation.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import static com.paintplanner.app.utils.ToastUtils.show;

import androidx.annotation.NonNull;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.paintplanner.app.R;
import com.paintplanner.app.data.model.InspectionImagesResponse;
import com.paintplanner.app.data.remote.ApiClient;
import com.paintplanner.app.databinding.FragmentInspectionImagesBinding;
import com.paintplanner.app.utils.BaseFragment;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class InspectionImagesFragment extends BaseFragment<FragmentInspectionImagesBinding> {

    private ImageAdapter adapter;
    private final List<InspectionImagesResponse.InspectionImage> imageList = new ArrayList<>();

    @Override
    protected FragmentInspectionImagesBinding inflateBinding(@NonNull LayoutInflater inflater, ViewGroup container) {
        return FragmentInspectionImagesBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        adapter = new ImageAdapter(imageList);
        binding.rvImages.setAdapter(adapter);

        String enquiryId = getArguments() != null ? getArguments().getString("enquiryId", "1") : "1";
        fetchImages(enquiryId);
    }

    private void fetchImages(String enquiryId) {
        binding.progressBar.setVisibility(View.VISIBLE);
        ApiClient.getApiService().getInspectionImages(enquiryId).enqueue(new Callback<InspectionImagesResponse>() {
            @Override
            public void onResponse(@NonNull Call<InspectionImagesResponse> call, @NonNull Response<InspectionImagesResponse> response) {
                if (isAdded()) {
                    binding.progressBar.setVisibility(View.GONE);
                    if (response.isSuccessful() && response.body() != null && "success".equals(response.body().getStatus())) {
                        imageList.clear();
                        if (response.body().getImages() != null) {
                            imageList.addAll(response.body().getImages());
                        }
                        adapter.notifyDataSetChanged();

                        if (imageList.isEmpty()) {
                            binding.tvNoImages.setVisibility(View.VISIBLE);
                        } else {
                            binding.tvNoImages.setVisibility(View.GONE);
                        }
                    } else {
                        show(getContext(), "Failed to load images");
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<InspectionImagesResponse> call, @NonNull Throwable t) {
                if (isAdded()) {
                    binding.progressBar.setVisibility(View.GONE);
                    show(getContext(), "Error: " + t.getMessage());
                }
            }
        });
    }

    private class ImageAdapter extends RecyclerView.Adapter<ImageAdapter.ViewHolder> {
        private final List<InspectionImagesResponse.InspectionImage> images;

        public ImageAdapter(List<InspectionImagesResponse.InspectionImage> images) {
            this.images = images;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_inspection_image, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            InspectionImagesResponse.InspectionImage image = images.get(position);
            holder.tvType.setText(image.getImageType());

            String baseUrl = com.paintplanner.app.data.remote.RetrofitBuilder.getRetrofitInstance().baseUrl().toString();
            String path = image.getImagePath();
            String imageUrl;
            
            if (path != null && (path.startsWith("http://") || path.startsWith("https://"))) {
                imageUrl = path;
            } else if (path != null) {
                // Replace backslashes for Windows servers
                path = path.replace("\\", "/");
                
                // Encode each segment of the path to handle special characters like '#'
                String[] segments = path.split("/");
                StringBuilder encodedPath = new StringBuilder();
                for (int i = 0; i < segments.length; i++) {
                    try {
                        encodedPath.append(java.net.URLEncoder.encode(segments[i], "UTF-8").replace("+", "%20"));
                    } catch (java.io.UnsupportedEncodingException e) {
                        encodedPath.append(segments[i]);
                    }
                    if (i < segments.length - 1) {
                        encodedPath.append("/");
                    }
                }
                imageUrl = baseUrl + encodedPath.toString();
            } else {
                imageUrl = "";
            }
            
            android.util.Log.d("InspectionImages", "Loading image: " + imageUrl);

            Glide.with(holder.itemView.getContext())
                    .load(imageUrl)
                    .centerCrop()
                    .listener(new com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable>() {
                        @Override
                        public boolean onLoadFailed(@androidx.annotation.Nullable com.bumptech.glide.load.engine.GlideException e, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, boolean isFirstResource) {
                            android.util.Log.e("InspectionImages", "Glide Load Failed for: " + imageUrl, e);
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(android.graphics.drawable.Drawable resource, Object model, com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable> target, com.bumptech.glide.load.DataSource dataSource, boolean isFirstResource) {
                            return false;
                        }
                    })
                    .into(holder.ivImage);
        }

        @Override
        public int getItemCount() {
            return images.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            ImageView ivImage;
            TextView tvType;

            public ViewHolder(@NonNull View view) {
                super(view);
                ivImage = view.findViewById(R.id.iv_inspection_image);
                tvType = view.findViewById(R.id.tv_image_type);
            }
        }
    }
}
