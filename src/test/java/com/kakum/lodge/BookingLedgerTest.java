package com.kakum.lodge;

import static org.assertj.core.api.Assertions.assertThat;

import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.BookingEvent;
import com.kakum.lodge.repository.BookingHistoryRepository;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.repository.InMemoryBookingHistoryRepository;
import com.kakum.lodge.repository.InMemoryBookingRepository;
import com.kakum.lodge.service.BookingLedger;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

/** The ledger records every write in the history, and its lock keeps checks true until written. */
class BookingLedgerTest {

  private static final long BOOKING = 1L;
  private static final long SLOW_CHANGE_MILLIS = 100;

  private final BookingRepository bookings = new InMemoryBookingRepository();
  private final BookingHistoryRepository history = new InMemoryBookingHistoryRepository();
  private final BookingLedger ledger =
      new BookingLedger(bookings, history, Clock.fixed(FixedClockConfig.NOW, ZoneOffset.UTC));

  @Test
  void recordsTheExistingBookingsAsCreated() {
    assertThat(eventsOf(BOOKING)).containsExactly(BookingEvent.Type.CREATED);
  }

  @Test
  void recordsAChangeAndACancellation() {
    ledger.update(BOOKING, UnaryOperator.identity());
    ledger.cancel(BOOKING);

    assertThat(eventsOf(BOOKING))
        .containsExactly(
            BookingEvent.Type.CREATED, BookingEvent.Type.CHANGED, BookingEvent.Type.CANCELLED);
  }

  @Test
  void aCancelDuringAChangeIsNotUndoneByTheChange() throws Exception {
    CountDownLatch changeStarted = new CountDownLatch(1);
    UnaryOperator<Booking> slowChange =
        current -> {
          changeStarted.countDown();
          pause();
          return current;
        };

    CompletableFuture<Booking> change =
        CompletableFuture.supplyAsync(() -> ledger.update(BOOKING, slowChange));
    changeStarted.await();
    ledger.cancel(BOOKING);
    change.join();

    assertThat(bookings.findById(BOOKING)).isEmpty();
  }

  private List<BookingEvent.Type> eventsOf(long bookingId) {
    return history.findByBookingId(bookingId).stream().map(BookingEvent::type).toList();
  }

  private static void pause() {
    try {
      Thread.sleep(SLOW_CHANGE_MILLIS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while simulating a slow change", e);
    }
  }
}
