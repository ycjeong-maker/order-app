package com.study.orderapi.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.study.orderapi.common.ApiException;
import com.study.orderapi.order.OrderDtos.CreateOrderRequest;
import com.study.orderapi.order.OrderDtos.OrderResponse;
import com.study.orderapi.product.Product;
import com.study.orderapi.product.ProductRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

class OrderServiceTest {

    private OrderRepository orderRepository;
    private ProductRepository productRepository;
    private ApplicationEventPublisher eventPublisher;
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderRepository = mock(OrderRepository.class);
        productRepository = mock(ProductRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        orderService = new OrderService(orderRepository, productRepository, eventPublisher);
    }

    @Test
    void 주문하면_PENDING으로_저장되고_이벤트가_발행된다() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(new Product("아메리카노", 3000)));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.create(7L, new CreateOrderRequest(1L, 2));

        assertThat(response.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(response.totalPrice()).isEqualTo(6000);

        ArgumentCaptor<OrderCreatedEvent> captor = ArgumentCaptor.forClass(OrderCreatedEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertThat(captor.getValue().userId()).isEqualTo(7L);
        assertThat(captor.getValue().quantity()).isEqualTo(2);
    }

    @Test
    void 없는_상품을_주문하면_404이고_저장하지_않는다() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.create(7L, new CreateOrderRequest(99L, 1)))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.NOT_FOUND);
        verify(orderRepository, never()).save(any());
    }
}
