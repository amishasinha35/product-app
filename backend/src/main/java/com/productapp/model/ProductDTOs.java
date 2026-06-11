package com.productapp.model;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

public class ProductDTOs {

    // ── Request: Add Product ─────────────────────────────────────────────────
    @Data
    public static class AddProductRequest {
        // Validated inline via @Validated on the controller method params
    }

    // ── Response: Single Product ─────────────────────────────────────────────
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductResponse {
        private String id;
        private String name;
        private BigDecimal price;
        private String imageUrl;
        private String createdAt;
    }

    // ── Request: Fetch prices for a list of products ─────────────────────────
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PriceFetchRequest {
        @NotNull(message = "productNames must not be null")
        @NotEmpty(message = "productNames must contain at least one entry")
        private List<
            @NotBlank(message = "Each product name must not be blank")
            @Size(min = 10, max = 100, message = "Each product name must be between 10 and 100 characters")
            String> productNames;
    }

    // ── Response: Price result per product ───────────────────────────────────
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PriceResult {
        private String productName;
        private BigDecimal fetchedPrice;
        private String currency;
        private String source;
        private String status;   // SUCCESS | ERROR
        private String error;
    }

    // ── Response: Batch price fetch ──────────────────────────────────────────
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BatchPriceResponse {
        private int totalRequested;
        private int totalSucceeded;
        private int totalFailed;
        private List<PriceResult> results;
    }
}
