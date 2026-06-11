package com.productapp.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    private String id;
    private String name;
    private BigDecimal price;
    private String imageUrl;
    private LocalDateTime createdAt;

    public static Product create(String name, BigDecimal price, String imageUrl) {
        return Product.builder()
                .id(UUID.randomUUID().toString())
                .name(name)
                .price(price)
                .imageUrl(imageUrl)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
