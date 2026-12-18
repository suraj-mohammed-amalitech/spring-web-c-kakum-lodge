package com.kakum.lodge.service;

import com.kakum.lodge.exception.BookingConflictException;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.repository.BookingRepository;
import java.util.function.UnaryOperator;
import org.springframework.stereotype.Service;

/**
 * The only way bookings are written. Every write holds the same lock, so a check made inside one
 * ("are these nights free?", "does this booking still exist?") stays true until the write is done,
 * whether the write comes from the front desk or from a guest.
 */
@Service
public class BookingLedger {

  private final BookingRepository bookings;

  /** Creates the ledger over the booking store. */
  public BookingLedger(BookingRepository bookings) {
    this.bookings = bookings;
  }

  /** Saves a new booking without checking for overlaps, as the front desk always has. */
  public synchronized Booking add(Booking booking) {
    return bookings.save(booking);
  }

  /**
   * Saves a new booking only if its cabin is free for every night of the stay.
   *
   * @throws BookingConflictException if the cabin is already booked for any of those nights
   */
  public synchronized Booking addIfFree(Booking booking) {
    if (!bookings.findOverlapping(booking.cabinId(), booking.stay()).isEmpty()) {
      throw new BookingConflictException(
          "Cabin "
              + booking.cabinId()
              + " is already booked for some of the nights from "
              + booking.stay().checkIn()
              + " to "
              + booking.stay().checkOut());
    }
    return bookings.save(booking);
  }

  /**
   * Replaces a booking with {@code change} applied to the booking as it stands.
   *
   * @throws NotFoundException if there is no booking with this id
   */
  public synchronized Booking update(Long id, UnaryOperator<Booking> change) {
    Booking current = find(id);
    return bookings.save(change.apply(current).withId(id));
  }

  /**
   * Cancels a booking. Its history is kept.
   *
   * @throws NotFoundException if there is no booking with this id
   */
  public synchronized void cancel(Long id) {
    find(id);
    bookings.deleteById(id);
  }

  private Booking find(Long id) {
    return bookings.findById(id).orElseThrow(() -> NotFoundException.booking(id));
  }
}
