package com.payment.processor.service;

import com.payment.processor.entity.Order;
import com.payment.processor.entity.OrderStatus;
import com.payment.processor.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    
    @Mock
    private OrderRepository orderRepository;
    
    @InjectMocks
    private OrderService orderService;
    
    private String customerId;
    private BigDecimal amount;
    
    @BeforeEach
    void setUp() {
        customerId = "customer123";
        amount = new BigDecimal("100.00");
    }
    
    @Test
    void testCreateOrder_Success() {
        // Arrange
        Order order = Order.builder()
                .id(UUID.randomUUID())
                .orderNumber("ORD-123")
                .customerId(customerId)
                .totalAmount(amount)
                .currency("USD")
                .status(OrderStatus.PENDING)
                .build();
        
        when(orderRepository.save(any(Order.class))).thenReturn(order);
        
        // Act
        Order result = orderService.createOrder(customerId, amount, "USD");
        
        // Assert
        assertNotNull(result);
        assertEquals(customerId, result.getCustomerId());
        assertEquals(amount, result.getTotalAmount());
        assertEquals(OrderStatus.PENDING, result.getStatus());
        verify(orderRepository).save(any(Order.class));
    }
    
    @Test
    void testUpdateOrderStatus_Success() {
        // Arrange
        UUID orderId = UUID.randomUUID();
        Order order = Order.builder()
                .id(orderId)
                .orderNumber("ORD-123")
                .customerId(customerId)
                .totalAmount(amount)
                .status(OrderStatus.PENDING)
                .build();
        
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenReturn(order);
        
        // Act
        Order result = orderService.updateOrderStatus(orderId, OrderStatus.COMPLETED);
        
        // Assert
        assertNotNull(result);
        assertEquals(OrderStatus.COMPLETED, result.getStatus());
        verify(orderRepository).findById(orderId);
        verify(orderRepository).save(order);
    }
    
    @Test
    void testGetOrderById_Success() {
        // Arrange
        UUID orderId = UUID.randomUUID();
        Order order = Order.builder()
                .id(orderId)
                .orderNumber("ORD-123")
                .customerId(customerId)
                .totalAmount(amount)
                .build();
        
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        
        // Act
        Order result = orderService.getOrderById(orderId);
        
        // Assert
        assertNotNull(result);
        assertEquals(orderId, result.getId());
        verify(orderRepository).findById(orderId);
    }
    
    @Test
    void testGetOrderById_NotFound() {
        // Arrange
        UUID orderId = UUID.randomUUID();
        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());
        
        // Act & Assert
        assertThrows(RuntimeException.class, () -> orderService.getOrderById(orderId));
    }
}

