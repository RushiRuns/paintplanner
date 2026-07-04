package com.paintplanner.app.data.remote;

import com.paintplanner.app.data.model.AuthResponse;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.FieldMap;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.POST;

public interface ApiService {
    @FormUrlEncoded
    @POST("login.php")
    Call<AuthResponse> login(@FieldMap Map<String, String> fields);

    @FormUrlEncoded
    @POST("register.php")
    Call<AuthResponse> register(@FieldMap Map<String, String> fields);

    @FormUrlEncoded
    @POST("register_phone.php")
    Call<AuthResponse> registerWithPhone(@FieldMap Map<String, String> fields);

    @FormUrlEncoded
    @POST("send_otp.php")
    Call<AuthResponse> sendOtp(@FieldMap Map<String, String> fields);

    @FormUrlEncoded
    @POST("verify_otp.php")
    Call<AuthResponse> verifyOtp(@FieldMap Map<String, String> fields);

    @FormUrlEncoded
    @POST("profile.php")
    Call<AuthResponse> getProfile(@FieldMap Map<String, String> fields);

    @FormUrlEncoded
    @POST("forgot_password.php")
    Call<AuthResponse> updatePassword(@FieldMap Map<String, String> fields);

    @FormUrlEncoded
    @POST("update_profile.php")
    Call<okhttp3.ResponseBody> updateProfile(@FieldMap Map<String, String> fields);

    @FormUrlEncoded
    @POST("get_enquiries.php")
    Call<com.paintplanner.app.data.model.BookingResponse> getBookings(@FieldMap Map<String, String> fields);

    @FormUrlEncoded
    @POST("get_cancelled_leads.php")
    Call<com.paintplanner.app.data.model.BookingResponse> getCancelledLeads(@FieldMap Map<String, String> fields);

    @FormUrlEncoded
    @POST("get_cancelled_jobs.php")
    Call<com.paintplanner.app.data.model.BookingResponse> getCancelledJobs(@FieldMap Map<String, String> fields);

    @FormUrlEncoded
    @POST("saved_bookings.php")
    Call<okhttp3.ResponseBody> saveBooking(@FieldMap Map<String, String> fields);

    @retrofit2.http.GET("get_room_configuration.php")
    Call<com.paintplanner.app.data.model.RoomConfigResponse> getRoomConfiguration(@retrofit2.http.Query("bhk_type") String bhkType);

    @retrofit2.http.GET("get_paint_rates.php")
    Call<com.paintplanner.app.data.model.PaintRateResponse> getPaintRates(@retrofit2.http.Query("category") String category);

    @POST("save_room_details.php")
    Call<com.paintplanner.app.data.model.AuthResponse> saveRoomDetails(@retrofit2.http.Body com.paintplanner.app.data.model.RoomDetailsRequest request);

    @retrofit2.http.GET("get_room_details.php")
    Call<com.paintplanner.app.data.model.RoomDetailsResponse> getRoomDetails(
            @retrofit2.http.Query("enquiry_id") String enquiryId,
            @retrofit2.http.Query("room_name") String roomName
    );

    @retrofit2.http.GET("get_completed_rooms.php")
    Call<com.paintplanner.app.data.model.CompletedRoomsResponse> getCompletedRooms(
            @retrofit2.http.Query("enquiry_id") String enquiryId
    );

    @POST("save_painting_addons.php")
    Call<com.paintplanner.app.data.model.AuthResponse> savePaintingAddons(@retrofit2.http.Body Map<String, Object> request);

    @retrofit2.http.GET("get_full_quotation.php")
    Call<com.paintplanner.app.data.model.QuotationResponse> getFullQuotation(
            @retrofit2.http.Query("enquiry_id") String enquiryId
    );

    @POST("sync_room_configuration.php")
    Call<com.paintplanner.app.data.model.AuthResponse> syncRoomConfiguration(@retrofit2.http.Body Map<String, Object> request);

    @retrofit2.http.GET("get_job_full_details.php")
    Call<com.paintplanner.app.data.model.JobDetailsResponse> getJobFullDetails(
            @retrofit2.http.Query("enquiry_id") String enquiryId
    );

