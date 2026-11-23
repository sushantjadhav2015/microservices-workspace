package com.workspace.orders;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class OrderRepository {
  private final JdbcClient jdbc;

  public OrderRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  public List<Order> findAll() {
    return jdbc.sql("SELECT id, customer, description, quantity, created_at FROM orders ORDER BY created_at DESC, id DESC")
        .query(Order.class).list();
  }

  public Optional<Order> findById(UUID id) {
    return jdbc.sql("SELECT id, customer, description, quantity, created_at FROM orders WHERE id = :id")
        .param("id", id).query(Order.class).optional();
  }

  public Order create(String customer, String description, int quantity) {
    Order order = new Order(UUID.randomUUID(), customer.strip(), description.strip(), quantity, OffsetDateTime.now(ZoneOffset.UTC));
    jdbc.sql("INSERT INTO orders (id, customer, description, quantity, created_at) VALUES (:id, :customer, :description, :quantity, :createdAt)")
        .param("id", order.id()).param("customer", order.customer()).param("description", order.description())
        .param("quantity", order.quantity()).param("createdAt", order.createdAt()).update();
    return order;
  }
}