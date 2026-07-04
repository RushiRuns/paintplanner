package com.paintplanner.app.data.model;

import com.paintplanner.app.presentation.dashboard.BookingAdapter;
import java.util.List;

public class BookingResponse {
    private String status;
    private String message;
    private List<BookingAdapter.BookingItem> bookings;

    public boolean isSuccess() {
        return "success".equalsIgnoreCase(status);
    }

    public String getMessage() { return message; }
    public List<BookingAdapter.BookingItem> getBookings() { return bookings; }
}
