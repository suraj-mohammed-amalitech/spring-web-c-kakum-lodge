package com.kakum.lodge.pricing;

import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.model.Price;
import com.kakum.lodge.model.Stay;

/**
 * Decides what a stay costs. Seasonal pricing is a new implementation of this interface that
 * returns one price line for each season the stay touches.
 */
public interface PricingPolicy {

  /** Returns the price of {@code stay} in {@code cabin}. */
  Price priceFor(Cabin cabin, Stay stay);
}
