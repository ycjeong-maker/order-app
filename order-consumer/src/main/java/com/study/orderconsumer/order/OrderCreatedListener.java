package com.study.orderconsumer.order;

import com.study.orderconsumer.chaos.ConsumerChaos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/** 주문서 꽂이(order-created)에서 주문을 하나씩 꺼내 처리하는 요리사 */
@Component
public class OrderCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(OrderCreatedListener.class);

    private final OrderStatusRepository orderStatusRepository;
    private final ConsumerChaos chaos;

    public OrderCreatedListener(OrderStatusRepository orderStatusRepository, ConsumerChaos chaos) {
        this.orderStatusRepository = orderStatusRepository;
        this.chaos = chaos;
    }

    @KafkaListener(topics = "${app.kafka.topic}", concurrency = "${app.kafka.concurrency}")
    public void onOrderCreated(@Payload OrderCreatedEvent event,
                               @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                               @Header(KafkaHeaders.OFFSET) long offset) throws InterruptedException {
        long started = System.currentTimeMillis();

        chaos.applyDelay();              // 장애 주입: 처리 지연 → consumer lag 증가
        chaos.maybeFail(event.orderId()); // 장애 주입: 처리 실패 → 재시도 → DLT

        int updated = orderStatusRepository.markDone(event.orderId());
        long tookMs = System.currentTimeMillis() - started;

        if (updated == 1) {
            log.info("주문 처리 완료 orderId={} partition={} offset={} tookMs={}",
                    event.orderId(), partition, offset, tookMs);
        } else {
            log.info("이미 처리됐거나 없는 주문(건너뜀) orderId={} partition={} offset={}",
                    event.orderId(), partition, offset);
        }
    }
}
