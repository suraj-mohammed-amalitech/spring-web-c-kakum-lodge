package com.kakum.lodge.model;

import java.time.LocalDate;

/**
 * The nights of a stay.
 *
 * @param checkIn the first night
 * @param checkOut the day the guest leaves
 */
public record Stay(LocalDate checkIn, LocalDate checkOut) {}
