package com.study.orderapi.order;

public enum OrderStatus {
    /** 주문 접수됨 (Kafka에 발행, 처리 대기) */
    PENDING,
    /** order-consumer가 처리 완료 */
    DONE,
    /** 재시도 후에도 처리 실패 (DLT로 이동) */
    FAILED
}
