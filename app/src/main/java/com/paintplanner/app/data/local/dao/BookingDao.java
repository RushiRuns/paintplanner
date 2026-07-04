package com.paintplanner.app.data.local.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.paintplanner.app.data.local.entity.Booking;

import java.util.List;

@Dao
public interface BookingDao {
    @Insert
    void insert(Booking booking);

    @Query("SELECT * FROM enquiry ORDER BY timestamp DESC")
    List<Booking> getAllBookings();

    @Query("SELECT * FROM enquiry WHERE userEmail = :email ORDER BY timestamp DESC")
    List<Booking> getBookingsByUser(String email);
}
