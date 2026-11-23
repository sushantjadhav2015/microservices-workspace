package com.workspace.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ProductRepository {
  private final JdbcClient jdbc;

  public ProductRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  public List<Product> findAll() {
    return jdbc.sql("SELECT id, name, price FROM products ORDER BY created_at DESC, id DESC")
        .query(Product.class).list();
  }

  public Optional<Product> findById(UUID id) {
    return jdbc.sql("SELECT id, name, price FROM products WHERE id = :id")
        .param("id", id).query(Product.class).optional();
  }

  public Product create(String name, BigDecimal price) {
    Product product = new Product(UUID.randomUUID(), name.strip(), price);
    jdbc.sql("INSERT INTO products (id, name, price) VALUES (:id, :name, :price)")
        .param("id", product.id()).param("name", product.name()).param("price", product.price()).update();
    return product;
  }
}