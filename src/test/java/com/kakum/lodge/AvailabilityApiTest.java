package com.kakum.lodge;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** Cabins sleep 2, 4 and 6. Cabin 2 is booked 20-23 December. These tests only read. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockConfig.class)
class AvailabilityApiTest {

  @Autowired private MockMvc mockMvc;

  @Test
  void leavesOutABookedCabin() throws Exception {
    mockMvc
        .perform(get("/api/availability?checkIn=2026-12-21&checkOut=2026-12-24"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].cabinId", contains(1, 3)));
  }

  @Test
  void quotesThePriceOfTheStay() throws Exception {
    mockMvc
        .perform(get("/api/availability?checkIn=2026-12-21&checkOut=2026-12-24"))
        .andExpect(jsonPath("$[0].name").value("Canopy"))
        .andExpect(jsonPath("$[0].price.total").value(1950.00));
  }

  @Test
  void aCabinIsFreeAgainFromItsCheckOutDay() throws Exception {
    mockMvc
        .perform(get("/api/availability?checkIn=2026-12-23&checkOut=2026-12-24"))
        .andExpect(jsonPath("$[*].cabinId", contains(1, 2, 3)));
  }

  @Test
  void leavesOutCabinsTooSmallForTheParty() throws Exception {
    mockMvc
        .perform(get("/api/availability?checkIn=2027-02-01&checkOut=2027-02-02&guests=4"))
        .andExpect(jsonPath("$[*].cabinId", contains(2, 3)));
  }

  @Test
  void answersWithAnEmptyListWhenNothingFits() throws Exception {
    mockMvc
        .perform(get("/api/availability?checkIn=2027-02-01&checkOut=2027-02-02&guests=7"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", empty()));
  }

  @ParameterizedTest
  @CsvSource({
    "checkOut=2027-02-02,checkIn",
    "checkIn=2027-02-01,checkOut",
    "checkIn=2027-02-02&checkOut=2027-02-02,checkOut",
    "checkIn=2026-11-30&checkOut=2027-02-02,checkIn",
    "checkIn=soon&checkOut=2027-02-02,checkIn",
    "checkIn=2027-02-01&checkOut=2027-02-02&guests=0,guests"
  })
  void namesTheInvalidParameter(String query, String field) throws Exception {
    mockMvc
        .perform(get("/api/availability?" + query))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields." + field).exists());
  }
}
