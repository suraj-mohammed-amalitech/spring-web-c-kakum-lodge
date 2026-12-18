package com.kakum.lodge.dto;

import com.kakum.lodge.model.Price;
import com.kakum.lodge.model.PriceLine;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * The price of a stay. Today every stay has one line; with seasonal pricing a stay that crosses
 * seasons has one line per season, and this shape does not change.
 *
 * @param total the price of the whole stay
 * @param lines the runs of nights that make it up, in date order
 */
public record PriceResponse(BigDecimal total, List<Line> lines) {

  /** Returns the response for a price. */
  public static PriceResponse from(Price price) {
    return new PriceResponse(price.total(), price.lines().stream().map(Line::from).toList());
  }

  /**
   * A run of nights charged at one rate.
   *
   * @param from the first night of the run
   * @param to the day after the last night of the run
   * @param nights how many nights the run has
   * @param nightlyRate the price of each night
   * @param subtotal the price of the run
   */
  public record Line(
      LocalDate from, LocalDate to, long nights, BigDecimal nightlyRate, BigDecimal subtotal) {

    static Line from(PriceLine line) {
      return new Line(line.from(), line.to(), line.nights(), line.nightlyRate(), line.subtotal());
    }
  }
}
