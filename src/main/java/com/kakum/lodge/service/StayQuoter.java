package com.kakum.lodge.service;

import com.kakum.lodge.exception.BadRequestException;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.model.Price;
import com.kakum.lodge.model.Stay;
import com.kakum.lodge.pricing.PricingPolicy;
import com.kakum.lodge.repository.CabinRepository;
import com.kakum.lodge.web.ApiError;
import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Checks that a guest can ask for a stay and says what it costs. Booking and searching both use it,
 * so they apply the same date rules and the same prices.
 */
@Service
public class StayQuoter {

  private final CabinRepository cabins;
  private final PricingPolicy pricing;
  private final Clock clock;

  /** Creates the quoter. */
  public StayQuoter(CabinRepository cabins, PricingPolicy pricing, Clock clock) {
    this.cabins = cabins;
    this.pricing = pricing;
    this.clock = clock;
  }

  /**
   * Returns the price of a requested booking.
   *
   * @throws NotFoundException if there is no such cabin
   * @throws BadRequestException naming each value at fault: dates in the past or out of order, or
   *     more guests than the cabin sleeps
   */
  public Price quote(Booking requested) {
    Cabin cabin =
        cabins
            .findById(requested.cabinId())
            .orElseThrow(() -> NotFoundException.cabin(requested.cabinId()));
    Map<String, String> problems = dateProblems(requested.stay());
    if (!cabin.canSleep(requested.party().guests())) {
      problems.put(
          "guests",
          "must be at most " + cabin.sleeps() + ", the number " + cabin.name() + " sleeps");
    }
    throwIfAny(problems);
    return priceFor(cabin, requested.stay());
  }

  /** Returns the price of a stay in a cabin already found. */
  public Price priceFor(Cabin cabin, Stay stay) {
    return pricing.priceFor(cabin, stay);
  }

  /**
   * Checks that a guest may ask for these dates.
   *
   * @throws BadRequestException naming each date at fault
   */
  public void checkDates(Stay stay) {
    throwIfAny(dateProblems(stay));
  }

  private Map<String, String> dateProblems(Stay stay) {
    Map<String, String> problems = new LinkedHashMap<>();
    if (stay.checkIn().isBefore(LocalDate.now(clock))) {
      problems.put("checkIn", "must not be in the past");
    }
    if (!stay.checkOut().isAfter(stay.checkIn())) {
      problems.put("checkOut", "must be after check-in");
    }
    return problems;
  }

  private void throwIfAny(Map<String, String> problems) {
    if (!problems.isEmpty()) {
      throw new BadRequestException(ApiError.INVALID_REQUEST, problems);
    }
  }
}
