package com.abhi.orderprocessingrepeat.service;

import com.abhi.orderprocessingrepeat.exception.OrderNotFoundException;
import com.abhi.orderprocessingrepeat.model.Order;
import com.abhi.orderprocessingrepeat.model.Status;
import com.abhi.orderprocessingrepeat.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderProcessingServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Captor
    private ArgumentCaptor<Order> orderArgumentCaptor;


    @InjectMocks
    private OrderProcessingService orderProcessingService;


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
        order.setId(2L);
        when(orderRepository.findById(2L)).thenReturn(Optional.of(order));
        Order result = orderProcessingService.findOrder(2L);
        assertThat(result).isSameAs(order);

    }

    @Test
    void findOrderwhenOrderNotFoundTest() {
        when(orderRepository.findById(2L)).thenReturn(Optional.empty());
        assertThatExceptionOfType(OrderNotFoundException.class).isThrownBy(()->orderProcessingService.findOrder(2L)).withMessageContaining("2");
    }

    @Test
    void createOrderTest() {
        // 1. Act: Call the method under test
        Order savedOrder = new Order("Coke",BigDecimal.valueOf(78));
        when(orderRepository.save(any())).thenReturn(savedOrder);
        Order dbOrder = orderProcessingService.createOrder("Coke",BigDecimal.valueOf(78));

        assertThat(dbOrder).isSameAs(savedOrder);
        // 2. Capture: Intercept the argument passed to the mock
        verify(orderRepository).save(orderArgumentCaptor.capture());

        // 3. Assert: Retrieve the captured object and verify its fields
        Order result = orderArgumentCaptor.getValue();
        assertThat(result.getProduct()).isEqualTo("Coke");
        assertThat(result.getAmount()).isEqualByComparingTo(BigDecimal.valueOf(78));


    }

    @Test
    void deleteOrder_deletesLoadedOrder() {
        Order order = new Order("Coke", BigDecimal.valueOf(45));
        order.setId(2L);

        when(orderRepository.findById(2L)).thenReturn(Optional.of(order));
        orderProcessingService.deleteOrder(2L);
        verify(orderRepository,atLeastOnce()).delete(order);

    }

    @Test
    void deleteOrder_whenMissing_throwsAndDoesNotDelete() {
        assertThatExceptionOfType(OrderNotFoundException.class).isThrownBy(()->orderProcessingService.deleteOrder(2L)).withMessageContaining("2");
        verify(orderRepository,never()).delete(any());
    }

    @Test
    void updateOrder_changesFieldsWithoutCallingSave() {
        when(orderRepository.findById(2L)).thenReturn(Optional.of(new Order("Coke",BigDecimal.valueOf(89))));
       Order result =  orderProcessingService.updateOrder(2L,"Pepsi",BigDecimal.valueOf(78), Status.CANCELLED);
        assertThat(result.getAmount()).isEqualByComparingTo(BigDecimal.valueOf(78));
        assertThat(result.getStatus()).isEqualTo(Status.CANCELLED);
        assertThat(result.getProduct()).isEqualTo("Pepsi");
        verify(orderRepository, never()).save(any());
    }
}