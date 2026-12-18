package com.kakum.lodge.repository;

import com.kakum.lodge.model.BookingEvent;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Repository;

/**
 * Keeps the booking history in memory, indexed by booking, so reading one booking's history does
 * not scan everyone else's. Nothing is pruned: history lasts as long as the application runs, which
 * is the retention the in-memory store can offer (see the design rationale).
 */
@Repository
public class InMemoryBookingHistoryRepository implements BookingHistoryRepository {

  private final Map<Long, List<BookingEvent>> eventsByBooking = new ConcurrentHashMap<>();

  @Override
  public void append(BookingEvent event) {
    eventsByBooking
        .computeIfAbsent(event.booking().id(), id -> new CopyOnWriteArrayList<>())
        .add(event);
  }

  @Override
  public List<BookingEvent> findByBookingId(Long bookingId) {
    return List.copyOf(eventsByBooking.getOrDefault(bookingId, List.of()));
  }
}
