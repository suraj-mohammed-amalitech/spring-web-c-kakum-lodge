package com.kakum.lodge.model;

import java.math.BigDecimal;

/**
 * A cabin the lodge rents out.
 *
 * @param id null until the cabin is saved
 * @param name what the lodge calls the cabin
 * @param sleeps how many people it sleeps
 * @param nightlyRate the standard price of one night
 */
public record Cabin(Long id, String name, int sleeps, BigDecimal nightlyRate) {

  /** Returns this cabin with the given id. */
  public Cabin withId(Long newId) {
    return new Cabin(newId, name, sleeps, nightlyRate);
  }

  /** Returns true if the cabin sleeps a party of this size. */
  public boolean canSleep(int guests) {
    return guests <= sleeps;
  }
}
