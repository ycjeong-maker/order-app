package com.study.orderapi.product;

public record ProductResponse(Long id, String name, Integer price) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(product.getId(), product.getName(), product.getPrice());
    }
}
