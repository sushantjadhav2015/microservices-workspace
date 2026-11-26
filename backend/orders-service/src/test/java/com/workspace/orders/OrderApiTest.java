package com.workspace.orders;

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
class OrderApiTest {
  @Autowired private MockMvc mvc;
  @Autowired private JdbcClient jdbc;
  @LocalServerPort private int port;

  @Test
  void createsAndReadsPersistedOrder() throws Exception {
    String customer = "Customer-" + UUID.randomUUID();
    String location = mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
        .content("{\"customer\":\"  " + customer + "  \",\"description\":\"  Office supplies  \",\"quantity\":2}"))
        .andExpect(status().isCreated()).andExpect(jsonPath("$.createdAt").isNotEmpty())
        .andExpect(jsonPath("$", aMapWithSize(5))).andExpect(jsonPath("$.customer").value(customer))
        .andExpect(jsonPath("$.description").value("Office supplies"))
        .andReturn().getResponse().getHeader("Location");
    mvc.perform(get(location)).andExpect(status().isOk()).andExpect(jsonPath("$.customer").value(customer))
        .andExpect(jsonPath("$.quantity").value(2)).andExpect(jsonPath("$.description").value("Office supplies"))
        .andExpect(jsonPath("$.createdAt").isNotEmpty()).andExpect(jsonPath("$", aMapWithSize(5)));
    mvc.perform(get("/api/orders")).andExpect(status().isOk()).andExpect(jsonPath("$[*].customer", hasItem(customer)));
  }

  @Test
  void persistsOrderOverHttp() {
    RestClient client = RestClient.create("http://127.0.0.1:" + port);
    String customer = "HTTP-" + UUID.randomUUID();
    var response = client.post().uri("/api/orders").contentType(MediaType.APPLICATION_JSON)
        .body(Map.of("customer", customer, "description", "HTTP order", "quantity", 2))
        .retrieve().toEntity(String.class);
    String id = JsonPath.parse(response.getBody()).read("$.id", String.class);
    try {
      assertThat(response.getStatusCode().value()).isEqualTo(201);
      assertThat(response.getHeaders().getLocation().toString()).isEqualTo("/api/orders/" + id);
      String persisted = client.get().uri(response.getHeaders().getLocation()).retrieve().body(String.class);
      assertThat(JsonPath.parse(persisted).read("$.customer", String.class)).isEqualTo(customer);
      assertThat(JsonPath.parse(persisted).read("$.description", String.class)).isEqualTo("HTTP order");
      assertThat(JsonPath.parse(persisted).read("$.quantity", Integer.class)).isEqualTo(2);
      assertThat(JsonPath.parse(persisted).read("$.createdAt", String.class)).isNotBlank();
      String orders = client.get().uri("/api/orders").retrieve().body(String.class);
      List<?> persistedIds = JsonPath.parse(orders).read("$[*].id", List.class);
      assertThat(id).isIn(persistedIds);
      assertThat(client.get().uri("/actuator/health").retrieve().toBodilessEntity().getStatusCode().value()).isEqualTo(200);
    } finally {
      jdbc.sql("DELETE FROM orders WHERE id = :id").param("id", UUID.fromString(id)).update();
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
      jdbc.sql("INSERT INTO orders (id, customer, description, quantity, created_at) VALUES (:id, :customer, 'Existing order', 10000, :createdAt)")
          .param("id", UUID.fromString(ids[i])).param("customer", "Existing-" + ids[i])
          .param("createdAt", java.time.OffsetDateTime.parse(i == 2 ? "2099-01-01T00:00:00Z" : "2099-01-02T00:00:00Z"))
          .update();
    }
    mvc.perform(get("/api/orders")).andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(ids[1]))
        .andExpect(jsonPath("$[1].id").value(ids[0]))
        .andExpect(jsonPath("$[2].id").value(ids[2]));
    mvc.perform(get("/api/orders/" + ids[0])).andExpect(status().isOk())
        .andExpect(jsonPath("$.quantity").value(10000))
        .andExpect(jsonPath("$.createdAt").value("2099-01-02T00:00:00Z"))
        .andExpect(jsonPath("$", aMapWithSize(5)));
  }

  @Test
  void rejectsInvalidOrder() throws Exception {
    for (String body : new String[] {"{\"customer\":\" \",\"description\":\"Item\",\"quantity\":1}", "{\"customer\":\"Name\",\"description\":\"Item\",\"quantity\":0}", "{\"customer\":\"Name\",\"description\":\"Item\",\"quantity\":10001}", "{\"customer\":\"Name\",\"description\":\"Item\"}"}) {
      mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(body))
          .andExpect(status().isBadRequest());
    }
  }

  @Test
  void returnsNotFoundForUnknownOrder() throws Exception {
    mvc.perform(get("/api/orders/" + UUID.randomUUID())).andExpect(status().isNotFound());
  }
}