    @POST("save_inspection_form.php")
    Call<com.paintplanner.app.data.model.AuthResponse> saveInspectionForm(@retrofit2.http.Body com.paintplanner.app.data.model.InspectionQuestionnaireRequest request);

    @retrofit2.http.Multipart
    @POST("upload_inspection_image.php")
    Call<com.paintplanner.app.data.model.AuthResponse> uploadInspectionImage(
            @retrofit2.http.Part("enquiry_id") okhttp3.RequestBody enquiryId,
            @retrofit2.http.Part("image_type") okhttp3.RequestBody imageType,
            @retrofit2.http.Part okhttp3.MultipartBody.Part image
    );

    @retrofit2.http.Multipart
    @POST("upload_quotation_image.php")
    Call<com.paintplanner.app.data.model.AuthResponse> uploadQuotationImage(
            @retrofit2.http.Part("enquiry_id") okhttp3.RequestBody enquiryId,
            @retrofit2.http.Part("image_type") okhttp3.RequestBody imageType,
            @retrofit2.http.Part okhttp3.MultipartBody.Part image
    );
    @retrofit2.http.Multipart
    @POST("upload_quotation_pdf.php")
    Call<com.paintplanner.app.data.model.AuthResponse> uploadQuotationPdf(
            @retrofit2.http.Part("enquiry_id") okhttp3.RequestBody enquiryId,
            @retrofit2.http.Part okhttp3.MultipartBody.Part pdf
    );

    @retrofit2.http.GET("get_inspection_images.php")
    Call<com.paintplanner.app.data.model.InspectionImagesResponse> getInspectionImages(
            @retrofit2.http.Query("enquiry_id") String enquiryId
    );

    @retrofit2.http.FormUrlEncoded
    @retrofit2.http.POST("delete_room_details.php")
    Call<com.paintplanner.app.data.model.AuthResponse> deleteRoomDetails(
            @retrofit2.http.Field("enquiry_id") String enquiryId,
            @retrofit2.http.Field("room_name") String roomName
    );

    @retrofit2.http.FormUrlEncoded
    @retrofit2.http.POST("update_enquiry_status.php")
    Call<com.paintplanner.app.data.model.AuthResponse> updateEnquiryStatus(
            @retrofit2.http.Field("enquiry_id") String enquiryId,
            @retrofit2.http.Field("status") String status
    );

    @retrofit2.http.FormUrlEncoded
    @retrofit2.http.POST("toggle_favourite.php")
    Call<com.paintplanner.app.data.model.AuthResponse> toggleFavourite(
            @retrofit2.http.Field("enquiry_id") String enquiryId,
            @retrofit2.http.Field("is_favourite") int isFavourite
    );

    @retrofit2.http.GET("get_material_prices.php")
    Call<Map<String, Object>> getMaterialPrices();

    @retrofit2.http.GET("get_interior_paints.php")
    Call<com.paintplanner.app.data.model.PaintRateResponse> getInteriorPaints();

    @retrofit2.http.GET("get_exterior_paints.php")
    Call<com.paintplanner.app.data.model.PaintRateResponse> getExteriorPaints();

    @retrofit2.http.GET("get_grill_painting.php")
    Call<com.paintplanner.app.data.model.PaintRateResponse> getGrillPaints();

    @POST("home_renovation_services.php")
    Call<AuthResponse> saveHomeRenovation(@Body Map<String, Object> request);

    @retrofit2.http.GET("get_home_renovation_details.php")
    Call<Map<String, Object>> getHomeRenovationDetails(@retrofit2.http.Query("enquiry_id") String enquiryId);

    @retrofit2.http.GET("get_painting_addons.php")
    Call<Map<String, Object>> getPaintingAddons(@retrofit2.http.Query("enquiry_id") String enquiryId);

    @retrofit2.http.GET("check_pdf_status.php")
    Call<com.paintplanner.app.data.model.QuotationPdfResponse> getQuotationPdfStatus(
            @retrofit2.http.Query("enquiry_id") String enquiryId
    );

    @retrofit2.http.GET("get_offers.php")
    Call<java.util.List<com.paintplanner.app.data.model.OfferItem>> getOffers();

    @retrofit2.http.GET("get_notifications.php")
    Call<com.paintplanner.app.data.model.NotificationResponse> getNotifications(@retrofit2.http.Query("email") String email);
}
