package com.kakum.lodge;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Starts the Kakum Lodge cabins and bookings API. */
@SpringBootApplication
public class LodgeApiApplication {

  /**
   * Runs the API.
   *
   * @param args command-line arguments, passed on to Spring Boot
   */
  public static void main(String[] args) {
    SpringApplication.run(LodgeApiApplication.class, args);
  }
}
