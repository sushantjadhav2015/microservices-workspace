package com.workspace.catalog;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "server.address=127.0.0.1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductApiTest {
  @Autowired private MockMvc mvc;
  @Autowired private JdbcClient jdbc;
  @LocalServerPort private int port;

  @Test
  void createsAndReadsPersistedProduct() throws Exception {
    String name = "Headphones-" + UUID.randomUUID();
    String location = mvc.perform(post("/api/catalog/products").contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\":\"  " + name + "  \",\"price\":9999999.99}"))
        .andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNotEmpty())
        .andExpect(jsonPath("$", aMapWithSize(3))).andExpect(jsonPath("$.name").value(name))
        .andExpect(jsonPath("$.price").value(9999999.99))
        .andReturn().getResponse().getHeader("Location");
    mvc.perform(get(location)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value(name))
        .andExpect(jsonPath("$.price").value(9999999.99))
        .andExpect(jsonPath("$", aMapWithSize(3)));
    mvc.perform(get("/api/catalog/products")).andExpect(status().isOk()).andExpect(jsonPath("$[*].name", hasItem(name)));
  }

  @Test
  void persistsProductOverHttp() {
    RestClient client = RestClient.create("http://127.0.0.1:" + port);
    String name = "HTTP-" + UUID.randomUUID();
    var response = client.post().uri("/api/catalog/products")
        .contentType(MediaType.APPLICATION_JSON).body(Map.of("name", name, "price", 49.95))
        .retrieve().toEntity(String.class);
    String id = JsonPath.parse(response.getBody()).read("$.id", String.class);
    try {
      assertThat(response.getStatusCode().value()).isEqualTo(201);
      assertThat(response.getHeaders().getLocation().toString()).isEqualTo("/api/catalog/products/" + id);
      String persisted = client.get().uri(response.getHeaders().getLocation()).retrieve().body(String.class);
      assertThat(JsonPath.parse(persisted).read("$.name", String.class)).isEqualTo(name);
      assertThat(JsonPath.parse(persisted).read("$.price", Double.class)).isEqualTo(49.95);
      String products = client.get().uri("/api/catalog/products").retrieve().body(String.class);
      List<?> persistedIds = JsonPath.parse(products).read("$[*].id", List.class);
      assertThat(id).isIn(persistedIds);
      assertThat(client.get().uri("/actuator/health").retrieve().toBodilessEntity().getStatusCode().value()).isEqualTo(200);
    } finally {
      jdbc.sql("DELETE FROM products WHERE id = :id").param("id", UUID.fromString(id)).update();
    }
  }

  @Test
  @Transactional
  void readsExistingRowsInNewestFirstOrderWithIdTieBreaker() throws Exception {
    String prefix = UUID.randomUUID().toString().substring(0, 24);
    String[] ids = {
        prefix + "000000000001",
        prefix + "000000000002",
        prefix + "000000000003"
    };
    for (int i = 0; i < ids.length; i++) {
      jdbc.sql("INSERT INTO products (id, name, price, created_at) VALUES (:id, :name, 0.01, :createdAt)")
          .param("id", UUID.fromString(ids[i])).param("name", "Existing-" + ids[i])
          .param("createdAt", java.time.OffsetDateTime.parse(i == 2 ? "2099-01-01T00:00:00Z" : "2099-01-02T00:00:00Z"))
          .update();
    }
    mvc.perform(get("/api/catalog/products")).andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(ids[1]))
        .andExpect(jsonPath("$[1].id").value(ids[0]))
        .andExpect(jsonPath("$[2].id").value(ids[2]));
    mvc.perform(get("/api/catalog/products/" + ids[0])).andExpect(status().isOk())
        .andExpect(jsonPath("$.price").value(0.01))
        .andExpect(jsonPath("$", aMapWithSize(3)));
  }

  @Test
  void rejectsInvalidProduct() throws Exception {
    for (String body : new String[] {"{\"name\":\" \",\"price\":1}", "{\"name\":\"Item\",\"price\":-1}", "{\"name\":\"Item\",\"price\":1.001}", "{\"name\":\"Item\"}"}) {
      mvc.perform(post("/api/catalog/products").contentType(MediaType.APPLICATION_JSON).content(body))
          .andExpect(status().isBadRequest());
    }
  }

  @Test
  void returnsNotFoundForUnknownProduct() throws Exception {
    mvc.perform(get("/api/catalog/products/" + UUID.randomUUID())).andExpect(status().isNotFound());
  }
}