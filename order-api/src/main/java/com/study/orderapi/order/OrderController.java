package com.study.orderapi.order;

import com.study.orderapi.auth.SessionConst;
import com.study.orderapi.order.OrderDtos.CreateOrderRequest;
import com.study.orderapi.order.OrderDtos.OrderResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /** 202 Accepted: "주문 접수됐어요. 처리는 곧 끝나요" */
    @PostMapping
    public ResponseEntity<OrderResponse> create(@RequestAttribute(SessionConst.REQUEST_USER_ID) Long userId,
                                                @Valid @RequestBody CreateOrderRequest request) {
        return ResponseEntity.accepted().body(orderService.create(userId, request));
    }

    @GetMapping
    public List<OrderResponse> listMine(@RequestAttribute(SessionConst.REQUEST_USER_ID) Long userId) {
        return orderService.listMine(userId);
    }

    @GetMapping("/{orderId}")
    public OrderResponse get(@RequestAttribute(SessionConst.REQUEST_USER_ID) Long userId,
                             @PathVariable Long orderId) {
        return orderService.get(userId, orderId);
    }
}
