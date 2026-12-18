package com.kakum.lodge.pricing;

import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.model.Price;
import com.kakum.lodge.model.PriceLine;
import com.kakum.lodge.model.Stay;
import java.util.List;
import org.springframework.stereotype.Component;

/** Today's rule: every night costs the cabin's nightly rate. */
@Component
public class FlatRatePricing implements PricingPolicy {

  @Override
  public Price priceFor(Cabin cabin, Stay stay) {
    return new Price(List.of(new PriceLine(stay.checkIn(), stay.checkOut(), cabin.nightlyRate())));
  }
}
