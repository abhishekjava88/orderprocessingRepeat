package com.abhi.orderprocessingrepeat.integration;

import com.abhi.orderprocessingrepeat.repository.OrderRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
public class OrderFlowIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    MockMvc mockMvc;
    @Autowired
    OrderRepository orderRepository;

    @Test
    void saveOrderShouldCreateOrder() throws Exception {
        String body = """
        {"product": "Tea", "amount": 5.50}
        """;

      MvcResult result = mockMvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(body))
              .andExpect(status().isCreated())
              .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
              .andReturn();
        Long id = JsonPath.parse(result.getResponse().getContentAsString()).read("$.id", Long.class);
        assertThat(id).isNotNull().isNotZero();

        MvcResult result1 = mockMvc.perform(get("/orders/{id}", id))
                .andExpect(status().isOk())
                .andReturn();
        String product = JsonPath.parse(result1.getResponse().getContentAsString()).read("$.product", String.class);
        assertThat(product).isEqualTo("Tea");
    }

    @Test
    void missingOrderShouldReturn404() throws Exception {
        MvcResult result1 = mockMvc.perform(get("/orders/{id}", 78))
                .andExpect(status().isNotFound())
                .andReturn();
        String message =  JsonPath.parse(result1.getResponse().getContentAsString()).read("$");
        assertThat(message).contains("Order 78 not found");
    }

    @Test
    void updateOrderShouldUpdateOrder() throws Exception {
        String body = """
        {"product": "Tea", "amount": 5}
        """;

        MvcResult result = mockMvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn();
        Long id = JsonPath.parse(result.getResponse().getContentAsString()).read("$.id", Long.class);

        String productToUpdate = """
        {"product": "Coffee", "amount": 20, "status": "SHIPPED"}
        """;

        MvcResult result1 = mockMvc.perform(put("/orders/{id}", id).contentType(MediaType.APPLICATION_JSON).content(productToUpdate))
                .andExpect(status().isOk())
                .andReturn();

        String product = JsonPath.parse(result1.getResponse().getContentAsString()).read("$.product", String.class);
        String status = JsonPath.parse(result1.getResponse().getContentAsString()).read("$.status", String.class);
        BigDecimal amount =  JsonPath.parse(result1.getResponse().getContentAsString()).read("$.amount", BigDecimal.class);
        assertThat(product).isEqualTo("Coffee");
        assertThat(status).isEqualTo("SHIPPED");
        assertThat(amount).isEqualTo(BigDecimal.valueOf(20L));
    }

    @Test
    void deleteOrderShouldDelteOrder() throws Exception {
        String body = """
        {"product": "Tea", "amount": 5.50}
        """;
        //create
        MvcResult result = mockMvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn();
        Long id = JsonPath.parse(result.getResponse().getContentAsString()).read("$.id", Long.class);
        assertThat(id).isNotNull().isNotZero();

        //delete
        mockMvc.perform(delete("/orders/{id}", id))
                .andExpect(status().isOk())
                .andReturn();

        //find
        String expectedMessage = "Order %d not found.".formatted(id);
        MvcResult result1 = mockMvc.perform(get("/orders/{id}", id))
                .andExpect(status().isNotFound())
                .andReturn();
        String message =  JsonPath.parse(result1.getResponse().getContentAsString()).read("$");
        assertThat(message).isEqualTo(expectedMessage);
    }

}
