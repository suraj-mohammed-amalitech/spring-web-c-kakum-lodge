package com.kakum.lodge.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.kakum.lodge.model.Booking;
import java.time.LocalDate;

/**
 * A booking, as every endpoint that returns one sends it: the front desk's, guest booking and the
 * history. A booking made by the front desk has no agreed price, so its response is exactly what it
 * was before guest booking existed.
 *
 * @param id the booking's id
 * @param cabinId the cabin booked
 * @param checkIn the first night
 * @param checkOut the day the guest leaves
 * @param guests how many people stay
 * @param guestName the guest who made the booking
 * @param phone how to reach that guest
 * @param price the price agreed when a guest booked; left out when none was agreed
 */
public record BookingResponse(
    Long id,
    Long cabinId,
    LocalDate checkIn,
    LocalDate checkOut,
    int guests,
    String guestName,
    String phone,
    @JsonInclude(JsonInclude.Include.NON_NULL) PriceResponse price) {

  /** Returns the response for a booking. */
  public static BookingResponse from(Booking booking) {
    return new BookingResponse(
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
