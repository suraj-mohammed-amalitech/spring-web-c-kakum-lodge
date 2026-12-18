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
import org.junit.jupiter.api.Timeout;

/** The ledger records every write in the history, and its lock keeps checks true until written. */
class BookingLedgerTest {

  private static final long BOOKING = 1L;
  private static final long TIMEOUT_SECONDS = 10;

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
  @Timeout(TIMEOUT_SECONDS)
  void aCancelDuringAChangeWaitsAndIsNotUndoneByTheChange() throws Exception {
    CountDownLatch changeStarted = new CountDownLatch(1);
    CountDownLatch finishChange = new CountDownLatch(1);
    UnaryOperator<Booking> heldChange =
        current -> {
          changeStarted.countDown();
          awaitQuietly(finishChange);
          return current;
        };

    CompletableFuture<Booking> change =
        CompletableFuture.supplyAsync(() -> ledger.update(BOOKING, heldChange));
    changeStarted.await();
    Thread cancel = new Thread(() -> ledger.cancel(BOOKING));
    cancel.start();

    assertThat(settledState(cancel)).isEqualTo(Thread.State.BLOCKED);
    finishChange.countDown();
    change.join();
    cancel.join();
    assertThat(bookings.findById(BOOKING)).isEmpty();
  }

  /** Waits until the thread is blocked on a lock or has finished, and returns which. */
  private static Thread.State settledState(Thread thread) {
    Thread.State state = thread.getState();
    while (state != Thread.State.BLOCKED && state != Thread.State.TERMINATED) {
      Thread.onSpinWait();
      state = thread.getState();
    }
    return state;
  }

  private static void awaitQuietly(CountDownLatch latch) {
    try {
      latch.await();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while holding a change open", e);
    }
  }

  private List<BookingEvent.Type> eventsOf(long bookingId) {
    return history.findByBookingId(bookingId).stream().map(BookingEvent::type).toList();
  }
}
