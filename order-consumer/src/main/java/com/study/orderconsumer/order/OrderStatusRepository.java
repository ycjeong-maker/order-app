package com.study.orderconsumer.order;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class OrderStatusRepository {

    private final JdbcTemplate jdbcTemplate;

    public OrderStatusRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * PENDING인 주문만 DONE으로 바꿔요.
     * 같은 메시지가 두 번 와도 두 번째는 0건 변경 → 결과가 같아요 (멱등성)
     */
    public int markDone(Long orderId) {
        return jdbcTemplate.update(
                "UPDATE orders SET status = 'DONE' WHERE id = ? AND status = 'PENDING'", orderId);
    }

    public int markFailed(Long orderId) {
        return jdbcTemplate.update(
                "UPDATE orders SET status = 'FAILED' WHERE id = ? AND status = 'PENDING'", orderId);
    }
}
