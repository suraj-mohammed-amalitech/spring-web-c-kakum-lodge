package com.kakum.lodge.model;

/**
 * The people staying.
 *
 * @param guests how many people stay
 * @param guestName the guest who made the booking
 * @param phone how to reach that guest
 */
public record Party(int guests, String guestName, String phone) {}
