package com.kakum.lodge.service;

import com.kakum.lodge.dto.BookingEventResponse;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.BookingEvent;
import com.kakum.lodge.repository.BookingHistoryRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/** Reads what happened to a booking, so a disputed stay can be reconstructed. */
@Service
public class BookingHistoryService {

  private final BookingHistoryRepository history;

  /** Creates the service. */
  public BookingHistoryService(BookingHistoryRepository history) {
    this.history = history;
  }

  /**
   * Returns a booking's history, oldest first. It still answers after the booking is cancelled.
   *
   * @throws NotFoundException if no booking ever had this id
   */
  public List<BookingEventResponse> history(Long bookingId) {
    List<BookingEvent> events = history.findByBookingId(bookingId);
    if (events.isEmpty()) {
      throw NotFoundException.booking(bookingId);
    }
    return events.stream().map(BookingEventResponse::from).toList();
  }
}
