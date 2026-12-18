package com.kakum.lodge.repository;

import com.kakum.lodge.model.Cabin;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

/** Keeps the cabins in memory, starting with the lodge's three cabins. */
@Repository
public class InMemoryCabinRepository implements CabinRepository {

  private static final List<Cabin> LODGE_CABINS =
      List.of(
          new Cabin(null, "Canopy", 2, new BigDecimal("650.00")),
          new Cabin(null, "Riverside", 4, new BigDecimal("900.00")),
          new Cabin(null, "Forest Family", 6, new BigDecimal("1200.00")));

  private final Map<Long, Cabin> store = new ConcurrentHashMap<>();
  private final AtomicLong sequence = new AtomicLong();

  /** Creates the repository holding the lodge's cabins. */
  public InMemoryCabinRepository() {
    LODGE_CABINS.forEach(this::store);
  }

  @Override
  public List<Cabin> findAll() {
    return store.values().stream().sorted(Comparator.comparing(Cabin::id)).toList();
  }

  @Override
  public Optional<Cabin> findById(Long id) {
    return Optional.ofNullable(store.get(id));
  }

  @Override
  public boolean existsById(Long id) {
    return store.containsKey(id);
  }

  @Override
  public Cabin save(Cabin cabin) {
    return store(cabin);
  }

  @Override
  public void deleteById(Long id) {
    store.remove(id);
  }

  private Cabin store(Cabin cabin) {
    Cabin saved = cabin.id() == null ? cabin.withId(sequence.incrementAndGet()) : cabin;
    store.put(saved.id(), saved);
    return saved;
  }
}
