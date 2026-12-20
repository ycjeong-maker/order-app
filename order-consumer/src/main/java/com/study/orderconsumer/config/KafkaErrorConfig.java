package com.study.orderconsumer.config;

import com.study.orderconsumer.order.OrderCreatedEvent;
import com.study.orderconsumer.order.OrderStatusRepository;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * 처리 실패 시: 1초 간격으로 2번 더 시도 → 그래도 실패하면
 * 1) 메시지를 order-created.DLT(실패 보관함)로 옮기고 2) 주문을 FAILED로 표시
 */
@Configuration
public class KafkaErrorConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaErrorConfig.class);

    @Bean
    public NewTopic deadLetterTopic(@Value("${app.kafka.topic}") String topic,
                                    @Value("${app.kafka.dlt-replicas}") int replicas) {
        return TopicBuilder.name(topic + ".DLT").partitions(1).replicas(replicas).build();
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> kafkaTemplate,
                                                 OrderStatusRepository orderStatusRepository) {
        DeadLetterPublishingRecoverer toDlt = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (record, ex) -> new TopicPartition(record.topic() + ".DLT", -1));

        DefaultErrorHandler handler = new DefaultErrorHandler((record, ex) -> {
            toDlt.accept(record, ex);
            if (record.value() instanceof OrderCreatedEvent event) {
                orderStatusRepository.markFailed(event.orderId());
                log.error("주문 처리 최종 실패 → DLT 이동, FAILED 처리 orderId={} 원인={}",
                        event.orderId(), ex.getMessage());
            } else {
                log.error("읽을 수 없는 메시지 → DLT 이동 offset={} 원인={}", record.offset(), ex.getMessage());
            }
        }, new FixedBackOff(1000L, 2L));
        return handler;
    }
}
