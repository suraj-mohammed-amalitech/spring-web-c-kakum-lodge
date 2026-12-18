package com.kakum.lodge.model;

/**
 * A booking of one cabin for one stay.
 *
 * @param id null until the booking is saved
 * @param cabinId the cabin booked
 * @param stay the nights booked
 * @param party the people staying
 * @param price the price agreed when the booking was made, or null if none was agreed, as for
 *     bookings made by the front desk
 */
public record Booking(Long id, Long cabinId, Stay stay, Party party, Price price) {

  /** Returns this booking with the given id. */
  public Booking withId(Long newId) {
    return new Booking(newId, cabinId, stay, party, price);
  }

  /** Returns this booking with the given agreed price. */
  public Booking withPrice(Price agreedPrice) {
    return new Booking(id, cabinId, stay, party, agreedPrice);
  }

  /** Returns true if this booking is for the same cabin and nights as {@code other}. */
  public boolean isForSameStayAs(Booking other) {
    return cabinId.equals(other.cabinId) && stay.equals(other.stay);
  }

  /** Returns true if {@code other} asks for the same cabin, nights and party as this booking. */
  public boolean isSameRequestAs(Booking other) {
    return isForSameStayAs(other) && party.equals(other.party);
  }
}
