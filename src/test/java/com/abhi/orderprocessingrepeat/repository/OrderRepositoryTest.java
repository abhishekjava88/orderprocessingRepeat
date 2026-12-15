package com.abhi.orderprocessingrepeat.repository;

import com.abhi.orderprocessingrepeat.model.Order;
import com.abhi.orderprocessingrepeat.model.Status;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

@DataJpaTest
class OrderRepositoryTest {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
     void saveOrderTest(){
        Order order = new Order("Coke", BigDecimal.valueOf(78));
        Order savedOrder = orderRepository.save(order);
        long id = savedOrder.getId();
        entityManager.flush();
        entityManager.clear();

        Order reloadedOrder = orderRepository.findById(id).get();
        assertThat(reloadedOrder.getId()).isNotNull().isNotZero();
        assertThat(reloadedOrder.getStatus()).isEqualTo(Status.PENDING);
        assertThat(reloadedOrder.getUpdatedAt()).isNotNull();
        assertThat(reloadedOrder.getCreatedAt()).isNotNull();

    }

    @Test
     void testStatusIsOverriddenWhileSaving(){
        Order order = new Order("Coke", BigDecimal.valueOf(78));
        order.setStatus(Status.SHIPPED);
        Order savedOrder = orderRepository.save(order);
        assertThat(savedOrder.getStatus()).isEqualTo(Status.PENDING);

    }

    @Test
    void testStatusIsSavedAsString(){
        Order savedOrder = orderRepository.save(new Order("Coke", BigDecimal.valueOf(78)));
        long id = savedOrder.getId();
        entityManager.flush();
        Object status = entityManager
                .createNativeQuery("select status from orders where id = :id")
                .setParameter("id", id)
                .getSingleResult();
        assertThat(status.toString()).isEqualTo(Status.PENDING.name());

    }
    
    @Test
    void testCreatedAtShouldNotChange(){
        Order order = new Order("Coke", BigDecimal.valueOf(78));
        Order savedOrder = orderRepository.save(order);
        Long id = savedOrder.getId();
        entityManager.flush();
        entityManager.clear();

        // read the original back from the DB, so both values we compare come from the DB
        Order loaded = orderRepository.findById(id).orElseThrow();
        Instant originalCreatedAt = loaded.getCreatedAt();

        // change createdAt AND something else, then let dirty checking write it
        loaded.setCreatedAt(originalCreatedAt.minusSeconds(3600));
        loaded.setProduct("Pepsi");
        entityManager.flush();     // UPDATE is sent: look at the SQL, created_at is not in it
        entityManager.clear();

        Order reloaded = orderRepository.findById(id).orElseThrow();
        assertThat(reloaded.getProduct()).isEqualTo("Pepsi");             // the update happened
        assertThat(reloaded.getCreatedAt()).isEqualTo(originalCreatedAt);


    }

    @Test
    void testUpdatedAtShouldChange() throws InterruptedException {
        Order order = new Order("Coke", BigDecimal.valueOf(78));
        Order savedOrder = orderRepository.save(order);
        Long id = savedOrder.getId();
        entityManager.flush();
        entityManager.clear();

        // read the original back from the DB, so both values we compare come from the DB
        Order loaded = orderRepository.findById(id).orElseThrow();
        Instant originalUpdatedAt = loaded.getUpdatedAt();

        //two Instant.now() calls can return the same value and hence wait
        Thread.sleep(10L);
        loaded.setProduct("Pepsi");
        entityManager.flush();     // UPDATE is sent: look at the SQL, updated should be
        entityManager.clear();


        Order reloaded = orderRepository.findById(id).orElseThrow();
        assertThat(reloaded.getProduct()).isEqualTo("Pepsi");             // the update happened
        assertThat(reloaded.getUpdatedAt()).isAfter(originalUpdatedAt);


    }

    @Test
    void productShouldNotSaveforNull(){
        Order order = new Order(null, BigDecimal.valueOf(78));
        assertThatExceptionOfType(DataIntegrityViolationException.class).isThrownBy(()->orderRepository.save(order));

    }
    

}