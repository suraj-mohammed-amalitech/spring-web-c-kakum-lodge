package com.kakum.lodge.service;

import com.kakum.lodge.dto.BookingResponse;
import com.kakum.lodge.dto.GuestBookingRequest;
import com.kakum.lodge.exception.IdempotencyKeyReusedException;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.IdempotencyRecord;
import com.kakum.lodge.model.Party;
import com.kakum.lodge.model.Price;
import com.kakum.lodge.model.Stay;
import com.kakum.lodge.repository.IdempotencyRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Books cabins for guests, at most once per idempotency key. */
@Service
public class GuestBookingService {

  private final IdempotencyRepository keys;
  private final StayQuoter quoter;
  private final BookingLedger ledger;

  /** Creates the service. */
  public GuestBookingService(IdempotencyRepository keys, StayQuoter quoter, BookingLedger ledger) {
    this.keys = keys;
    this.quoter = quoter;
    this.ledger = ledger;
  }

  /**
   * Books a cabin, or repeats the earlier answer if this key has already made a booking.
   *
   * <p>The key is checked first. A genuine retry must get its original answer even if the cabin is
   * now taken (by its own first attempt), the check-in day has passed, or the booking was cancelled
   * since. Only a success is remembered: a refusal changes nothing, so it is safe to judge it
   * again. The method is synchronized so two requests with one key cannot both create.
   *
   * @param idempotencyKey the client's key for this booking, already checked by the controller: 16
   *     to 128 letters, digits, {@code -} or {@code _}, never null
   * @param cabinId the cabin to book
   * @param request the booking as the guest sent it
   * @return the booking made, or the one this key made before
   * @throws IdempotencyKeyReusedException if the key already made a different booking
   */
  public synchronized BookingResult book(
      String idempotencyKey, Long cabinId, GuestBookingRequest request) {
    Booking requested = toBooking(cabinId, request);
    Optional<IdempotencyRecord> earlier = keys.findByKey(idempotencyKey);
    if (earlier.isPresent()) {
      return replay(earlier.get().booking(), requested);
    }
    Price price = quoter.quote(requested);
    Booking saved = ledger.addIfFree(requested.withPrice(price));
    keys.save(new IdempotencyRecord(idempotencyKey, saved));
    return new BookingResult.Created(BookingResponse.from(saved));
  }

  private BookingResult replay(Booking original, Booking requested) {
    if (!original.isSameRequestAs(requested)) {
      throw new IdempotencyKeyReusedException(
          "This Idempotency-Key was already used for a different booking; use a new key");
    }
    return new BookingResult.Replayed(BookingResponse.from(original));
  }

  private Booking toBooking(Long cabinId, GuestBookingRequest request) {
    return new Booking(
        null,
        cabinId,
        new Stay(request.checkIn(), request.checkOut()),
        new Party(request.guests(), request.guestName(), request.phone()),
        null);
  }
}
