package com.kakum.lodge.repository;

import com.kakum.lodge.model.IdempotencyRecord;
import java.util.Optional;

/**
 * Remembers which idempotency key made which booking.
 *
 * <p>{@link #findByKey} then {@link #save} is not atomic on its own. {@code
 * GuestBookingService.book} is synchronized and holds that lock across both calls and the booking
 * write between them, so two requests with one key cannot both miss it. A database implementation
 * would use a unique constraint on the key instead.
 */
public interface IdempotencyRepository {

  /** Returns what this key made, if it has been used successfully before. */
  Optional<IdempotencyRecord> findByKey(String key);

  /** Remembers what a key made. */
  void save(IdempotencyRecord idempotencyRecord);
}
