package com.paintplanner.app.presentation.booking;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import static com.paintplanner.app.utils.ToastUtils.show;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.Navigation;
import androidx.transition.TransitionInflater;

import com.bumptech.glide.Glide;
import com.paintplanner.app.R;
import com.paintplanner.app.data.model.QuotationPdfResponse;
import com.paintplanner.app.data.remote.ApiClient;
import com.paintplanner.app.databinding.FragmentBookingDetailsBinding;
import com.paintplanner.app.utils.BaseFragment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BookingDetailsFragment extends BaseFragment<FragmentBookingDetailsBinding> {

    private String customerName = "Customer";

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setSharedElementEnterTransition(TransitionInflater.from(requireContext()).inflateTransition(android.R.transition.move));
    }

    @Override
    protected FragmentBookingDetailsBinding inflateBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentBookingDetailsBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        // Get data from arguments
        if (getArguments() != null) {
            String id = getArguments().getString("booking_id", "#BK-0000");
            if (id.startsWith("#ENQ")) {
                binding.tvHeaderTitle.setText("Enquiry Details");
            } else {
                binding.tvHeaderTitle.setText("Booking Details");
            }
            
            binding.tvDetailId.setText(id);
            
            String painting = getArguments().getString("booking_painting", "");
            String renovation = getArguments().getString("booking_renovation", "");
            String defaultTitle = getArguments().getString("booking_title", "Service Title");
            
            // Set header title based on services
            if (painting != null && !painting.isEmpty()) {
                binding.tvDetailTitle.setText(painting);
            } else if (renovation != null && !renovation.isEmpty()) {
                binding.tvDetailTitle.setText(renovation);
            } else {
                binding.tvDetailTitle.setText(defaultTitle);
            }
            
            binding.tvDetailStatus.setText(getArguments().getString("booking_status", "Status"));
            
            // Dynamic status color & stroke outline to match design
            String status = getArguments().getString("booking_status", "").toLowerCase();
            int density = (int) requireContext().getResources().getDisplayMetrics().density;
            int strokeWidth = Math.max(1, (int)(1.5f * density));
            
            android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
            gd.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
            gd.setCornerRadius(100 * density);
            
            int bgColor;
            int strokeColor;
            
            if (status.contains("complete") || status.contains("done") || status.contains("finish") || status.contains("success")) {
                bgColor = android.graphics.Color.parseColor("#F0F9FF");
                strokeColor = android.graphics.Color.parseColor("#0284C7");
            } else if (status.contains("cancel") || status.contains("reject")) {
                bgColor = android.graphics.Color.parseColor("#FEE2E2");
                strokeColor = android.graphics.Color.parseColor("#EF4444");
            } else {
                bgColor = android.graphics.Color.parseColor("#E0F2FE");
                strokeColor = android.graphics.Color.parseColor("#0369A1");
            }
            
            gd.setColor(bgColor);
            gd.setStroke(strokeWidth, strokeColor);
            binding.tvDetailStatus.setBackground(gd);
            binding.tvDetailStatus.setTextColor(strokeColor);
            
            // Priority: schedule_date + time, then booking_date, then "N/A"
            String rawDate = getArguments().getString("booking_date", "");
            String displayDate = (rawDate == null || rawDate.isEmpty() || rawDate.equalsIgnoreCase("Recent")) 
                ? "Not Scheduled" 
                : rawDate;
            binding.tvDetailDate.setText(displayDate);

            binding.tvDetailAddress.setText(getArguments().getString("booking_address", "INDU GRACIA, Pune"));
            
            // Show Painting Services
            if (painting != null && !painting.isEmpty()) {
                binding.tvDetailPainting.setText(painting);
                binding.layoutDetailPainting.setVisibility(View.VISIBLE);
                binding.dividerPainting.setVisibility(View.VISIBLE);
            }

            // Show Renovation Services
            if (renovation != null && !renovation.isEmpty()) {
                binding.tvDetailRenovation.setText(renovation);
                binding.layoutDetailRenovation.setVisibility(View.VISIBLE);
                binding.dividerRenovation.setVisibility(View.VISIBLE);
            }

            // Show BHK and Carpet Area
            String bhk = getArguments().getString("booking_bhk", "");
            String area = getArguments().getString("booking_area", "");
            if ((bhk != null && !bhk.isEmpty()) || (area != null && !area.isEmpty())) {
                String extraInfo = (bhk != null ? bhk : "") + 
                                  ((bhk != null && area != null && !area.isEmpty()) ? ", " : "") + 
                                  (area != null && !area.isEmpty() ? area + " sqft" : "");
                binding.tvDetailExtra.setText(extraInfo);
                binding.layoutExtraInfo.setVisibility(View.VISIBLE);
                binding.dividerExtra.setVisibility(View.VISIBLE);
            } else {
                binding.layoutExtraInfo.setVisibility(View.GONE);
                binding.dividerExtra.setVisibility(View.GONE);
            }

            // Enquiry Detail: only show the View Quotation PDF button when quotation is done/uploaded on server
            if (id != null && id.contains("ENQ")) {
                binding.btnViewQuotation.setVisibility(View.GONE); // hide by default
                final String enquiryIdFinal = id;
                checkQuotationAvailability(enquiryIdFinal);

                // Fetch full details for additional info like rooms list
                fetchFullDetails(id.replaceAll("[^0-9]", ""));
            }
        }

        binding.btnSupport.setOnClickListener(v -> {
            show(getContext(), "Connecting to support...");
        });

        binding.btnMiniMap.setOnClickListener(v -> {
            String address = binding.tvDetailAddress.getText().toString();
            String lat = getArguments() != null ? getArguments().getString("latitude") : null;
            String lng = getArguments() != null ? getArguments().getString("longitude") : null;

            try {
                String mapUri;
                if (lat != null && !lat.isEmpty() && lng != null && !lng.isEmpty()) {
                    // Geo URI with labeled pin at exact coordinates
                    String label = android.net.Uri.encode(binding.tvDetailTitle.getText().toString() + " (" + lat + ", " + lng + ")");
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
    }

    /**
     * Silently check the server on page load — does a quotation PDF exist for this enquiry?
     * If YES → show "View Quotation PDF" button (regardless of job status).
     * If NO  → keep button hidden.
     */
    private void checkQuotationAvailability(String enquiryId) {
        if (!isAdded() || binding == null) return;

        String numericId = enquiryId.replaceAll("[^0-9]", "");

        ApiClient.getApiService()
            .getQuotationPdfStatus(numericId)
            .enqueue(new Callback<QuotationPdfResponse>() {
                @Override
                public void onResponse(@NonNull Call<QuotationPdfResponse> call,
                                       @NonNull Response<QuotationPdfResponse> response) {
                    if (!isAdded() || binding == null) return;

                    if (response.isSuccessful() && response.body() != null
                            && response.body().isSuccess()
                            && response.body().isFound()
                            && response.body().getData() != null
                            && response.body().getData().pdfUrl != null
                            && !response.body().getData().pdfUrl.isEmpty()) {

                        // Admin has sent the quotation — show the button
                        binding.btnViewQuotation.setVisibility(View.VISIBLE);
                        binding.btnViewQuotation.setText("View Quotation PDF");
                        binding.btnViewQuotation.setOnClickListener(v -> fetchAndOpenQuotationPdf(enquiryId));
                    }
                    // If not found: button stays hidden (already set to GONE above)
                }

                @Override
                public void onFailure(@NonNull Call<QuotationPdfResponse> call, @NonNull Throwable t) {
                    // Network error: keep button hidden silently — no toast spam on load
                    android.util.Log.d("BookingDetails", "Quotation availability check failed: " + t.getMessage());
                }
            });
    }

    /**
     * Fetch the admin-uploaded PDF status from the server.
     * If found, download it to cache and open in PdfViewerFragment (read-only).
     * If not found, show a friendly "not ready yet" message.
     */
    private void fetchAndOpenQuotationPdf(String enquiryId) {
        if (!isAdded() || binding == null) return;
        generateAndOpenPdfOnFly(enquiryId);
    }

    /**
     * Fallback mechanism to generate and view the quotation PDF dynamically on the fly
     * using the database measurements/rates (similar to how the partner views it).
     */
    private void generateAndOpenPdfOnFly(String enquiryId) {
        if (!isAdded() || binding == null) return;

        Bundle args = new Bundle();
        args.putString("enquiryId", enquiryId);
        args.putString("customerName", customerName);
        args.putBoolean("isCustomer", true);
        args.putBoolean("autoGeneratePdf", true);
        args.putBoolean("isFromJobDetails", false);

        Navigation.findNavController(binding.getRoot())
                .navigate(R.id.action_bookingDetails_to_fullQuotation, args);
    }

    /**
     * Download the PDF from the given URL into the app's cache directory,
     * then navigate to PdfViewerFragment in read-only (customer) mode.
     */
    private void downloadAndOpenPdf(String pdfUrl, String enquiryId) {
        if (!isAdded() || binding == null) return;

        binding.btnViewQuotation.setEnabled(false);
        binding.btnViewQuotation.setText("Downloading PDF...");

        new Thread(() -> {
            try {
                File cacheDir = requireContext().getCacheDir();
                File pdfFile = new File(cacheDir, "quotation_" + enquiryId + ".pdf");

                URL url = new URL(pdfUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(30000);
                connection.connect();

                if (connection.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    InputStream inputStream = connection.getInputStream();
                    FileOutputStream outputStream = new FileOutputStream(pdfFile);
                    byte[] buffer = new byte[4096];
                    int bytesRead;
                    while ((bytesRead = inputStream.read(buffer)) != -1) {
                        outputStream.write(buffer, 0, bytesRead);
                    }
                    outputStream.close();
                    inputStream.close();
                    connection.disconnect();

                    // Navigate on the main thread
                    requireActivity().runOnUiThread(() -> {
                        if (!isAdded() || binding == null) return;
                        binding.btnViewQuotation.setEnabled(true);
                        binding.btnViewQuotation.setText("View Quotation PDF");

                        Bundle args = new Bundle();
                        args.putString("pdfPath", pdfFile.getAbsolutePath());
                        args.putString("enquiryId", enquiryId);
                        args.putBoolean("isCustomer", true);
                        Navigation.findNavController(binding.getRoot())
                                .navigate(R.id.action_bookingDetails_to_pdfViewer, args);
                    });
                } else {
                    final int httpCode = connection.getResponseCode();
                    connection.disconnect();
                    requireActivity().runOnUiThread(() -> {
                        if (!isAdded() || binding == null) return;
                        binding.btnViewQuotation.setEnabled(true);
                        binding.btnViewQuotation.setText("View Quotation PDF");
                        show(getContext(), "Failed to download quotation (HTTP " + httpCode + ")");
                    });
                }
            } catch (Exception e) {
                android.util.Log.e("BookingDetails", "PDF download error", e);
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        if (!isAdded() || binding == null) return;
                        binding.btnViewQuotation.setEnabled(true);
                        binding.btnViewQuotation.setText("View Quotation PDF");
                        show(getContext(), "Download failed: " + e.getMessage());
                    });
                }
            }
        }).start();
    }

    private void fetchFullDetails(String enquiryId) {
        com.paintplanner.app.data.remote.ApiClient.getApiService()
            .getJobFullDetails(enquiryId)
            .enqueue(new retrofit2.Callback<com.paintplanner.app.data.model.JobDetailsResponse>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<com.paintplanner.app.data.model.JobDetailsResponse> call, @NonNull retrofit2.Response<com.paintplanner.app.data.model.JobDetailsResponse> response) {
                    if (isAdded() && binding != null && response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                        com.paintplanner.app.data.model.JobDetailsResponse.JobData data = response.body().getData();
                        if (data != null) {
                            if (data.customerName != null && !data.customerName.isEmpty()) {
                                customerName = data.customerName;
                            }
                            if (getArguments() != null) {
                                getArguments().putString("latitude", data.latitude);
                                getArguments().putString("longitude", data.longitude);
                            }

                            if (data.rooms != null && !data.rooms.isEmpty()) {
                                StringBuilder sb = new StringBuilder();
                                for (int i = 0; i < data.rooms.size(); i++) {
                                    sb.append(data.rooms.get(i));
                                    if (i < data.rooms.size() - 1) sb.append(", ");
                                }
                                binding.tvDetailExtra.setText(data.bhkType + " (" + sb.toString() + ")");
                            }
                        }
                    }
                }

                @Override
                public void onFailure(@NonNull retrofit2.Call<com.paintplanner.app.data.model.JobDetailsResponse> call, @NonNull Throwable t) {
                }
            });
    }
}
