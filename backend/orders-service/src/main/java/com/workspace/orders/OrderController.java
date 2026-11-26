package com.workspace.orders;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
  private final OrderRepository orders;

  public OrderController(OrderRepository orders) {
    this.orders = orders;
  }

  @GetMapping
  public List<Order> list() {
    return orders.findAllByOrderByCreatedAtDescIdDesc();
  }

  @GetMapping("/{id}")
  public Order get(@PathVariable UUID id) {
    return orders.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
  }

  @PostMapping
  public ResponseEntity<Order> create(@Valid @RequestBody CreateOrder request) {
    Order order = orders.save(new Order(request.customer(), request.description(), request.quantity()));
    return ResponseEntity.created(URI.create("/api/orders/" + order.getId())).body(order);
  }

  public record CreateOrder(
      @NotBlank @Size(max = 120) String customer,
      @NotBlank @Size(max = 240) String description,
      @NotNull @Min(1) @Max(10000) Integer quantity) {}
}