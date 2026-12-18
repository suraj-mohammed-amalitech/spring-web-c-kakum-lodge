package com.kakum.lodge;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kakum.lodge.model.Price;
import com.kakum.lodge.model.PriceLine;
import com.kakum.lodge.pricing.PricingPolicy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/** The change that is coming: plugging in a seasonal policy is enough; src/main is unchanged. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({FixedClockConfig.class, SeasonalPricingTest.SeasonalPricing.class})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class SeasonalPricingTest {

  /** Two festive nights at 2 x 1200 and one normal night at 1200. */
  private static final double SEASONAL_TOTAL = 6000.00;

  /** Festive nights before 1 January cost double. Only handles stays that span that date. */
  @TestConfiguration
  static class SeasonalPricing {

    private static final LocalDate SEASON_ENDS = LocalDate.of(2027, 1, 1);

    @Bean
    @Primary
    PricingPolicy seasonalPolicy() {
      return (cabin, stay) ->
          new Price(
              List.of(
                  new PriceLine(
                      stay.checkIn(), SEASON_ENDS, cabin.nightlyRate().multiply(BigDecimal.TWO)),
                  new PriceLine(SEASON_ENDS, stay.checkOut(), cabin.nightlyRate())));
    }
  }

  @Autowired private MockMvc mockMvc;

  @Test
  void searchQuotesEachNightAtItsSeasonsRate() throws Exception {
    mockMvc
        .perform(
            get("/api/availability")
                .param("checkIn", "2026-12-30")
                .param("checkOut", "2027-01-02")
                .param("guests", "6"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].price.total").value(SEASONAL_TOTAL));
  }

  @Test
  void bookingChargesEachNightAtItsSeasonsRate() throws Exception {
    mockMvc
        .perform(
            post("/api/cabins/3/bookings")
                .header("Idempotency-Key", "seasonal-pricing-test")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"checkIn":"2026-12-30","checkOut":"2027-01-02","guests":2,
                     "guestName":"Nana Asante","phone":"0277001122"}
                    """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.price.total").value(SEASONAL_TOTAL))
        .andExpect(jsonPath("$.price.lines.length()").value(2))
        .andExpect(jsonPath("$.price.lines[0].nightlyRate").value(2400.00))
        .andExpect(jsonPath("$.price.lines[1].nights").value(1));
  }
}
