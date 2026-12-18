package com.kakum.lodge.dto;

import com.kakum.lodge.model.Cabin;
import java.math.BigDecimal;

/**
 * A cabin, as the API returns it.
 *
 * @param id the cabin's id
 * @param name what the lodge calls the cabin
 * @param sleeps how many people it sleeps
 * @param nightlyRate the standard price of one night
 */
public record CabinResponse(Long id, String name, int sleeps, BigDecimal nightlyRate) {

  /** Returns the response for a cabin. */
  public static CabinResponse from(Cabin cabin) {
    return new CabinResponse(cabin.id(), cabin.name(), cabin.sleeps(), cabin.nightlyRate());
  }
}
