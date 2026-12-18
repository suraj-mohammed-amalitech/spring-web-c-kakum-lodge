package com.kakum.lodge.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.kakum.lodge.model.Booking;
import java.time.LocalDate;

/**
 * A booking with its agreed price.
 *
 * @param id the booking's id
 * @param cabinId the cabin booked
 * @param checkIn the first night
 * @param checkOut the day the guest leaves
 * @param guests how many people stay
 * @param guestName the guest who made the booking
 * @param phone how to reach that guest
 * @param price the agreed price; left out where none was agreed, such as for a booking the front
 *     desk made
 */
public record GuestBookingResponse(
    Long id,
    Long cabinId,
    LocalDate checkIn,
    LocalDate checkOut,
    int guests,
    String guestName,
    String phone,
    @JsonInclude(JsonInclude.Include.NON_NULL) PriceResponse price) {

  /** Returns the response for a booking. */
  public static GuestBookingResponse from(Booking booking) {
    return new GuestBookingResponse(
        booking.id(),
        booking.cabinId(),
        booking.stay().checkIn(),
        booking.stay().checkOut(),
        booking.party().guests(),
        booking.party().guestName(),
        booking.party().phone(),
        booking.price() == null ? null : PriceResponse.from(booking.price()));
  }
}
