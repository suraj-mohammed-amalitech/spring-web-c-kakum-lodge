package com.kakum.lodge.repository;

import com.kakum.lodge.model.BookingEvent;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Repository;

/** Keeps the booking history in memory. */
@Repository
public class InMemoryBookingHistoryRepository implements BookingHistoryRepository {

  private final List<BookingEvent> events = new CopyOnWriteArrayList<>();

  @Override
  public void append(BookingEvent event) {
    events.add(event);
  }

  @Override
  public List<BookingEvent> findByBookingId(Long bookingId) {
    return events.stream().filter(event -> event.booking().id().equals(bookingId)).toList();
  }
}
