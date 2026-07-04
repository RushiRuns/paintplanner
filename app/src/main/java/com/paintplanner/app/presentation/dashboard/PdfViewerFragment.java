package com.paintplanner.app.presentation.dashboard;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.paintplanner.app.R;
import com.paintplanner.app.data.model.AuthResponse;
import com.paintplanner.app.data.remote.RetrofitBuilder;
import com.paintplanner.app.databinding.FragmentPdfViewerBinding;
import com.paintplanner.app.databinding.ItemPdfPageBinding;
import com.paintplanner.app.utils.BaseFragment;
import static com.paintplanner.app.utils.ToastUtils.show;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PdfViewerFragment extends BaseFragment<FragmentPdfViewerBinding> {

    private String pdfPath;
    private String enquiryId;
    private String customerPhone;
    private PdfRenderer pdfRenderer;
    private ParcelFileDescriptor parcelFileDescriptor;
    private boolean isFromJobDetails = false;
    private boolean isUpdate = false;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            pdfPath = getArguments().getString("pdfPath");
            enquiryId = getArguments().getString("enquiryId");
            customerPhone = getArguments().getString("customerPhone");
            isFromJobDetails = getArguments().getBoolean("isFromJobDetails", false);
            isUpdate = getArguments().getBoolean("isUpdate", false);
        }
    }

    @Override
    protected FragmentPdfViewerBinding inflateBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentPdfViewerBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.btnShare.setOnClickListener(v -> sharePdf());
        
        boolean isCustomer = getArguments() != null && getArguments().getBoolean("isCustomer", false);
        boolean shouldAutoShare = getArguments() != null && getArguments().getBoolean("shouldAutoShare", false);
        boolean isQuickQuotation = getArguments() != null && getArguments().getBoolean("isQuickQuotation", false);
        
        if (isCustomer || isFromJobDetails) {
            // Customer side or viewing from Job Details: Hide send/submit button at the bottom
            binding.btnSendQuotation.setVisibility(View.GONE);
            if (isCustomer) {
                binding.btnShare.setVisibility(View.GONE);
            }
            
            // Adjust RecyclerView to fill the entire bottom space
            androidx.constraintlayout.widget.ConstraintSet constraintSet = new androidx.constraintlayout.widget.ConstraintSet();
            constraintSet.clone(binding.getRoot());
            constraintSet.connect(R.id.rv_pdf_pages, androidx.constraintlayout.widget.ConstraintSet.BOTTOM, androidx.constraintlayout.widget.ConstraintSet.PARENT_ID, androidx.constraintlayout.widget.ConstraintSet.BOTTOM);
            constraintSet.applyTo(binding.getRoot());

            if (isCustomer) {
                androidx.activity.OnBackPressedCallback callback = new androidx.activity.OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        boolean popped = Navigation.findNavController(requireView()).popBackStack(R.id.bookingDetailsFragment, false);
                        if (!popped) {
                            Navigation.findNavController(requireView()).popBackStack();
                        }
                    }
                };
                requireActivity().getOnBackPressedDispatcher().addCallback(this, callback);

                binding.btnBack.setOnClickListener(v -> callback.handleOnBackPressed());
            }
        } else if (isQuickQuotation) {
            // Point 3: Send quotation directly via WhatsApp for Selected Services/Renovation
            binding.btnSendQuotation.setText("Send Quotation");
            binding.btnSendQuotation.setOnClickListener(v -> {
                sendQuotationToWhatsApp();
            });
        } else {
            binding.btnSendQuotation.setOnClickListener(v -> {
                sendQuotationToWhatsApp();
            });
        }

        if (pdfPath != null) {
            displayPdf(shouldAutoShare);
        }
    }

    private void displayPdf(boolean shouldAutoShare) {
        binding.layoutLoading.setVisibility(View.VISIBLE);
        new Thread(() -> {
            try {
                File file = new File(pdfPath);
                parcelFileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
                pdfRenderer = new PdfRenderer(parcelFileDescriptor);

                List<Bitmap> pages = new ArrayList<>();
                for (int i = 0; i < pdfRenderer.getPageCount(); i++) {
                    PdfRenderer.Page page = pdfRenderer.openPage(i);
                    Bitmap bitmap = Bitmap.createBitmap(page.getWidth() * 2, page.getHeight() * 2, Bitmap.Config.ARGB_8888);
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    pages.add(bitmap);
                    page.close();
                }

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        binding.layoutLoading.setVisibility(View.GONE);
                        binding.rvPdfPages.setLayoutManager(new LinearLayoutManager(getContext()));
                        binding.rvPdfPages.setAdapter(new PdfPageAdapter(pages));
                        
                        if (shouldAutoShare) {
                            sendQuotationToWhatsApp();
                        }
                    });
                }

            } catch (IOException e) {
                e.printStackTrace();
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> binding.layoutLoading.setVisibility(View.GONE));
                }
            }
        }).start();
    }

    private void sharePdf() {
        if (pdfPath == null) return;
        File file = new File(pdfPath);
        Uri uri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".fileprovider", file);
        
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("application/pdf");
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(intent, "Share Quotation"));
    }

    private void sendQuotationToWhatsApp() {
        if (pdfPath == null) {
            show(getContext(), "PDF not found");
            return;
        }
        
        // Before sharing, always upload the PDF to server so customer side also gets updated
        // This ensures the "View Quotation PDF" button appears on the customer's enquiry card
        uploadPdfToServer(this::performWhatsAppShare);
    }

    private void performWhatsAppShare() {
        File file = new File(pdfPath);
        Uri uri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".fileprovider", file);

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("application/pdf");
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        // Direct WhatsApp sharing if phone number is available
        if (customerPhone != null && !customerPhone.isEmpty() && !customerPhone.equalsIgnoreCase("Not provided")) {
            String formattedPhone = customerPhone.replaceAll("[^0-9]", "");
            if (formattedPhone.length() == 10) {
                formattedPhone = "91" + formattedPhone;
            }
            
            try {
                // Using the specific WhatsApp JID for direct sharing
                intent.setPackage("com.whatsapp");
                intent.putExtra("jid", formattedPhone + "@s.whatsapp.net");
                intent.putExtra(Intent.EXTRA_TEXT, "Hello, here is your quotation from Paint Planner.");
                startActivity(intent);
                handlePostShareNavigation();
                return;
            } catch (Exception e) {
                // Fallback to accessibility-friendly WhatsApp Business or Intent chooser
                try {
                    intent.setPackage("com.whatsapp.w4b");
                    intent.putExtra("jid", formattedPhone + "@s.whatsapp.net");
                    startActivity(intent);
                    handlePostShareNavigation();
                    return;
                } catch (Exception e2) {
                    intent.setPackage(null);
                }
            }
        }

        try {
            startActivity(Intent.createChooser(intent, "Send Quotation"));
            handlePostShareNavigation();
        } catch (android.content.ActivityNotFoundException ex) {
            show(getContext(), "No app found to share PDF");
        }
    }

    private void handlePostShareNavigation() {
        if (isUpdate) {
            // Update Quotation mode: just navigate back, don't change lead status
            navigateToMyJobs();
            return;
        }
        boolean isQuickQuotation = getArguments() != null && getArguments().getBoolean("isQuickQuotation", false);
        if (isQuickQuotation) {
            // Point 2: Move renovation enquiry to My Jobs with status 'pending'
            updateStatusToJob();
        } else {
            updateStatusToJob();
        }
    }

    private void uploadPdfToServer(Runnable onComplete) {
        if (pdfPath == null || enquiryId == null || enquiryId.isEmpty()) {
            onComplete.run();
            return;
        }

        binding.btnSendQuotation.setEnabled(false);
        binding.btnSendQuotation.setText("Updating Customer View...");

        File file = new File(pdfPath);
        okhttp3.RequestBody requestFile = okhttp3.RequestBody.create(okhttp3.MediaType.parse("application/pdf"), file);
        okhttp3.MultipartBody.Part body = okhttp3.MultipartBody.Part.createFormData("pdf", file.getName(), requestFile);
        okhttp3.RequestBody enquiryIdPart = okhttp3.RequestBody.create(okhttp3.MediaType.parse("text/plain"), enquiryId.replaceAll("[^0-9]", ""));

        RetrofitBuilder.getRetrofitInstance().create(com.paintplanner.app.data.remote.ApiService.class)
                .uploadQuotationPdf(enquiryIdPart, body)
                .enqueue(new Callback<AuthResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                        if (isAdded()) {
                            binding.btnSendQuotation.setEnabled(true);
                            binding.btnSendQuotation.setText(getArguments() != null && getArguments().getBoolean("isCustomer", false) ? "Back to My Bookings" : "Send to Customer");
                            
                            if (response.isSuccessful() && response.body() != null) {
                                AuthResponse authResponse = response.body();
                                android.util.Log.d("PdfViewerFragment", "Upload response: " + authResponse.isSuccess() + " | message: " + authResponse.getMessage() + " | email_sent: " + authResponse.isEmailSent());
                                if (!authResponse.isSuccess()) {
                                    show(getContext(), "Upload Failed: " + authResponse.getMessage());
                                } else {
                                    // Show email delivery status from server (PHPMailer)
                                    if (authResponse.isEmailSent()) {
                                        show(getContext(), "✅ Quotation emailed to client successfully!");
                                    } else {
                                        String emailErr = authResponse.getEmailError();
                                        if (emailErr != null && !emailErr.isEmpty()) {
                                            show(getContext(), "⚠️ PDF saved, but email failed: " + emailErr);
                                        } else {
                                            show(getContext(), "Quotation saved to server.");
                                        }
                                    }
                                }
                            } else {
                                String errorBody = "";
                                try {
                                    if (response.errorBody() != null) {
                                        errorBody = response.errorBody().string();
                                    }
                                } catch (Exception e) {
                                    errorBody = "Error reading response body";
                                }
                                android.util.Log.e("PdfViewerFragment", "Upload HTTP error: " + response.code() + " - " + errorBody);
                                show(getContext(), "Server error: HTTP " + response.code());
                            }
                            onComplete.run();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                        if (isAdded()) {
                            binding.btnSendQuotation.setEnabled(true);
                            binding.btnSendQuotation.setText(getArguments() != null && getArguments().getBoolean("isCustomer", false) ? "Back to My Bookings" : "Send to Customer");
                            android.util.Log.e("PdfViewerFragment", "Upload connection failure", t);
                            show(getContext(), "Network error: " + t.getMessage());
                            onComplete.run(); // Continue even if upload fails so user can still share via WhatsApp
                        }
                    }
                });
    }

    private void updateStatusToJob() {
        if (enquiryId == null || enquiryId.isEmpty()) {
            // If no enquiryId, just navigate back as a fallback
            navigateToMyJobs();
            return;
        }

        binding.btnSendQuotation.setEnabled(false);
        binding.btnSendQuotation.setText("Updating Status...");
        
        boolean isQuickQuotation = getArguments() != null && getArguments().getBoolean("isQuickQuotation", false);
        String targetStatus = isQuickQuotation ? "pending" : "Inspection Completed";

        RetrofitBuilder.getRetrofitInstance().create(com.paintplanner.app.data.remote.ApiService.class)
            .updateEnquiryStatus(enquiryId, targetStatus)
            .enqueue(new Callback<AuthResponse>() {
                @Override
                public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                    if (isAdded()) {
                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            show(getContext(), "Quotation sent. enquiry moved to My Jobs.");
                            navigateToMyJobs();
                        } else {
                            // Even if status update fails, we might want to navigate back if the user shared it
                            navigateToMyJobs();
                        }
                    }
                }

                @Override
                public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                    if (isAdded()) {
                        navigateToMyJobs();
                    }
                }
            });
    }

    private void navigateToMyJobs() {
        if (isAdded()) {
            Navigation.findNavController(requireView()).navigate(R.id.myJobsFragment);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        try {
            if (pdfRenderer != null) pdfRenderer.close();
            if (parcelFileDescriptor != null) parcelFileDescriptor.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static class PdfPageAdapter extends RecyclerView.Adapter<PdfPageAdapter.ViewHolder> {
        private final List<Bitmap> pages;

        PdfPageAdapter(List<Bitmap> pages) {
            this.pages = pages;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(ItemPdfPageBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.binding.ivPage.setImageBitmap(pages.get(position));
        }

        @Override
        public int getItemCount() {
            return pages.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            ItemPdfPageBinding binding;
            ViewHolder(ItemPdfPageBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}