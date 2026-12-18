package com.kakum.lodge;

import static org.assertj.core.api.Assertions.assertThat;

import com.kakum.lodge.model.BookingEvent;
import com.kakum.lodge.repository.BookingHistoryRepository;
import com.kakum.lodge.repository.InMemoryBookingHistoryRepository;
import com.kakum.lodge.repository.InMemoryBookingRepository;
import java.time.Clock;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

/** The repository records history itself, so every caller's writes are covered. */
class InMemoryBookingRepositoryTest {

  private static final long SEEDED_BOOKING = 1L;
  private static final long UNKNOWN_BOOKING = 99L;

  private final BookingHistoryRepository history = new InMemoryBookingHistoryRepository();
  private final InMemoryBookingRepository bookings =
      new InMemoryBookingRepository(history, Clock.fixed(FixedClockConfig.NOW, ZoneOffset.UTC));

  @Test
  void recordsTheExistingBookingsAsCreated() {
    assertThat(history.findByBookingId(SEEDED_BOOKING))
        .extracting(BookingEvent::type)
        .containsExactly(BookingEvent.Type.CREATED);
  }

  @Test
  void deletingABookingRecordsItsCancellation() {
    bookings.deleteById(SEEDED_BOOKING);

    assertThat(history.findByBookingId(SEEDED_BOOKING))
        .extracting(BookingEvent::type)
        .containsExactly(BookingEvent.Type.CREATED, BookingEvent.Type.CANCELLED);
  }

  @Test
  void deletingAnUnknownBookingRecordsNothing() {
    bookings.deleteById(UNKNOWN_BOOKING);

    assertThat(history.findByBookingId(UNKNOWN_BOOKING)).isEmpty();
  }
}
