package com.kakum.lodge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kakum.lodge.dto.GuestBookingRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Booking a cabin as a guest. Cabin 2 is booked 20-23 December, cabin 1 27-29 December. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BookCabinApiTest {

  private static final String KEY = "example-booking-attempt";
  private static final String OTHER_KEY = "second-booking-attempt";
  private static final String BODY = body("2027-01-08", "2027-01-11");
  private static final int SEEDED_BOOKINGS = 2;
  private static final int FREE_CABIN = 3;
  private static final int BOOKED_CABIN = 2;
  private static final int SMALLEST_CABIN = 1;

  @Autowired private MockMvc mockMvc;

  private static String body(String checkIn, String checkOut) {
    return """
{"checkIn":"%s","checkOut":"%s","guests":2,"guestName":"Nana Asante","phone":"0277001122"}
"""
        .formatted(checkIn, checkOut);
  }

  private ResultActions book(Object cabinId, String key, String body) throws Exception {
    return mockMvc.perform(
        post("/api/cabins/{id}/bookings", cabinId)
            .header("Idempotency-Key", key)
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
  }

  private void expectBookingCount(int count) throws Exception {
    mockMvc.perform(get("/api/bookings")).andExpect(jsonPath("$.length()").value(count));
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
  void booksAFreeCabinAndPointsToTheBooking() throws Exception {
    book(FREE_CABIN, KEY, BODY)
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", endsWith("/api/bookings/3")))
        .andExpect(header().doesNotExist("Idempotent-Replayed"))
        .andExpect(jsonPath("$.id").value(3))
        .andExpect(jsonPath("$.cabinId").value(FREE_CABIN));
  }

  @Test
  void quotesThePriceOfTheStay() throws Exception {
    book(FREE_CABIN, KEY, BODY)
        .andExpect(jsonPath("$.price.total").value(3600.00))
        .andExpect(jsonPath("$.price.lines.length()").value(1))
        .andExpect(jsonPath("$.price.lines[0].nights").value(3));
  }

  @Test
  void theBookingsOwnUriShowsTheAgreedPrice() throws Exception {
    book(FREE_CABIN, KEY, BODY);
    mockMvc
        .perform(get("/api/bookings/3"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.guestName").value("Nana Asante"))
        .andExpect(jsonPath("$.price.total").value(3600.00));
  }

  @Test
  void aFrontDeskChangeThatKeepsTheStayKeepsTheAgreedPrice() throws Exception {
    book(FREE_CABIN, KEY, BODY);
    changeAtFrontDesk("2027-01-11", "0200000000");

    mockMvc
        .perform(get("/api/bookings/3"))
        .andExpect(jsonPath("$.phone").value("0200000000"))
        .andExpect(jsonPath("$.price.total").value(3600.00));
  }

  @Test
  void aFrontDeskChangeThatMovesTheStayDropsTheAgreedPrice() throws Exception {
    book(FREE_CABIN, KEY, BODY);
    changeAtFrontDesk("2027-01-15", "0277001122");

    mockMvc
        .perform(get("/api/bookings/3"))
        .andExpect(jsonPath("$.checkOut").value("2027-01-15"))
        .andExpect(jsonPath("$.price").doesNotExist());
  }

  @Test
  void refusesAPartyBiggerThanTheCabinSleeps() throws Exception {
    book(SMALLEST_CABIN, KEY, BODY.replace("\"guests\":2", "\"guests\":3"))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.fields.guests").value("must be at most 2, the number Canopy sleeps"));
    expectBookingCount(SEEDED_BOOKINGS);
  }

  @Test
  void acceptsAPartyThatFillsTheCabin() throws Exception {
    book(SMALLEST_CABIN, KEY, BODY).andExpect(status().isCreated());
  }

  @Test
  void aRetryGetsTheSameAnswerMarkedAsARepeat() throws Exception {
    MockHttpServletResponse first = book(FREE_CABIN, KEY, BODY).andReturn().getResponse();
    MockHttpServletResponse retry =
        book(FREE_CABIN, KEY, BODY)
            .andExpect(status().isCreated())
            .andExpect(header().string("Idempotent-Replayed", "true"))
            .andReturn()
            .getResponse();

    assertThat(retry.getContentAsString()).isEqualTo(first.getContentAsString());
    assertThat(retry.getHeader("Location")).isEqualTo(first.getHeader("Location"));
  }

  @Test
  void aRetryDoesNotCreateADuplicate() throws Exception {
    book(FREE_CABIN, KEY, BODY);
    book(FREE_CABIN, KEY, BODY);

    expectBookingCount(SEEDED_BOOKINGS + 1);
    mockMvc.perform(get("/api/bookings/3/history")).andExpect(jsonPath("$.length()").value(1));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "3 | 2027-01-12 | 2 | Nana Asante  | 0277001122",
        "3 | 2027-01-11 | 1 | Nana Asante  | 0277001122",
        "3 | 2027-01-11 | 2 | Someone Else | 0277001122",
        "3 | 2027-01-11 | 2 | Nana Asante  | 0200000000",
        "1 | 2027-01-11 | 2 | Nana Asante  | 0277001122"
      })
  void refusesAKeyReusedForADifferentBooking(
      int cabin, String checkOut, int guests, String name, String phone) throws Exception {
    book(FREE_CABIN, KEY, BODY);
    String different =
        """
        {"checkIn":"2027-01-08","checkOut":"%s","guests":%d,"guestName":"%s","phone":"%s"}
        """
            .formatted(checkOut, guests, name, phone);

    book(cabin, KEY, different)
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.message").value(containsString("Idempotency-Key")));
    expectBookingCount(SEEDED_BOOKINGS + 1);
  }

  @Test
  void aRefusalDoesNotUseUpTheKey() throws Exception {
    String body = body("2026-12-21", "2026-12-22");
    book(BOOKED_CABIN, KEY, body).andExpect(status().isConflict());
    mockMvc.perform(delete("/api/bookings/1"));

    book(BOOKED_CABIN, KEY, body)
        .andExpect(status().isCreated())
        .andExpect(header().doesNotExist("Idempotent-Replayed"));
  }

  @Test
  void aLateRetryDoesNotBringBackACancelledBooking() throws Exception {
    book(FREE_CABIN, KEY, BODY);
    mockMvc.perform(delete("/api/bookings/3"));

    book(FREE_CABIN, KEY, BODY).andExpect(header().string("Idempotent-Replayed", "true"));
    mockMvc.perform(get("/api/bookings/3")).andExpect(status().isNotFound());
  }

  @ParameterizedTest(name = "{2}")
  @CsvSource({
    "2026-12-20,2026-12-23,the same nights",
    "2026-12-19,2026-12-21,runs into the start",
    "2026-12-22,2026-12-25,starts before the end",
    "2026-12-21,2026-12-22,inside",
    "2026-12-18,2026-12-28,around"
  })
  void refusesOverlappingDates(String checkIn, String checkOut, String overlap) throws Exception {
    book(BOOKED_CABIN, KEY, body(checkIn, checkOut))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message").value(containsString("already booked")));
    expectBookingCount(SEEDED_BOOKINGS);
  }

  @ParameterizedTest
  @CsvSource({"2026-12-18,2026-12-20", "2026-12-23,2026-12-25"})
  void allowsBackToBackStays(String checkIn, String checkOut) throws Exception {
    book(BOOKED_CABIN, KEY, body(checkIn, checkOut)).andExpect(status().isCreated());
  }

  @Test
  void aNewKeyForTakenDatesIsANewRequestAndIsRefused() throws Exception {
    book(FREE_CABIN, KEY, BODY);
    book(FREE_CABIN, OTHER_KEY, BODY).andExpect(status().isConflict());
  }

  @Test
  void refusesAnUnknownCabin() throws Exception {
    book(99, KEY, BODY)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").value("Cabin 99 not found"));
  }

  @Test
  void stampsAnErrorWithTheApplicationsClock() throws Exception {
    book(99, KEY, BODY).andExpect(jsonPath("$.timestamp").value(FixedClockConfig.NOW.toString()));
  }

  @Test
  void reportsAMissingKeyTogetherWithEveryInvalidField() throws Exception {
    mockMvc
        .perform(
            post("/api/cabins/3/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"guests\":0,\"guestName\":\" \"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields['Idempotency-Key']").value("is required"))
        .andExpect(jsonPath("$.fields.checkIn").exists())
        .andExpect(jsonPath("$.fields.checkOut").exists())
        .andExpect(jsonPath("$.fields.guests").exists())
        .andExpect(jsonPath("$.fields.guestName").exists())
        .andExpect(jsonPath("$.fields.phone").exists());
  }

  @Test
  void refusesAGuestNameThatIsTooLong() throws Exception {
    String tooLong = "N".repeat(GuestBookingRequest.NAME_MAX_LENGTH + 1);
    book(FREE_CABIN, KEY, BODY.replace("Nana Asante", tooLong))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.guestName").exists());
  }

  @ParameterizedTest
  @ValueSource(strings = {"call me", "12345", "+233 27 700 1122 0000 99"})
  void refusesAPhoneThatIsNotANumber(String phone) throws Exception {
    book(FREE_CABIN, KEY, BODY.replace("0277001122", phone))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.phone").exists());
  }

  @Test
  void acceptsAnInternationalPhoneNumber() throws Exception {
    book(FREE_CABIN, KEY, BODY.replace("0277001122", "+233 27 700 1122"))
        .andExpect(status().isCreated());
  }

  @ParameterizedTest
  @ValueSource(strings = {"short", "has spaces in the key value"})
  void refusesAnUnusableKey(String key) throws Exception {
    book(FREE_CABIN, key, BODY)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields['Idempotency-Key']").exists());
  }

  @ParameterizedTest
  @CsvSource({
    "2027-01-08,2027-01-08,checkOut",
    "2027-01-08,2027-01-07,checkOut",
    "2026-11-30,2026-12-02,checkIn",
    "tomorrow,2027-01-11,checkIn"
  })
  void refusesBadDatesAndNamesTheField(String checkIn, String checkOut, String field)
      throws Exception {
    book(FREE_CABIN, KEY, body(checkIn, checkOut))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields." + field).exists());
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "{oops"})
  void refusesABodyThatIsMissingOrNotJson(String body) throws Exception {
    book(FREE_CABIN, KEY, body)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Request body is missing or is not valid JSON"));
  }

  @Test
  void refusesACabinIdThatIsNotANumber() throws Exception {
    book("abc", KEY, BODY)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fields.cabinId").exists());
  }
}
