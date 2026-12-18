package com.kakum.lodge.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * A front-desk booking, as the client sends it.
 *
 * @param cabinId the cabin to book
 * @param checkIn the first night
 * @param checkOut the day the guest leaves
 * @param guests how many people stay
 * @param guestName the guest who made the booking
 * @param phone how to reach that guest
 */
public record BookingRequest(
    @NotNull Long cabinId,
    @NotNull LocalDate checkIn,
    @NotNull LocalDate checkOut,
    @Min(1) int guests,
    @NotBlank String guestName,
    @NotBlank String phone) {}
