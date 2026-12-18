package com.kakum.lodge.repository;

import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.BookingEvent;
import com.kakum.lodge.model.Party;
import com.kakum.lodge.model.Stay;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

/** Keeps the bookings in memory, starting with the two the lodge already has. */
@Repository
public class InMemoryBookingRepository implements BookingRepository {

  private static final List<Booking> EXISTING_BOOKINGS =
      List.of(
          new Booking(
              null,
              2L,
              new Stay(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 23)),
              new Party(3, "Efua Sarpong", "0246677889"),
              null),
          new Booking(
              null,
              1L,
              new Stay(LocalDate.of(2026, 12, 27), LocalDate.of(2026, 12, 29)),
              new Party(2, "Kwame Owusu", "0201234567"),
              null));

  private final Map<Long, Booking> store = new ConcurrentHashMap<>();
  private final AtomicLong sequence = new AtomicLong();
  private final BookingHistoryRepository history;
  private final Clock clock;

  /** Creates the repository holding the lodge's existing bookings. */
  public InMemoryBookingRepository(BookingHistoryRepository history, Clock clock) {
    this.history = history;
    this.clock = clock;
    EXISTING_BOOKINGS.forEach(this::store);
  }

  @Override
  public List<Booking> findAll() {
    return store.values().stream().sorted(Comparator.comparing(Booking::id)).toList();
  }

  @Override
  public List<Booking> findByCabinId(Long cabinId) {
    return findAll().stream().filter(booking -> booking.cabinId().equals(cabinId)).toList();
  }

  @Override
  public List<Booking> findOverlapping(Long cabinId, Stay stay) {
    return findByCabinId(cabinId).stream()
        .filter(booking -> booking.stay().overlaps(stay))
        .toList();
  }

  @Override
  public Optional<Booking> findById(Long id) {
    return Optional.ofNullable(store.get(id));
  }

  @Override
  public Booking save(Booking booking) {
    return store(booking);
  }

  @Override
  public void deleteById(Long id) {
    Booking removed = store.remove(id);
    if (removed != null) {
      record(BookingEvent.Type.CANCELLED, removed);
    }
  }

  private Booking store(Booking booking) {
    if (booking.id() == null) {
      Booking created = booking.withId(sequence.incrementAndGet());
      store.put(created.id(), created);
      record(BookingEvent.Type.CREATED, created);
      return created;
    }
    store.put(booking.id(), booking);
    record(BookingEvent.Type.CHANGED, booking);
    return booking;
  }

  private void record(BookingEvent.Type type, Booking booking) {
    history.append(new BookingEvent(type, clock.instant(), booking));
  }
}
