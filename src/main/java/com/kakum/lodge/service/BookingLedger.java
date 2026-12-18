package com.kakum.lodge.service;

import com.kakum.lodge.exception.BookingConflictException;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.BookingEvent;
import com.kakum.lodge.repository.BookingHistoryRepository;
import com.kakum.lodge.repository.BookingRepository;
import java.time.Clock;
import java.util.function.UnaryOperator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * The only way bookings are written, and the keeper of their history.
 *
 * <p>Every write holds the same lock, so a check made inside one ("are these nights free?", "does
 * this booking still exist?") stays true until the write is done, whether the write comes from the
 * front desk or from a guest. Every write is also recorded in the history, so no endpoint can
 * change or remove a booking without leaving a trace.
 *
 * <p>The lock is a Java monitor, so it holds within one running instance only. Several instances
 * would need the guarantee from the database instead; see the design rationale.
 */
@Service
public class BookingLedger {

  private static final Logger LOG = LoggerFactory.getLogger(BookingLedger.class);

  private final BookingRepository bookings;
  private final BookingHistoryRepository history;
  private final Clock clock;

  /**
   * Creates the ledger. Bookings already in the store have no recorded past, so they are recorded
   * as created now.
   */
  public BookingLedger(BookingRepository bookings, BookingHistoryRepository history, Clock clock) {
    this.bookings = bookings;
    this.history = history;
    this.clock = clock;
    bookings.findAll().forEach(booking -> record(BookingEvent.Type.CREATED, booking));
  }

  /**
   * Saves a new booking without checking for overlaps. Only the front desk may do this, because it
   * always could; guest bookings must use {@link #addIfFree}.
   */
  public synchronized Booking addAllowingOverlap(Booking booking) {
    return create(booking);
  }

  /**
   * Saves a new booking only if its cabin is free for every night of the stay.
   *
   * @throws BookingConflictException if the cabin is already booked for any of those nights
   */
  public synchronized Booking addIfFree(Booking booking) {
    if (!bookings.findOverlapping(booking.cabinId(), booking.stay()).isEmpty()) {
      LOG.info(
          "Refused a booking: cabin {} is taken for some nights from {} to {}",
          booking.cabinId(),
          booking.stay().checkIn(),
          booking.stay().checkOut());
      throw BookingConflictException.nightsTaken(booking.cabinId(), booking.stay());
    }
    return create(booking);
  }

  /**
   * Replaces a booking with {@code change} applied to the booking as it stands.
   *
   * @throws NotFoundException if there is no booking with this id
   */
  public synchronized Booking update(Long id, UnaryOperator<Booking> change) {
    Booking changed = bookings.save(change.apply(find(id)).withId(id));
    record(BookingEvent.Type.CHANGED, changed);
    return changed;
  }

  /**
   * Cancels a booking. Its history is kept.
   *
   * @throws NotFoundException if there is no booking with this id
   */
  public synchronized void cancel(Long id) {
    Booking cancelled = find(id);
    bookings.deleteById(id);
    record(BookingEvent.Type.CANCELLED, cancelled);
  }

  private Booking create(Booking booking) {
    Booking created = bookings.save(booking);
    record(BookingEvent.Type.CREATED, created);
    return created;
  }

  private Booking find(Long id) {
    return bookings.findById(id).orElseThrow(() -> NotFoundException.booking(id));
  }

  private void record(BookingEvent.Type type, Booking booking) {
    history.append(new BookingEvent(type, clock.instant(), booking));
  }
}
