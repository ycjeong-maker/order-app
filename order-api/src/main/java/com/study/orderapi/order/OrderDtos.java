package com.study.orderapi.order;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record CreateOrderRequest(
            @NotNull(message = "상품을 선택해 주세요.") Long productId,
            @NotNull(message = "수량을 입력해 주세요.")
            @Min(value = 1, message = "수량은 1개 이상입니다.")
            @Max(value = 10, message = "수량은 10개까지 가능합니다.")
            Integer quantity) {
    }

    public record OrderResponse(
            Long id,
            Long productId,
            String productName,
            Integer quantity,
            Integer totalPrice,
            OrderStatus status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }
}
