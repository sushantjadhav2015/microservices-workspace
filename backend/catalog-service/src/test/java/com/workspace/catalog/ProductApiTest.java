package com.workspace.catalog;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductApiTest {
  @Autowired private MockMvc mvc;

  @Test
  void createsAndReadsPersistedProduct() throws Exception {
    String name = "Headphones-" + UUID.randomUUID();
    String location = mvc.perform(post("/api/catalog/products").contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\":\"" + name + "\",\"price\":49.95}"))
        .andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNotEmpty())
        .andReturn().getResponse().getHeader("Location");
    mvc.perform(get(location)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value(name))
        .andExpect(jsonPath("$.price").value(49.95));
    mvc.perform(get("/api/catalog/products")).andExpect(status().isOk()).andExpect(jsonPath("$[*].name", hasItem(name)));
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