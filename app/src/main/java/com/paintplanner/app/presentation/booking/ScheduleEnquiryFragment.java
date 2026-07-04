package com.paintplanner.app.presentation.booking;

import android.app.DatePickerDialog;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import static com.paintplanner.app.utils.ToastUtils.show;

import androidx.annotation.NonNull;
import androidx.navigation.Navigation;

import com.paintplanner.app.R;
import com.paintplanner.app.databinding.FragmentScheduleEnquiryBinding;
import com.paintplanner.app.utils.BaseFragment;
import com.paintplanner.app.utils.ToastUtils;

import java.util.Calendar;
import java.util.Locale;

public class ScheduleEnquiryFragment extends BaseFragment<FragmentScheduleEnquiryBinding> {

    private Calendar selectedDateTime = Calendar.getInstance();
    private boolean isDateSelected = false;
    private boolean isTimeSelected = false;

    @Override
    protected FragmentScheduleEnquiryBinding inflateBinding(LayoutInflater inflater, ViewGroup container) {
        return FragmentScheduleEnquiryBinding.inflate(inflater, container, false);
    }

    @Override
    protected void initView() {
        binding.btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        binding.cardDate.setOnClickListener(v -> showDatePicker());
        binding.cardTime.setOnClickListener(v -> showTimePicker());

        binding.btnConfirmEnquiry.setOnClickListener(v -> {
            if (!isDateSelected || !isTimeSelected) {
                ToastUtils.show(getContext(), "Please select date and time");
                return;
            }

            saveEnquiryToServer();
        });
    }

    private void saveEnquiryToServer() {
        android.content.SharedPreferences prefs = requireContext().getSharedPreferences("TempBooking", android.content.Context.MODE_PRIVATE);
        com.paintplanner.app.utils.PreferenceManager pm = new com.paintplanner.app.utils.PreferenceManager(getContext());
        
        java.util.Map<String, String> params = new java.util.HashMap<>();
        params.put("user_email", pm.getUserEmail());
        params.put("bhk_type", prefs.getString("bhk_type", ""));
        params.put("carpet_area", prefs.getString("carpet_area", "0"));
        params.put("painting", prefs.getString("painting", ""));
        params.put("home_renovation", prefs.getString("home_renovation", ""));
        
        params.put("location_name", prefs.getString("location_name", ""));
        params.put("latitude", prefs.getString("latitude", "0"));
        params.put("longitude", prefs.getString("longitude", "0"));
        params.put("flat_no", prefs.getString("flat_no", ""));
        params.put("landmark", prefs.getString("landmark", ""));
        params.put("address_type", prefs.getString("address_type", ""));
        
        params.put("schedule_date", binding.tvSelectedDate.getText().toString());
        params.put("schedule_time", binding.tvSelectedTime.getText().toString());

        com.paintplanner.app.data.remote.ApiClient.getApiService().saveBooking(params)
            .enqueue(new retrofit2.Callback<okhttp3.ResponseBody>() {
                @Override
                public void onResponse(@NonNull retrofit2.Call<okhttp3.ResponseBody> call, @NonNull retrofit2.Response<okhttp3.ResponseBody> response) {
                    try {
                        String raw = "";
                        if (response.body() != null) {
                            raw = response.body().string();
                        } else if (response.errorBody() != null) {
                            raw = response.errorBody().string();
                        }

                        if (raw.toLowerCase().contains("\"success\"")) {
                            saveEnquiryLocallyInBackground();
                            prefs.edit().clear().apply();
                            show(getContext(), "Enquiry Scheduled Successfully");
                            Navigation.findNavController(binding.getRoot()).navigate(R.id.action_scheduleEnquiry_to_dashboard);
                        } else {
                            // Display the specific error message from the PHP script
                            show(getContext(), raw.isEmpty() ? "Empty response from server" : raw);
                        }
                    } catch (Exception e) {
                        show(getContext(), "Error processing response: " + e.getMessage());
                    }
                }

                @Override
                public void onFailure(@NonNull retrofit2.Call<okhttp3.ResponseBody> call, @NonNull Throwable t) {
                    show(getContext(), "Network Error: " + t.getMessage());
                }
            });
    }

    private void saveEnquiryLocallyInBackground() {
        android.content.SharedPreferences prefs = requireContext().getSharedPreferences("TempBooking", android.content.Context.MODE_PRIVATE);
        com.paintplanner.app.utils.PreferenceManager pm = new com.paintplanner.app.utils.PreferenceManager(requireContext());

        // Read values on Main Thread before they are cleared
        String email = pm.getUserEmail();
        String bhk = prefs.getString("bhk_type", "");
        String area = prefs.getString("carpet_area", "0");
        String services = prefs.getString("services", "");
        String painting = prefs.getString("painting", "");
        String renovation = prefs.getString("home_renovation", "");
        String locName = prefs.getString("location_name", "");
        String lat = prefs.getString("latitude", "0");
        String lng = prefs.getString("longitude", "0");
        String flat = prefs.getString("flat_no", "");
        String landmark = prefs.getString("landmark", "");
        String addrType = prefs.getString("address_type", "");
        String date = binding.tvSelectedDate.getText().toString();
        String time = binding.tvSelectedTime.getText().toString();

        new Thread(() -> {
            try {
                com.paintplanner.app.data.local.entity.Booking booking = new com.paintplanner.app.data.local.entity.Booking(
                        email, bhk, area, services, painting, renovation, locName, lat, lng, flat, landmark, addrType, date, time
                );
                com.paintplanner.app.data.local.AppDatabase.getDatabase(requireContext().getApplicationContext()).bookingDao().insert(booking);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(requireContext(), (view, year, month, dayOfMonth) -> {
            selectedDateTime.set(Calendar.YEAR, year);
            selectedDateTime.set(Calendar.MONTH, month);
            selectedDateTime.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            
            String dateStr = String.format(Locale.getDefault(), "%02d/%02d/%d", dayOfMonth, month + 1, year);
            binding.tvSelectedDate.setText(dateStr);
            isDateSelected = true;
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePickerDialog.show();
    }

    private void showTimePicker() {
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
                .setMinute(Calendar.getInstance().get(Calendar.MINUTE))
                .setTitleText("Select Visit Time")
                .setInputMode(MaterialTimePicker.INPUT_MODE_KEYBOARD)
                .build();

        picker.addOnPositiveButtonClickListener(v -> {
            int hourOfDay = picker.getHour();
            int minute = picker.getMinute();
            
            selectedDateTime.set(Calendar.HOUR_OF_DAY, hourOfDay);
            selectedDateTime.set(Calendar.MINUTE, minute);
            
            String amPm = hourOfDay >= 12 ? "PM" : "AM";
            int hour = hourOfDay > 12 ? hourOfDay - 12 : (hourOfDay == 0 ? 12 : hourOfDay);
            String timeStr = String.format(Locale.getDefault(), "%02d:%02d %s", hour, minute, amPm);
            
            binding.tvSelectedTime.setText(timeStr);
            isTimeSelected = true;
        });

        picker.show(getParentFragmentManager(), "MATERIAL_TIME_PICKER");
    }
}
