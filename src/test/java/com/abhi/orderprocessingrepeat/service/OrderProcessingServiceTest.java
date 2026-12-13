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
public class OrderProcessingServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderProcessingService orderProcessingService;

    @Captor
    private ArgumentCaptor<Order> orderArgumentCaptor;


    @Test
    public void shouldReturnListOfOrders(){
        when(orderRepository.findAll()).thenReturn(List.of(new Order("Pepsi", BigDecimal.valueOf(78)), new Order("Coke", BigDecimal.valueOf(85))));
        List<Order> results = orderProcessingService.getOrderList();
        assertThat(results).hasSize(2)
                .extracting(Order::getProduct)
                .contains("Pepsi","Coke");
    }

    @Test
    public void shouldReturnSearchedOrder(){
        Order order = new Order("Coke", BigDecimal.valueOf(78));
        order.setId(2L);

        when(orderRepository.findById(2L)).thenReturn(Optional.of(order));
        Order result = orderProcessingService.findOrder(2L);

        assertThat(result).isEqualTo(order);
    }

    @Test
     void shouldThrowExceptionWhenOrderNotFound(){
        when(orderRepository.findById(2L)).thenReturn(Optional.empty());
        assertThatExceptionOfType(OrderNotFoundException.class).isThrownBy(()->orderProcessingService.findOrder(2L)).withMessageContaining("Order 2 not found");
    }

    @Test
     void shouldThrowExceptionWhenOrderToDeleteNotFound(){
        when(orderRepository.findById(2L)).thenReturn(Optional.empty());
        assertThatExceptionOfType(OrderNotFoundException.class).isThrownBy(()->orderProcessingService.deleteOrder(2L)).withMessageContaining("Order 2 not found");
        verify(orderRepository,never()).delete(any());
    }

    @Test
     void shouldDeleteOrder(){
        Order order = new Order("Coke", BigDecimal.valueOf(78));
        order.setId(2L);
        when(orderRepository.findById(2L)).thenReturn(Optional.of(order));
        Order deletedOrder = orderProcessingService.deleteOrder(2L);
        verify(orderRepository,atLeastOnce()).delete(order);
        assertThat(deletedOrder).isEqualTo(order);
    }

    @Test
    void createOrder_savesOrderWithGivenProductAndAmount() {
        orderProcessingService.createOrder("Coke", BigDecimal.valueOf(78));
        verify(orderRepository).save(orderArgumentCaptor.capture());
        Order saved = orderArgumentCaptor.getValue();
        assertThat(saved.getProduct()).isEqualTo("Coke");
        assertThat(saved.getAmount()).isEqualByComparingTo("78");
    }

    @Test
    void createOrder_returnsWhatRepositorySaved() {
        Order savedOrder = new Order("Coke", BigDecimal.valueOf(78));
        savedOrder.setId(10L);
        when(orderRepository.save(any())).thenReturn(savedOrder);

        Order result = orderProcessingService.createOrder("Coke", BigDecimal.valueOf(78));

        assertThat(result).isSameAs(savedOrder);
    }

    @Test
    void updateOrder_changesFieldsWithoutCallingSave() {
        Order existingOrder = new Order("Pepsi",BigDecimal.valueOf(45));
        existingOrder.setId(2L);
        existingOrder.setStatus(Status.PENDING);

        when(orderRepository.findById(2L)).thenReturn(Optional.of(existingOrder));
        Order updatedOrder = orderProcessingService.updateOrder(2L,"Coke",BigDecimal.valueOf(74), Status.SHIPPED);

        assertThat(updatedOrder.getProduct()).isEqualTo("Coke");
        assertThat(updatedOrder.getAmount()).isEqualByComparingTo(BigDecimal.valueOf(74));
        assertThat(updatedOrder.getStatus()).isEqualTo(Status.SHIPPED);
        verify(orderRepository, never()).save(any());
    }
}
