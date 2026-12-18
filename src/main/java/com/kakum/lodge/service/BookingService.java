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

/** The front desk's bookings. Overlapping stays are allowed here, as the front desk relies on. */
@Service
public class BookingService {

  private final BookingRepository bookings;
  private final CabinRepository cabins;

  /** Creates the service. */
  public BookingService(BookingRepository bookings, CabinRepository cabins) {
    this.bookings = bookings;
    this.cabins = cabins;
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
    return BookingResponse.from(find(id));
  }

  /** Makes a booking for the front desk. */
  public BookingResponse create(BookingRequest request) {
    checkRequest(request);
    return BookingResponse.from(bookings.save(toBooking(null, request)));
  }

  /** Changes a booking for the front desk. */
  public BookingResponse update(Long id, BookingRequest request) {
    find(id);
    checkRequest(request);
    return BookingResponse.from(bookings.save(toBooking(id, request)));
  }

  /** Cancels a booking for the front desk. */
  public void delete(Long id) {
    find(id);
    bookings.deleteById(id);
  }

  private Booking find(Long id) {
    return bookings.findById(id).orElseThrow(() -> NotFoundException.booking(id));
  }

  private void checkRequest(BookingRequest request) {
    if (!cabins.existsById(request.cabinId())) {
      throw NotFoundException.cabin(request.cabinId());
    }
    if (!request.checkOut().isAfter(request.checkIn())) {
      throw new BadRequestException("Check-out must be after check-in");
    }
  }

  private Booking toBooking(Long id, BookingRequest request) {
    return new Booking(
        id,
        request.cabinId(),
        new Stay(request.checkIn(), request.checkOut()),
        new Party(request.guests(), request.guestName(), request.phone()));
  }
}
