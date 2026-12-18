package com.kakum.lodge.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * A guest's booking, as the client sends it. The cabin is in the URI. Rules that need today's date
 * or both dates are checked by the service.
 *
 * @param checkIn the first night
 * @param checkOut the day the guest leaves
 * @param guests how many people stay
 * @param guestName the guest making the booking, at most {@value #NAME_MAX_LENGTH} characters
 * @param phone how to reach that guest: digits and spaces, optionally after a leading {@code +}
 */
public record GuestBookingRequest(
    @NotNull LocalDate checkIn,
    @NotNull LocalDate checkOut,
    @NotNull @Min(1) Integer guests,
    @NotBlank @Size(min = 1, max = GuestBookingRequest.NAME_MAX_LENGTH) String guestName,
    @NotBlank @Pattern(regexp = GuestBookingRequest.PHONE_PATTERN, message = PHONE_RULE)
        String phone) {

  /** The longest guest name accepted. */
  public static final int NAME_MAX_LENGTH = 100;

  /** An optional {@code +}, then 7 to 20 digits or spaces: local and international numbers. */
  public static final String PHONE_PATTERN = "^\\+?[0-9 ]{7,20}$";

  private static final String PHONE_RULE = "must be 7 to 20 digits or spaces, optionally after '+'";
}
