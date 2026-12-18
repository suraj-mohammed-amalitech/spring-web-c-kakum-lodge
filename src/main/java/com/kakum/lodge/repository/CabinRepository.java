package com.kakum.lodge.repository;

import com.kakum.lodge.model.Cabin;
import java.util.List;
import java.util.Optional;

/** Stores the cabins. */
public interface CabinRepository {

  /** Returns every cabin, ordered by id. */
  List<Cabin> findAll();

  /** Returns the cabin with this id, if there is one. */
  Optional<Cabin> findById(Long id);

  /** Returns true if there is a cabin with this id. */
  boolean existsById(Long id);

  /** Saves a cabin, giving it an id if it has none, and returns it as saved. */
  Cabin save(Cabin cabin);

  /** Removes the cabin with this id, if there is one. */
  void deleteById(Long id);
}
