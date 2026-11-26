package com.workspace.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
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
@RequestMapping("/api/catalog/products")
public class ProductController {
  private final ProductRepository products;

  public ProductController(ProductRepository products) {
    this.products = products;
  }

  @GetMapping
  public List<Product> list() {
    return products.findAllByOrderByCreatedAtDescIdDesc();
  }

  @GetMapping("/{id}")
  public Product get(@PathVariable UUID id) {
    return products.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
  }

  @PostMapping
  public ResponseEntity<Product> create(@Valid @RequestBody CreateProduct request) {
    Product product = products.save(new Product(request.name(), request.price()));
    return ResponseEntity.created(URI.create("/api/catalog/products/" + product.getId())).body(product);
  }

  public record CreateProduct(
      @NotBlank @Size(max = 120) String name,
      @NotNull @DecimalMin("0.01") @Digits(integer = 7, fraction = 2) BigDecimal price) {}
}