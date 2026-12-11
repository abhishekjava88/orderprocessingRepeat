package com.abhi.orderprocessingrepeat.service;

import com.abhi.orderprocessingrepeat.exception.OrderNotFoundException;
import com.abhi.orderprocessingrepeat.model.Order;
import com.abhi.orderprocessingrepeat.model.Status;
import com.abhi.orderprocessingrepeat.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderProcessingServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Captor
    private ArgumentCaptor<Order> orderArgumentCaptor;


    @InjectMocks
    private OrderProcessingService orderProcessingService;

    @BeforeEach
    void setUp() {
    }

    @Test
    void getOrderListTest() {
        when(orderRepository.findAll()).thenReturn(List.of(new Order("Coke", BigDecimal.valueOf(78.0)),new Order("Pepsi", BigDecimal.valueOf(55.8))));
        List<Order> actualResult = orderProcessingService.getOrderList();
        assertThat(actualResult)
                .hasSize(2)
                .extracting(Order::getProduct)
                .containsExactlyInAnyOrder("Coke","Pepsi");
    }

    @Test
    void findOrderTest() {
        Order order = new Order("Coke",BigDecimal.valueOf(45));
        order.setId(2l);
        when(orderRepository.findById(2l)).thenReturn(Optional.of(order));
        Order result = orderProcessingService.findOrder(2l);
        assertEquals(order.getId(),result.getId());


    }

    @Test
    void findOrderwhenOrderNotFoundTest() {
        when(orderRepository.findById(2l)).thenReturn(Optional.empty());
        assertThrowsExactly(OrderNotFoundException.class,()->orderProcessingService.findOrder(2l));
    }

    @Test
    void createOrderTest() {
        // 1. Act: Call the method under test
        orderProcessingService.createOrder("Coke",BigDecimal.valueOf(78));

        // 2. Capture: Intercept the argument passed to the mock
        verify(orderRepository).save(orderArgumentCaptor.capture());

        // 3. Assert: Retrieve the captured object and verify its fields
        Order result = orderArgumentCaptor.getValue();
        assertEquals("Coke",result.getProduct());
        assertEquals(BigDecimal.valueOf(78),result.getAmount());
    }

    @Test
    void deleteOrder() {
        when(orderRepository.findById(2l)).thenReturn(Optional.of(new Order("Coke",BigDecimal.valueOf(89))));
        Order result = orderProcessingService.deleteOrder(2l);
        assertEquals(result.getProduct(),"Coke");
    }

    @Test
    void updateOrder() {
        when(orderRepository.findById(2l)).thenReturn(Optional.of(new Order("Coke",BigDecimal.valueOf(89))));
       Order result =  orderProcessingService.updateOrder(2l,"Coke",BigDecimal.valueOf(78), Status.CANCELLED);
        verify(orderRepository,atLeastOnce()).findById(2l);
        assertEquals(result.getAmount(),BigDecimal.valueOf(78));
        assertEquals(result.getStatus(),Status.CANCELLED);
    }
}