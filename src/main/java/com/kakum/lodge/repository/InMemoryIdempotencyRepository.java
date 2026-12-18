package com.kakum.lodge.repository;

import com.kakum.lodge.model.IdempotencyRecord;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/** Keeps idempotency keys in memory, for as long as the application runs. */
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
