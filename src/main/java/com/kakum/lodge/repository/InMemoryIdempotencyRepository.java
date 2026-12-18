package com.kakum.lodge.repository;

import com.kakum.lodge.model.IdempotencyRecord;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * Keeps idempotency keys in memory, for as long as the application runs. Only a successful booking
 * stores a key, so the store grows no faster than bookings are made. A database implementation
 * should let keys expire after at least 24 hours.
 */
@Repository
public class InMemoryIdempotencyRepository implements IdempotencyRepository {

  private final Map<String, IdempotencyRecord> store = new ConcurrentHashMap<>();

  @Override
  public Optional<IdempotencyRecord> findByKey(String key) {
    return Optional.ofNullable(store.get(key));
  }

  @Override
  public void save(IdempotencyRecord idempotencyRecord) {
    store.put(idempotencyRecord.key(), idempotencyRecord);
  }
}
