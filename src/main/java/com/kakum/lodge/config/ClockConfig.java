package com.kakum.lodge.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Provides the clock, so tests can fix "today". */
@Configuration
public class ClockConfig {

  private static final ZoneId LODGE_TIME_ZONE = ZoneId.of("Africa/Accra");

  /** Returns a clock in the lodge's time zone, so "today" is today at the lodge. */
  @Bean
  public Clock clock() {
    return Clock.system(LODGE_TIME_ZONE);
  }
}
