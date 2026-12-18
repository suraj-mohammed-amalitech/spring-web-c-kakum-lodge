package com.kakum.lodge.model;

import java.time.LocalDate;

/**
 * The nights of a stay. The guest is charged for each night from check-in up to, but not including,
 * check-out, so another guest may arrive on the check-out day.
 *
 * @param checkIn the first night
 * @param checkOut the day the guest leaves
 */
public record Stay(LocalDate checkIn, LocalDate checkOut) {

  /** Returns true if this stay and {@code other} share at least one night. */
  public boolean overlaps(Stay other) {
    return checkIn.isBefore(other.checkOut) && other.checkIn.isBefore(checkOut);
  }
}
