package com.kakum.lodge.service;

import com.kakum.lodge.dto.BookingRequest;
import com.kakum.lodge.dto.BookingResponse;
import com.kakum.lodge.exception.BadRequestException;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.Party;
import com.kakum.lodge.model.Stay;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.repository.CabinRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/** The front desk's bookings. Their behaviour is unchanged: overlaps are still allowed here. */
@Service
public class BookingService {

  private final BookingRepository bookings;
  private final CabinRepository cabins;
  private final BookingLedger ledger;

  /** Creates the service. */
  public BookingService(BookingRepository bookings, CabinRepository cabins, BookingLedger ledger) {
    this.bookings = bookings;
    this.cabins = cabins;
    this.ledger = ledger;
  }

  /** Returns every booking. */
  public List<BookingResponse> listAll() {
    return bookings.findAll().stream().map(BookingResponse::from).toList();
  }

  /** Returns the bookings of one cabin. */
  public List<BookingResponse> listForCabin(Long cabinId) {
    return bookings.findByCabinId(cabinId).stream().map(BookingResponse::from).toList();
  }

  /** Returns one booking, or throws {@link NotFoundException}. */
  public BookingResponse get(Long id) {
    return bookings
        .findById(id)
        .map(BookingResponse::from)
        .orElseThrow(() -> NotFoundException.booking(id));
  }

  /** Makes a booking for the front desk. */
  public BookingResponse create(BookingRequest request) {
    checkRequest(request);
    return BookingResponse.from(ledger.addAllowingOverlap(toBooking(request)));
  }

  /** Changes a booking for the front desk. */
  public BookingResponse update(Long id, BookingRequest request) {
    return BookingResponse.from(ledger.update(id, current -> rebook(current, request)));
  }

  /** Cancels a booking for the front desk. */
  public void delete(Long id) {
    ledger.cancel(id);
  }

  private Booking rebook(Booking current, BookingRequest request) {
    checkRequest(request);
    Booking changed = toBooking(request);
    // An agreed price covers one stay. If the stay moves, it no longer applies; history keeps it.
    return changed.isForSameStayAs(current) ? changed.withPrice(current.price()) : changed;
  }

  private void checkRequest(BookingRequest request) {
    if (!cabins.existsById(request.cabinId())) {
      throw NotFoundException.cabin(request.cabinId());
    }
    if (!request.checkOut().isAfter(request.checkIn())) {
      throw new BadRequestException("Check-out must be after check-in");
    }
  }

  private Booking toBooking(BookingRequest request) {
    return new Booking(
        null,
        request.cabinId(),
        new Stay(request.checkIn(), request.checkOut()),
        new Party(request.guests(), request.guestName(), request.phone()),
        null);
  }
}
