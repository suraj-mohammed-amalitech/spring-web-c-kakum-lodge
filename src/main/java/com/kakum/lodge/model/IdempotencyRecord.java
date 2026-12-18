package com.kakum.lodge.model;

/**
 * Ties an idempotency key to the booking it made.
 *
 * @param key the key the client sent
 * @param booking the booking exactly as it was created, which is what a retry gets back
 */
public record IdempotencyRecord(String key, Booking booking) {}
