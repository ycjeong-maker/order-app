package com.study.orderconsumer.chaos;

import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** 요리사를 일부러 느리게/실수하게 만드는 스위치 (재시작 없이 API로 변경 가능) */
@Component
public class ConsumerChaos {

    private static final Logger log = LoggerFactory.getLogger(ConsumerChaos.class);

    private volatile long delayMs;
    private volatile double failRate;

    public ConsumerChaos(@Value("${app.chaos.delay-ms}") long delayMs,
                         @Value("${app.chaos.fail-rate}") double failRate) {
        update(delayMs, failRate);
    }

    public void update(long delayMs, double failRate) {
        if (delayMs < 0 || delayMs > 60_000) {
            throw new IllegalArgumentException("delayMs는 0~60000 사이여야 합니다.");
        }
        if (failRate < 0 || failRate > 1) {
            throw new IllegalArgumentException("failRate는 0~1 사이여야 합니다.");
        }
        this.delayMs = delayMs;
        this.failRate = failRate;
        if (delayMs > 0 || failRate > 0) {
            log.warn("[CHAOS] 컨슈머 장애 주입 설정 delayMs={} failRate={}", delayMs, failRate);
        }
    }

    public void applyDelay() throws InterruptedException {
        long d = delayMs;
        if (d > 0) {
            Thread.sleep(d);
        }
    }

    public void maybeFail(Long orderId) {
        if (failRate > 0 && ThreadLocalRandom.current().nextDouble() < failRate) {
            throw new IllegalStateException("[CHAOS] 주문 처리 실패 주입 orderId=" + orderId);
        }
    }

    public long getDelayMs() {
        return delayMs;
    }

    public double getFailRate() {
        return failRate;
    }
}
