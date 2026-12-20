package com.study.orderapi.order;

/**
 * Kafka order-created 토픽으로 나가는 메시지 (JSON).
 * order-consumer에도 같은 모양의 클래스가 있어요.
 */
public record OrderCreatedEvent(
        Long orderId,
        Long userId,
        Long productId,
        Integer quantity,
        String occurredAt) {
}
