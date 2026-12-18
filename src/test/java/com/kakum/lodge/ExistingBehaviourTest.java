package com.kakum.lodge;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/** What the front desk relies on but the original tests do not pin down. */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ExistingBehaviourTest {

  private static final int BOOKING_FIELDS = 7;

  @Autowired private MockMvc mockMvc;

  @Test
  void theFrontDeskCanStillDoubleBookPastDatesWithoutAKey() throws Exception {
    String overlapping =
        """
        {"cabinId":2,"checkIn":"2020-01-01","checkOut":"2026-12-22","guests":9,"guestName":"A",
         "phone":"1"}
        """;
    for (int attempt = 0; attempt < 2; attempt++) {
      mockMvc
          .perform(
              post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(overlapping))
          .andExpect(status().isCreated())
          .andExpect(jsonPath("$.length()").value(BOOKING_FIELDS))
          .andExpect(jsonPath("$.price").doesNotExist());
    }
  }

  @Test
  void aFrontDeskBookingIsReturnedWithExactlyItsOriginalFields() throws Exception {
    mockMvc
        .perform(get("/api/bookings/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(BOOKING_FIELDS));
  }

  @Test
  void theFrontDeskCanStillOverfillACabin() throws Exception {
    mockMvc
        .perform(
            post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"cabinId":1,"checkIn":"2027-02-01","checkOut":"2027-02-02","guests":8,
                     "guestName":"A","phone":"1"}
                    """))
        .andExpect(status().isCreated());
  }

  @Test
  void fetchesOneCabin() throws Exception {
    mockMvc
        .perform(get("/api/cabins/2"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Riverside"));
  }

  @Test
  void aDateErrorKeepsItsMessageAndEmptyFields() throws Exception {
    mockMvc
        .perform(
            post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"cabinId":2,"checkIn":"2027-01-02","checkOut":"2027-01-01","guests":1,
                     "guestName":"A","phone":"1"}
                    """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Check-out must be after check-in"))
        .andExpect(jsonPath("$.fields").isEmpty());
  }

  @Test
  void aBodyThatIsNotJsonStillGetsSpringsDefaultHandling() throws Exception {
    mockMvc
        .perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("{oops"))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(""));
  }

  @Test
  void anIdThatIsNotANumberStillGetsSpringsDefaultHandling() throws Exception {
    mockMvc
        .perform(get("/api/bookings/abc"))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(""));
  }
}
