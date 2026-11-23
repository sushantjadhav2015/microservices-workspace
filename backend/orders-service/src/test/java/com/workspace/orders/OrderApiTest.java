package com.workspace.orders;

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
class OrderApiTest {
  @Autowired private MockMvc mvc;

  @Test
  void createsAndReadsPersistedOrder() throws Exception {
    String customer = "Customer-" + UUID.randomUUID();
    String location = mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
        .content("{\"customer\":\"" + customer + "\",\"description\":\"Office supplies\",\"quantity\":2}"))
        .andExpect(status().isCreated()).andExpect(jsonPath("$.createdAt").isNotEmpty())
        .andReturn().getResponse().getHeader("Location");
    mvc.perform(get(location)).andExpect(status().isOk()).andExpect(jsonPath("$.customer").value(customer))
        .andExpect(jsonPath("$.quantity").value(2));
    mvc.perform(get("/api/orders")).andExpect(status().isOk()).andExpect(jsonPath("$[*].customer", hasItem(customer)));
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