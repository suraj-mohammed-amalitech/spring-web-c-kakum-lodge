package com.kakum.lodge.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * A run of nights charged at one rate.
 *
 * @param from the first night of the run
 * @param to the day after the last night of the run
 * @param nightlyRate the price of each night in the run
 */
public record PriceLine(LocalDate from, LocalDate to, BigDecimal nightlyRate) {

  /** Returns the number of nights in the run. */
  public long nights() {
    return ChronoUnit.DAYS.between(from, to);
  }

  /** Returns the price of the whole run. */
  public BigDecimal subtotal() {
    return nightlyRate.multiply(BigDecimal.valueOf(nights()));
  }
}
