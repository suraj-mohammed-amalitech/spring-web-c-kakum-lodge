package com.kakum.lodge.repository;

import com.kakum.lodge.model.BookingEvent;
import java.util.List;

/** Stores what happened to each booking. Append-only: an event can never be changed or removed. */
public interface BookingHistoryRepository {

  /** Adds an event to the end of the history. */
  void append(BookingEvent event);

  /** Returns the events of one booking, oldest first. */
  List<BookingEvent> findByBookingId(Long bookingId);
}
