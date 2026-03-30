package com.ecommerce.service;

import com.ecommerce.entity.Cart;
import com.ecommerce.entity.CartItem;
import com.ecommerce.entity.Order;
import com.ecommerce.enums.OrderStatus;
import com.ecommerce.exception.InvalidOrderStateException;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.util.DiscountCalculator;
import com.ecommerce.util.IdGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock OrderRepository orderRepository;
    @Mock CartService cartService;
    @Mock PaymentService paymentService;
    @Mock InventoryService inventoryService;
    @Mock CouponService couponService;
    @Mock FraudService fraudService;
    @Mock ReservationService reservationService;
    @Mock EventService eventService;
    @Mock LoggingService loggingService;
    @Mock IdGenerator idGenerator;
    @Mock DiscountCalculator discountCalculator;
    @InjectMocks OrderService orderService;

    private Order sampleOrder;

    @BeforeEach
    void setUp() {
        sampleOrder = Order.builder()
                .id("ORD-001")
                .userId("user-1")
                .status(OrderStatus.CONFIRMED)
                .totalAmount(new BigDecimal("199.99"))
                .subtotal(new BigDecimal("199.99"))
                .discountAmount(BigDecimal.ZERO)
                .items(new ArrayList<>())
                .build();
    }

    @Test
    @DisplayName("getOrder — returns order when found")
    void getOrder_found() {
        when(orderRepository.findById("ORD-001")).thenReturn(Optional.of(sampleOrder));
        Order result = orderService.getOrder("ORD-001");
        assertThat(result.getId()).isEqualTo("ORD-001");
    }

    @Test
    @DisplayName("getOrder — throws when not found")
    void getOrder_notFound() {
        when(orderRepository.findById("bad-id")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> orderService.getOrder("bad-id"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Order not found");
    }

    @Test
    @DisplayName("cancelOrder — cancels a CONFIRMED order successfully")
    void cancelOrder_success() {
        when(orderRepository.findById("ORD-001")).thenReturn(Optional.of(sampleOrder));
        when(orderRepository.save(any())).thenReturn(sampleOrder);

        Order result = orderService.cancelOrder("ORD-001", "user-1");

        assertThat(result.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        verify(reservationService).releaseAllForOrder("ORD-001");
    }

    @Test
    @DisplayName("cancelOrder — throws when order is already DELIVERED")
    void cancelOrder_invalidState() {
        sampleOrder.setStatus(OrderStatus.DELIVERED);
        when(orderRepository.findById("ORD-001")).thenReturn(Optional.of(sampleOrder));

        assertThatThrownBy(() -> orderService.cancelOrder("ORD-001", "user-1"))
                .isInstanceOf(InvalidOrderStateException.class);
    }

    @Test
    @DisplayName("updateStatus — updates order status")
    void updateStatus_success() {
        when(orderRepository.findById("ORD-001")).thenReturn(Optional.of(sampleOrder));
        when(orderRepository.save(any())).thenReturn(sampleOrder);

        Order result = orderService.updateStatus("ORD-001", OrderStatus.SHIPPED);

        assertThat(sampleOrder.getStatus()).isEqualTo(OrderStatus.SHIPPED);
    }

    @Test
    @DisplayName("getOrdersByUser — delegates to repository")
    void getOrdersByUser() {
        when(orderRepository.findByUserIdOrderByCreatedAtDesc("user-1"))
                .thenReturn(List.of(sampleOrder));
        List<Order> orders = orderService.getOrdersByUser("user-1");
        assertThat(orders).hasSize(1);
    }
}
