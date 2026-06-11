package com.productapp.controller;

import com.productapp.model.ProductDTOs.*;
import com.productapp.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Validated                          // enables constraint processing on @RequestParam
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    // ── POST /api/products ────────────────────────────────────────────────────
    // Accepts multipart/form-data with: name (10-100 chars), price (> 0), image
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductResponse> addProduct(

            @RequestParam("name")
            @NotBlank(message = "Product name must not be blank")
            @Size(min = 10, max = 100,
                  message = "Product name must be between 10 and 100 characters")
            String name,

            @RequestParam("price")
            @NotNull(message = "Price must not be null")
            @DecimalMin(value = "0.01", inclusive = true,
                        message = "Price must be greater than 0")
            @Digits(integer = 10, fraction = 2,
                    message = "Price must have at most 10 integer digits and 2 decimal places")
            BigDecimal price,

            @RequestParam("image")
            @NotNull(message = "Product image must not be null")
            MultipartFile image) {

        try {
            if (image.isEmpty()) {
                throw new IllegalArgumentException("Product image file must not be empty");
            }

            ProductResponse response = productService.addProduct(name, price, image);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException ex) {
            throw ex;                       // re-throw so GlobalExceptionHandler catches it
        } catch (Exception e) {
            log.error("Error adding product", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    // ── GET /api/products ─────────────────────────────────────────────────────
    @GetMapping
    public ResponseEntity<List<ProductResponse>> getAllProducts() {
        return ResponseEntity.ok(productService.getAllProducts());
    }

    // ── GET /api/products/{id} ────────────────────────────────────────────────
    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(
            @PathVariable
            @NotBlank(message = "Product ID must not be blank")
            String id) {

        return productService.getProductById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ── POST /api/products/fetch-prices ──────────────────────────────────────
    //
    // Asynchronous batch price fetch from a third-party API.
    // Accepts:  { "productNames": ["Laptop Stand Pro", "USB-C Hub Deluxe"] }
    // Returns:  BatchPriceResponse with per-product results (async / parallel)
    @PostMapping("/fetch-prices")
    public CompletableFuture<ResponseEntity<BatchPriceResponse>> fetchPrices(
            @RequestBody @Valid PriceFetchRequest request) {

        log.info("Batch price fetch for {} products", request.getProductNames().size());

        return productService.fetchPricesAsync(request.getProductNames())
                .thenApply(ResponseEntity::ok)
                .exceptionally(ex -> {
                    log.error("Batch price fetch failed", ex);
                    return ResponseEntity.internalServerError().build();
                });
    }
}

