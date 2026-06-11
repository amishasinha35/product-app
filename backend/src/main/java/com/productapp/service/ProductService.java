package com.productapp.service;

import com.productapp.model.Product;
import com.productapp.model.ProductDTOs.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final PriceApiService priceApiService;

    // In-memory store (replace with a DB/JPA layer for production)
    private final Map<String, Product> productStore = new ConcurrentHashMap<>();

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ── Add Product ──────────────────────────────────────────────────────────

    public ProductResponse addProduct(String name, BigDecimal price, MultipartFile image)
            throws IOException {

        String imageUrl = saveImage(image);
        Product product = Product.create(name, price, imageUrl);
        productStore.put(product.getId(), product);

        log.info("Product added: id={}, name={}", product.getId(), product.getName());
        return toResponse(product);
    }

    // ── Get All Products ─────────────────────────────────────────────────────

    public List<ProductResponse> getAllProducts() {
        return productStore.values().stream()
                .sorted(Comparator.comparing(Product::getCreatedAt).reversed())
                .map(this::toResponse)
                .toList();
    }

    // ── Get Product By ID ────────────────────────────────────────────────────

    public Optional<ProductResponse> getProductById(String id) {
        return Optional.ofNullable(productStore.get(id)).map(this::toResponse);
    }

    // ── Async Batch Price Fetch ───────────────────────────────────────────────
    //
    //  Each product name is fetched concurrently via CompletableFuture.
    //  Results are collected and aggregated once all futures complete.

    public CompletableFuture<BatchPriceResponse> fetchPricesAsync(List<String> productNames) {

        List<CompletableFuture<PriceResult>> futures = productNames.stream()
                .map(name -> priceApiService.fetchPriceAsync(name)
                        .exceptionally(ex -> PriceResult.builder()
                                .productName(name)
                                .status("ERROR")
                                .error(ex.getMessage())
                                .build()))
                .toList();

        return CompletableFuture
                .allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(v -> {
                    List<PriceResult> results = futures.stream()
                            .map(CompletableFuture::join)
                            .toList();

                    long succeeded = results.stream()
                            .filter(r -> "SUCCESS".equals(r.getStatus())).count();

                    return BatchPriceResponse.builder()
                            .totalRequested(results.size())
                            .totalSucceeded((int) succeeded)
                            .totalFailed((int) (results.size() - succeeded))
                            .results(results)
                            .build();
                });
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String saveImage(MultipartFile image) throws IOException {
        Path uploadPath = Paths.get(uploadDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        String originalFilename = image.getOriginalFilename();
        String extension = (originalFilename != null && originalFilename.contains("."))
                ? originalFilename.substring(originalFilename.lastIndexOf('.'))
                : ".jpg";

        String filename = UUID.randomUUID() + extension;
        Path filePath = uploadPath.resolve(filename);
        Files.copy(image.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        return "/uploads/" + filename;
    }

    private ProductResponse toResponse(Product p) {
        return ProductResponse.builder()
                .id(p.getId())
                .name(p.getName())
                .price(p.getPrice())
                .imageUrl(p.getImageUrl())
                .createdAt(p.getCreatedAt().format(FORMATTER))
                .build();
    }
}
