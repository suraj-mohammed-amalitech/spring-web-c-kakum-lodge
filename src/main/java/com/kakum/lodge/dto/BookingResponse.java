package com.kakum.lodge.dto;

import com.kakum.lodge.model.Booking;
import java.time.LocalDate;

/**
 * A booking, as {@code GET /api/bookings/{id}} and the other front-desk endpoints return it.
 *
 * @param id the booking's id
 * @param cabinId the cabin booked
 * @param checkIn the first night
 * @param checkOut the day the guest leaves
 * @param guests how many people stay
 * @param guestName the guest who made the booking
 * @param phone how to reach that guest
 */
public record BookingResponse(
    Long id,
    Long cabinId,
    LocalDate checkIn,
    LocalDate checkOut,
    int guests,
    String guestName,
    String phone) {

  /** Returns the response for a booking. */
  public static BookingResponse from(Booking booking) {
    return new BookingResponse(
        booking.id(),
        booking.cabinId(),
        booking.stay().checkIn(),
        booking.stay().checkOut(),
        booking.party().guests(),
        booking.party().guestName(),
        booking.party().phone());
  }
}
