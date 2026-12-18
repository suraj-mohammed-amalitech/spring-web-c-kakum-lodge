package com.kakum.lodge.repository;

import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.Stay;
import java.util.List;
import java.util.Optional;

/**
 * Stores the bookings. Every save and delete is also recorded in the booking history, so no code
 * path can change or remove a booking without leaving a trace.
 */
public interface BookingRepository {

  /** Returns every booking, ordered by id. */
  List<Booking> findAll();

  /** Returns the bookings of one cabin, ordered by id. */
  List<Booking> findByCabinId(Long cabinId);

  /** Returns the bookings of one cabin that share at least one night with {@code stay}. */
  List<Booking> findOverlapping(Long cabinId, Stay stay);

  /** Returns the booking with this id, if there is one. */
  Optional<Booking> findById(Long id);

  /** Saves a booking, giving it an id if it has none, and returns it as saved. */
  Booking save(Booking booking);

  /** Removes the booking with this id, if there is one. */
  void deleteById(Long id);
}
