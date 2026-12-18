package com.kakum.lodge.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * The price of a stay, as one line per rate charged. It is stored with the booking, so a later
 * change of rates does not change what the guest agreed to pay.
 *
 * @param lines the runs of nights that make up the stay, in date order
 */
public record Price(List<PriceLine> lines) {

  /** Copies the lines, so the price cannot change after it is made. */
  public Price {
    lines = List.copyOf(lines);
  }

  /** Returns the price of the whole stay. */
  public BigDecimal total() {
    return lines.stream().map(PriceLine::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
  }
}
