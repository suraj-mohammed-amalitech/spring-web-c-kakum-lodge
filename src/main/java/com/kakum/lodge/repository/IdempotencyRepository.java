package com.kakum.lodge.repository;

import com.kakum.lodge.model.IdempotencyRecord;
import java.util.Optional;

/** Remembers which idempotency key made which booking. */
public interface IdempotencyRepository {

  /** Returns what this key made, if it has been used successfully before. */
  Optional<IdempotencyRecord> findByKey(String key);

  /** Remembers what a key made. */
  void save(IdempotencyRecord idempotencyRecord);
}
