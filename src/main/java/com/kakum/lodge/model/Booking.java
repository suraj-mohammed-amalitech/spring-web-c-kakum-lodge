package com.kakum.lodge.model;

/**
 * A booking of one cabin for one stay.
 *
 * @param id null until the booking is saved
 * @param cabinId the cabin booked
 * @param stay the nights booked
 * @param party the people staying
 */
public record Booking(Long id, Long cabinId, Stay stay, Party party) {

  /** Returns this booking with the given id. */
  public Booking withId(Long newId) {
    return new Booking(newId, cabinId, stay, party);
  }
}
