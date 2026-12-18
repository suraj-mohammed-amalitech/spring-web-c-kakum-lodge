package com.kakum.lodge.service;

import com.kakum.lodge.dto.CabinRequest;
import com.kakum.lodge.dto.CabinResponse;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.repository.CabinRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/** The front desk's cabins. */
@Service
public class CabinService {

  private final CabinRepository cabins;

  /** Creates the service. */
  public CabinService(CabinRepository cabins) {
    this.cabins = cabins;
  }

  /** Returns every cabin. */
  public List<CabinResponse> list() {
    return cabins.findAll().stream().map(CabinResponse::from).toList();
  }

  /** Returns one cabin, or throws {@link NotFoundException}. */
  public CabinResponse get(Long id) {
    return CabinResponse.from(find(id));
  }

  /** Adds a cabin. */
  public CabinResponse create(CabinRequest request) {
    return CabinResponse.from(cabins.save(toCabin(null, request)));
  }

  /** Changes a cabin. Prices already agreed for bookings do not change. */
  public CabinResponse update(Long id, CabinRequest request) {
    find(id);
    return CabinResponse.from(cabins.save(toCabin(id, request)));
  }

  /** Removes a cabin. */
  public void delete(Long id) {
    find(id);
    cabins.deleteById(id);
  }

  private Cabin find(Long id) {
    return cabins.findById(id).orElseThrow(() -> NotFoundException.cabin(id));
  }

  private Cabin toCabin(Long id, CabinRequest request) {
    return new Cabin(id, request.name(), request.sleeps(), request.nightlyRate());
  }
}
