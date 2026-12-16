package com.abhi.orderprocessingrepeat.integration;

import com.abhi.orderprocessingrepeat.model.Order;
import com.abhi.orderprocessingrepeat.model.Status;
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

        mockMvc.perform(get("/orders/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.product").value("Tea"))
                .andExpect(jsonPath("$.amount").value(5.50));
    }

    @Test
    void missingOrderShouldReturn404() throws Exception {
        mockMvc.perform(get("/orders/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Order %d not found.".formatted(Long.MAX_VALUE)));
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

       mockMvc.perform(put("/orders/{id}", id).contentType(MediaType.APPLICATION_JSON).content(productToUpdate))
                .andExpect(status().isOk())
                .andReturn();

//What i had written
        /*String product = JsonPath.parse(result1.getResponse().getContentAsString()).read("$.product", String.class);
        String status = JsonPath.parse(result1.getResponse().getContentAsString()).read("$.status", String.class);
        BigDecimal amount =  JsonPath.parse(result1.getResponse().getContentAsString()).read("$.amount", BigDecimal.class);*/

/*
The PUT response is built from the Java object the service returned: the managed entity, after the setters ran.
 That object says "Coffee" whether or not the change was ever committed. If dirty checking were broken,
 for example if someone removed @Transactional from updateOrder, this test would still pass.
 */
        Order saved = orderRepository.findById(id).orElseThrow();   // a fresh read from Postgres
        assertThat(saved.getProduct()).isEqualTo("Coffee");
        assertThat(saved.getStatus()).isEqualTo(Status.SHIPPED);
        assertThat(saved.getAmount()).isEqualByComparingTo("20");
    }

    @Test
    void deleteOrderShouldDeleteOrder() throws Exception {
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
         mockMvc.perform(get("/orders/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Order %d not found.".formatted(id)));
    }

}
