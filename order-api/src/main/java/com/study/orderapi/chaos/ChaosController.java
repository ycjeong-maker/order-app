package com.study.orderapi.chaos;

import com.study.orderapi.common.ApiException;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 모니터링 실습용 장애 주입 API. 운영에서는 CHAOS_ENABLED=false 로 끄면 이 API 자체가 사라져요.
 */
@RestController
@RequestMapping("/api/chaos")
@ConditionalOnProperty(name = "app.chaos.enabled", havingValue = "true")
public class ChaosController {

    private static final Logger log = LoggerFactory.getLogger(ChaosController.class);
    private static final long MAX_MS = 10_000;

    private final JdbcTemplate jdbcTemplate;

    public ChaosController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** 응답 지연: p95 latency 그래프를 튀게 만들어요 */
    @GetMapping("/slow")
    public Map<String, Object> slow(@RequestParam(defaultValue = "2000") long ms) throws InterruptedException {
        long sleep = clamp(ms);
        log.warn("[CHAOS] 응답 지연 {}ms", sleep);
        Thread.sleep(sleep);
        return Map.of("chaos", "slow", "sleptMs", sleep);
    }

    /** 확률적 500 에러: 에러율 그래프를 올려요 (rate=0.5 → 50%) */
    @GetMapping("/error")
    public Map<String, Object> error(@RequestParam(defaultValue = "1.0") double rate) {
        if (ThreadLocalRandom.current().nextDouble() < rate) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "CHAOS_ERROR", "[CHAOS] 의도적으로 발생시킨 오류입니다.");
        }
        return Map.of("chaos", "error", "result", "이번엔 통과");
    }

    /** DB 슬로우 쿼리: APM에서 "DB 구간이 느리다"를 확인하는 용도 */
    @GetMapping("/db-slow")
    public Map<String, Object> dbSlow(@RequestParam(defaultValue = "2") int seconds) {
        int sec = (int) Math.min(Math.max(seconds, 1), MAX_MS / 1000);
        log.warn("[CHAOS] DB 슬로우 쿼리 {}초", sec);
        jdbcTemplate.queryForObject("SELECT SLEEP(?)", Integer.class, sec);
        return Map.of("chaos", "db-slow", "seconds", sec);
    }

    /** CPU 부하: Metricbeat 리소스 그래프를 올려요 */
    @GetMapping("/cpu")
    public Map<String, Object> cpu(@RequestParam(defaultValue = "3000") long ms) {
        long duration = clamp(ms);
        log.warn("[CHAOS] CPU 부하 {}ms", duration);
        long end = System.currentTimeMillis() + duration;
        double x = 0;
        while (System.currentTimeMillis() < end) {
            x += Math.sqrt(ThreadLocalRandom.current().nextDouble());
        }
        return Map.of("chaos", "cpu", "busyMs", duration, "noise", (long) x);
    }

    private static long clamp(long ms) {
        return Math.min(Math.max(ms, 0), MAX_MS);
    }
}
