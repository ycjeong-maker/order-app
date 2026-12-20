package com.study.orderconsumer.chaos;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 예) 처리 지연 3초:   POST http://localhost:8081/chaos?delayMs=3000&failRate=0
 *     정상 복구:       POST http://localhost:8081/chaos?delayMs=0&failRate=0
 */
@RestController
@RequestMapping("/chaos")
public class ConsumerChaosController {

    private final ConsumerChaos chaos;

    public ConsumerChaosController(ConsumerChaos chaos) {
        this.chaos = chaos;
    }

    @GetMapping
    public Map<String, Object> current() {
        return Map.of("delayMs", chaos.getDelayMs(), "failRate", chaos.getFailRate());
    }

    @PostMapping
    public Map<String, Object> update(@RequestParam(defaultValue = "0") long delayMs,
                                      @RequestParam(defaultValue = "0") double failRate) {
        chaos.update(delayMs, failRate);
        return current();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
    }
}
