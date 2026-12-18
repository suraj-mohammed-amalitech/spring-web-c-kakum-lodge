package com.kakum.lodge;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/** History survives everything the front desk can do through its existing endpoints. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BookingHistoryApiTest {

  private static final String GUEST_BODY =
      """
      {"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":2,"guestName":"Nana Asante",
       "phone":"0277001122"}
      """;
  private static final double AGREED_TOTAL = 3600.00;

  @Autowired private MockMvc mockMvc;

  private void bookAsGuest() throws Exception {
    mockMvc
        .perform(
            post("/api/cabins/3/bookings")
                .header("Idempotency-Key", "booking-history-test-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(GUEST_BODY))
        .andExpect(status().isCreated());
  }

  private void changeAtFrontDesk(String checkOut, String phone) throws Exception {
    mockMvc
        .perform(
            put("/api/bookings/3")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"cabinId":3,"checkIn":"2027-01-08","checkOut":"%s","guests":2,
                     "guestName":"Nana Asante","phone":"%s"}
                    """
                        .formatted(checkOut, phone)))
        .andExpect(status().isOk());
  }

  @Test
  void aCancelledStayCanBeReconstructed() throws Exception {
    bookAsGuest();
    changeAtFrontDesk("2027-01-15", "0277001122");
    mockMvc.perform(delete("/api/bookings/3")).andExpect(status().isNoContent());

    mockMvc
        .perform(get("/api/bookings/3/history"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].event", contains("CREATED", "CHANGED", "CANCELLED")))
        .andExpect(jsonPath("$[0].at").value(FixedClockConfig.NOW.toString()))
        .andExpect(jsonPath("$[0].booking.checkOut").value("2027-01-11"))
        .andExpect(jsonPath("$[1].booking.checkOut").value("2027-01-15"));
  }

  @Test
  void movingTheStayDropsThePriceAgreedForTheOldDates() throws Exception {
    bookAsGuest();
    changeAtFrontDesk("2027-01-15", "0277001122");

    mockMvc
        .perform(get("/api/bookings/3/history"))
        .andExpect(jsonPath("$[0].booking.price.total").value(AGREED_TOTAL))
        .andExpect(jsonPath("$[1].booking.price").doesNotExist());
  }

  @Test
  void theAgreedPriceSurvivesAChangeThatKeepsTheStay() throws Exception {
    bookAsGuest();
    changeAtFrontDesk("2027-01-11", "0200000000");

    mockMvc
        .perform(get("/api/bookings/3/history"))
        .andExpect(jsonPath("$[1].booking.phone").value("0200000000"))
        .andExpect(jsonPath("$[1].booking.price.total").value(AGREED_TOTAL));
  }

  @Test
  void theAgreedPriceSurvivesARateChange() throws Exception {
    bookAsGuest();
    mockMvc
        .perform(
            put("/api/cabins/3")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Forest Family\",\"sleeps\":6,\"nightlyRate\":9999.00}"))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/api/bookings/3/history"))
        .andExpect(jsonPath("$[0].booking.price.total").value(AGREED_TOTAL));
  }

  @Test
  void refusesAnIdNoBookingEverHad() throws Exception {
    mockMvc.perform(get("/api/bookings/99/history")).andExpect(status().isNotFound());
  }

  @Test
  void refusesAnIdThatIsNotANumber() throws Exception {
    mockMvc
        .perform(get("/api/bookings/abc/history"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.id").exists());
  }
}
