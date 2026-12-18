package com.kakum.lodge;

import static org.assertj.core.api.Assertions.assertThat;

import com.kakum.lodge.dto.BookingResponse;
import com.kakum.lodge.dto.GuestBookingRequest;
import com.kakum.lodge.exception.BookingConflictException;
import com.kakum.lodge.service.BookingResult;
import com.kakum.lodge.service.BookingService;
import com.kakum.lodge.service.GuestBookingService;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Supplier;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Requests that arrive at the same moment, which is what an impatient client's retry does. */
@SpringBootTest
@Import(FixedClockConfig.class)
class BookingConcurrencyTest {

  private static final int CALLERS = 32;
  private static final int REPETITIONS = 20;
  private static final long CABIN = 3L;
  private static final int NIGHTS = 2;
  private static final LocalDate FIRST_FREE_DAY = LocalDate.of(2027, 1, 1);

  @Autowired private GuestBookingService guestBookings;
  @Autowired private BookingService bookings;

  @RepeatedTest(REPETITIONS)
  void theSameKeySentAtOnceCreatesOneBooking() throws Exception {
    String key = UUID.randomUUID().toString();
    GuestBookingRequest request = freshDates();

    List<BookingResult> results = atOnce(() -> guestBookings.book(key, CABIN, request));

    assertThat(results).hasSize(CALLERS);
    assertThat(results).filteredOn(BookingResult.Created.class::isInstance).hasSize(1);
    assertThat(results).extracting(result -> result.booking().id()).containsOnly(idOf(results));
    assertThat(bookingsFor(request)).hasSize(1);
  }

  @RepeatedTest(REPETITIONS)
  void differentGuestsAfterTheSameNightsCreateOneBooking() throws Exception {
    GuestBookingRequest request = freshDates();

    List<BookingResult> results =
        atOnce(() -> guestBookings.book(UUID.randomUUID().toString(), CABIN, request));

    assertThat(results).hasSize(1);
    assertThat(bookingsFor(request)).hasSize(1);
  }

  private static Long idOf(List<BookingResult> results) {
    return results.getFirst().booking().id();
  }

  /** Dates no earlier repetition has used: the day after the cabin's last check-out. */
  private GuestBookingRequest freshDates() {
    LocalDate checkIn =
        bookings.listForCabin(CABIN).stream()
            .map(BookingResponse::checkOut)
            .max(LocalDate::compareTo)
            .orElse(FIRST_FREE_DAY);
    return new GuestBookingRequest(
        checkIn, checkIn.plusDays(NIGHTS), 2, "Nana Asante", "0277001122");
  }

  private List<BookingResponse> bookingsFor(GuestBookingRequest request) {
    return bookings.listForCabin(CABIN).stream()
        .filter(booking -> booking.checkIn().equals(request.checkIn()))
        .toList();
  }

  /** Runs the call on many threads released together; returns the calls not refused with 409. */
  private static List<BookingResult> atOnce(Supplier<BookingResult> call) throws Exception {
    CyclicBarrier start = new CyclicBarrier(CALLERS);
    Callable<Optional<BookingResult>> task =
        () -> {
          start.await();
          try {
            return Optional.of(call.get());
          } catch (BookingConflictException refused) {
            return Optional.empty();
          }
        };
    try (ExecutorService pool = Executors.newFixedThreadPool(CALLERS)) {
      List<BookingResult> results = new ArrayList<>();
      for (Future<Optional<BookingResult>> outcome :
          pool.invokeAll(Collections.nCopies(CALLERS, task))) {
        outcome.get().ifPresent(results::add);
      }
      return results;
    }
  }
}
