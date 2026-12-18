package com.kakum.lodge.service;

import com.kakum.lodge.dto.AvailableCabinResponse;
import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.model.Stay;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.repository.CabinRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Finds cabins a guest could book. It is advice, not a hold: booking checks again, because someone
 * else may book first.
 */
@Service
public class AvailabilityService {

  private final CabinRepository cabins;
  private final BookingRepository bookings;
  private final StayQuoter quoter;

  /** Creates the service. */
  public AvailabilityService(
      CabinRepository cabins, BookingRepository bookings, StayQuoter quoter) {
    this.cabins = cabins;
    this.bookings = bookings;
    this.quoter = quoter;
  }

  /** Returns the cabins that sleep at least {@code guests} and are free for every night. */
  public List<AvailableCabinResponse> search(LocalDate checkIn, LocalDate checkOut, int guests) {
    Stay stay = new Stay(checkIn, checkOut);
    quoter.checkDates(stay);
    return cabins.findAll().stream()
        .filter(cabin -> cabin.canSleep(guests))
        .filter(cabin -> isFree(cabin, stay))
        .map(cabin -> AvailableCabinResponse.from(cabin, quoter.priceFor(cabin, stay)))
        .toList();
  }

  private boolean isFree(Cabin cabin, Stay stay) {
    return bookings.findOverlapping(cabin.id(), stay).isEmpty();
  }
}
