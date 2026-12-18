package com.kakum.lodge.controller;

import com.kakum.lodge.dto.CabinRequest;
import com.kakum.lodge.dto.CabinResponse;
import com.kakum.lodge.service.CabinService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** The front desk's cabins. */
@RestController
@RequestMapping("/api/cabins")
public class CabinController {

  private final CabinService service;

  /** Creates the controller. */
  public CabinController(CabinService service) {
    this.service = service;
  }

  /** Lists the cabins. */
  @GetMapping
  public List<CabinResponse> list() {
    return service.list();
  }

  /** Fetches one cabin. */
  @GetMapping("/{id}")
  public CabinResponse get(@PathVariable Long id) {
    return service.get(id);
  }

  /** Adds a cabin. */
  @PostMapping
  public ResponseEntity<CabinResponse> create(@Valid @RequestBody CabinRequest request) {
    CabinResponse created = service.create(request);
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.id())
            .toUri();
    return ResponseEntity.created(location).body(created);
  }

  /** Changes a cabin. */
  @PutMapping("/{id}")
  public CabinResponse update(@PathVariable Long id, @Valid @RequestBody CabinRequest request) {
    return service.update(id, request);
  }

  /** Removes a cabin. */
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    service.delete(id);
    return ResponseEntity.noContent().build();
  }
}
