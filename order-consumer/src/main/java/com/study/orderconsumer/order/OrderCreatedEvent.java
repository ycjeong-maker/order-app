package com.study.orderconsumer.order;

/** order-api가 보내는 Kafka 메시지와 같은 모양 */
public record OrderCreatedEvent(
        Long orderId,
        Long userId,
        Long productId,
        Integer quantity,
        String occurredAt) {
}
