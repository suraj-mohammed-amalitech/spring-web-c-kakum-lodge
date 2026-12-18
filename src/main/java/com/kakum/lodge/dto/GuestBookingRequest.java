package com.kakum.lodge.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * A guest's booking, as the client sends it. The cabin is in the URI. Rules that need today's date
 * or both dates are checked by the service.
 *
 * @param checkIn the first night
 * @param checkOut the day the guest leaves
 * @param guests how many people stay
 * @param guestName the guest making the booking
 * @param phone how to reach that guest
 */
public record GuestBookingRequest(
    @NotNull LocalDate checkIn,
    @NotNull LocalDate checkOut,
    @NotNull @Min(1) Integer guests,
    @NotBlank String guestName,
    @NotBlank String phone) {}
