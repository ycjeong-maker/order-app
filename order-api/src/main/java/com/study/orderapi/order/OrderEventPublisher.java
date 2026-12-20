package com.study.orderapi.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * DB 커밋이 성공한 "뒤에만" Kafka로 보내요.
 * (DB 저장이 실패했는데 메시지만 나가는 사고를 막기 위해서)
 *
 * 한계: 커밋 후 Kafka 발행이 실패하면 주문이 PENDING으로 남아요.
 * → 심화 과제: Transactional Outbox 패턴
 */
@Component
public class OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic;

    public OrderEventPublisher(KafkaTemplate<String, Object> kafkaTemplate,
                               @Value("${app.kafka.topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(OrderCreatedEvent event) {
        String key = String.valueOf(event.orderId()); // 같은 주문은 항상 같은 파티션으로
        try {
            kafkaTemplate.send(topic, key, event).whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("주문 이벤트 발행 실패 orderId={} : {}", event.orderId(), ex.getMessage());
                } else {
                    log.info("주문 이벤트 발행 orderId={} partition={} offset={}", event.orderId(),
                            result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                }
            });
        } catch (Exception e) {
            // Kafka가 죽어 있으면 max.block.ms(5초) 뒤 여기로 와요 → APM에서 지연으로 보여요
            log.error("주문 이벤트 발행 실패(브로커 연결 불가) orderId={} : {}", event.orderId(), e.getMessage());
        }
    }
}
