package com.study.orderapi.order;

import com.study.orderapi.common.ApiException;
import com.study.orderapi.order.OrderDtos.CreateOrderRequest;
import com.study.orderapi.order.OrderDtos.OrderResponse;
import com.study.orderapi.product.Product;
import com.study.orderapi.product.ProductRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ApplicationEventPublisher eventPublisher;

    public OrderService(OrderRepository orderRepository,
                        ProductRepository productRepository,
                        ApplicationEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * 1) 주문을 PENDING으로 저장 → 2) DB 커밋이 끝난 뒤 Kafka로 발행 (OrderEventPublisher)
     * 손님에게는 바로 응답하고, 실제 처리는 order-consumer가 비동기로 해요.
     */
    @Transactional
    public OrderResponse create(Long userId, CreateOrderRequest request) {
        Product product = findProduct(request.productId());
        Order order = orderRepository.save(Order.create(userId, product.getId(), request.quantity()));

        eventPublisher.publishEvent(new OrderCreatedEvent(
                order.getId(), userId, product.getId(), order.getQuantity(),
                OffsetDateTime.now().toString()));

        return toResponse(order, product);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long userId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .filter(o -> o.isOwnedBy(userId)) // 남의 주문은 "없음"으로 응답
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "주문을 찾을 수 없습니다."));
        Product product = productRepository.findById(order.getProductId()).orElse(null);
        return toResponse(order, product);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listMine(Long userId) {
        List<Order> orders = orderRepository.findTop20ByUserIdOrderByIdDesc(userId);
        List<Long> productIds = orders.stream().map(Order::getProductId).distinct().toList();
        Map<Long, Product> products = productRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        return orders.stream()
                .map(o -> toResponse(o, products.get(o.getProductId())))
                .toList();
    }

    private Product findProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "상품을 찾을 수 없습니다."));
    }

    private static OrderResponse toResponse(Order order, Product product) {
        String name = product != null ? product.getName() : "(삭제된 상품)";
        Integer total = product != null ? product.getPrice() * order.getQuantity() : null;
        return new OrderResponse(order.getId(), order.getProductId(), name, order.getQuantity(), total,
                order.getStatus(), order.getCreatedAt(), order.getUpdatedAt());
    }
}
