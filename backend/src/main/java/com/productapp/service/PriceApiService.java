package com.productapp.service;

import com.productapp.model.ProductDTOs.PriceResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Fetches live prices from a third-party REST API using Spring WebClient
 * (non-blocking, reactive HTTP client).
 *
 * The actual endpoint / response shape below is illustrative — swap in the
 * real provider URL and JSON mapping for your use case.
 *
 * If the third-party call fails, the service falls back to a simulated price
 * so you can run / test the app without a live API key.
 */
@Slf4j
@Service
public class PriceApiService {

    private final WebClient webClient;

    @Value("${app.price-api.base-url}")
    private String priceApiBaseUrl;

    @Value("${app.price-api.api-key}")
    private String apiKey;

    public PriceApiService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    /**
     * Asynchronously fetch the price for a single product name.
     * Returns a CompletableFuture so callers can fan-out in parallel.
     */
    public CompletableFuture<PriceResult> fetchPriceAsync(String productName) {
        log.info("Fetching price for: {}", productName);

        return webClient.get()
                .uri(priceApiBaseUrl + "/price?product={product}&apiKey={key}",
                        productName, apiKey)
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> mapToResult(productName, response))
                .onErrorResume(ex -> {
                    log.warn("Price API failed for '{}': {} — using fallback", productName, ex.getMessage());
                    return Mono.just(simulatedFallback(productName));
                })
                .toFuture();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private PriceResult mapToResult(String productName, Map<?, ?> response) {
        // Adapt this mapping to your actual API's JSON structure.
        // Example response assumed:
        //   { "price": 49.99, "currency": "USD", "source": "PriceAPI" }
        try {
            Number priceNumber = (Number) response.get("price");
            String currency = (String) response.getOrDefault("currency", "USD");
            String source   = (String) response.getOrDefault("source", priceApiBaseUrl);

            return PriceResult.builder()
                    .productName(productName)
                    .fetchedPrice(BigDecimal.valueOf(priceNumber.doubleValue())
                            .setScale(2, RoundingMode.HALF_UP))
                    .currency(currency)
                    .source(source)
                    .status("SUCCESS")
                    .build();

        } catch (Exception e) {
            return PriceResult.builder()
                    .productName(productName)
                    .status("ERROR")
                    .error("Unexpected response format: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Simulated fallback — returns a pseudo-random price based on the product
     * name hash so results are deterministic across runs.
     */
    private PriceResult simulatedFallback(String productName) {
        double simulatedPrice = 10.0 + (Math.abs(productName.hashCode()) % 990);
        return PriceResult.builder()
                .productName(productName)
                .fetchedPrice(BigDecimal.valueOf(simulatedPrice)
                        .setScale(2, RoundingMode.HALF_UP))
                .currency("USD")
                .source("SIMULATED_FALLBACK")
                .status("SUCCESS")
                .build();
    }
}
