package com.abhi.orderprocessingrepeat.controller;

import com.abhi.orderprocessingrepeat.exception.OrderNotFoundException;
import com.abhi.orderprocessingrepeat.model.Order;
import com.abhi.orderprocessingrepeat.model.Status;
import com.abhi.orderprocessingrepeat.service.OrderProcessingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.AdditionalMatchers.cmpEq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.List;



@WebMvcTest(OrderProcessingController.class)
class OrderProcessingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderProcessingService orderProcessingService;

    @Test
    public void findOrderShouldReturnOrder() throws Exception {
        Order order = new Order("Coke", BigDecimal.valueOf(89));
        order.setStatus(Status.PENDING);
        order.setId(2L);
        when(orderProcessingService.findOrder(2L)).thenReturn(order);
        mockMvc.perform(get("/orders/2")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.product").value("Coke"))
                .andExpect(jsonPath("$.id").value(2L))
                .andExpect(jsonPath("$.status").value("PENDING"));

        verify(orderProcessingService,atLeastOnce()).findOrder(2L);
    }

    @Test
    public void shouldReturnAllOrder() throws Exception {
        Order order = new Order("Coke", BigDecimal.valueOf(89));
        order.setStatus(Status.PENDING);
        order.setId(2L);

        Order order1 = new Order("Pepsi", BigDecimal.valueOf(78));
        order1.setStatus(Status.PENDING);
        order1.setId(3L);

        when(orderProcessingService.getOrderList()).thenReturn(List.of(order,order1));

        mockMvc.perform(get("/orders")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                        .andExpect(jsonPath("$.length()").value(2))
                                .andExpect(jsonPath("$[0].product").value("Coke"));

        verify(orderProcessingService).getOrderList();
    }

    @Test
    public void findOrderShouldNotReturnAndThrowsException() throws Exception {

        when(orderProcessingService.findOrder(2L)).thenThrow(new OrderNotFoundException("Order 2 not found"));
        mockMvc.perform(get("/orders/2")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Order 2 not found")));
        verify(orderProcessingService,atLeastOnce()).findOrder(2L);
    }

   @Test
    public void orderShouldCreate() throws Exception{
       Order order = new Order("Tea", BigDecimal.valueOf(5.50));
       order.setStatus(Status.PENDING);
       order.setId(2L);
        when(orderProcessingService.createOrder(eq("Tea"),cmpEq(new BigDecimal("5.5")))).thenReturn(order);

       String body = """
        {"product": "Tea", "amount": 5.50}
        """;

       mockMvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(body))
               .andExpect(status().isCreated())
               .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$.product").value("Tea"))
               .andExpect(jsonPath("$.amount").value(5.50))
               .andExpect(jsonPath("$.status").value("PENDING"));

       verify(orderProcessingService).createOrder(eq("Tea"),cmpEq(new BigDecimal("5.5")));
   }

    @Test
    public void orderShouldDelete() throws Exception{
        Order order = new Order("Tea", BigDecimal.valueOf(5.50));
        order.setStatus(Status.PENDING);
        order.setId(2L);
        when(orderProcessingService.deleteOrder(2L)).thenReturn(order);

        mockMvc.perform(delete("/orders/2")
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.product").value("Tea"))
                .andExpect(jsonPath("$.amount").value(5.50))
                .andExpect(jsonPath("$.status").value("PENDING"));

        verify(orderProcessingService).deleteOrder(2L);
    }

    @Test
    public void orderShouldUpdate() throws Exception{
        Order order = new Order("Coke", BigDecimal.valueOf(78));
        order.setStatus(Status.SHIPPED);
        order.setId(2L);

        when(orderProcessingService.updateOrder(2L,"Coke",BigDecimal.valueOf(78),Status.SHIPPED)).thenReturn(order);

        String body = """
        {"product": "Coke", "amount": 78, "status": "SHIPPED"}
        """;

        mockMvc.perform(put("/orders/2").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.product").value("Coke"))
                .andExpect(jsonPath("$.amount").value(78))
                .andExpect(jsonPath("$.status").value("SHIPPED"));

        verify(orderProcessingService).updateOrder(2L,"Coke",BigDecimal.valueOf(78),Status.SHIPPED);
    }
}