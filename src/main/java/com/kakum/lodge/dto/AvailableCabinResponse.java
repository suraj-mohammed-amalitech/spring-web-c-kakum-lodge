package com.kakum.lodge.dto;

import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.model.Price;

/**
 * A cabin that is free for the stay asked about.
 *
 * @param cabinId the cabin's id, to book it with
 * @param name what the lodge calls the cabin
 * @param sleeps how many people it sleeps
 * @param price what the stay would cost in this cabin
 */
public record AvailableCabinResponse(Long cabinId, String name, int sleeps, PriceResponse price) {

  /** Returns the response for a free cabin and the price of the stay in it. */
  public static AvailableCabinResponse from(Cabin cabin, Price price) {
    return new AvailableCabinResponse(
        cabin.id(), cabin.name(), cabin.sleeps(), PriceResponse.from(price));
  }
}
