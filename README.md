# ProductVault — Full-Stack Product Management App

A full-stack application with a **React** frontend and a **Spring Boot** backend.

---

## Architecture

```
product-app/
├── backend/          ← Spring Boot 3 (Java 17)
│   └── src/main/java/com/productapp/
│       ├── ProductApplication.java
│       ├── controller/
│       │   └── ProductController.java   ← REST endpoints
│       ├── service/
│       │   ├── ProductService.java      ← business logic + in-memory store
│       │   └── PriceApiService.java     ← async 3rd-party price fetching
│       ├── model/
│       │   ├── Product.java             ← domain entity
│       │   └── ProductDTOs.java         ← request / response DTOs
│       └── config/
│           └── WebConfig.java           ← CORS + static image serving
│
└── frontend/         ← React 18 (CRA)
    └── src/
        ├── App.js                       ← layout + routing
        ├── App.css                      ← design system tokens + styles
        ├── services/
        │   └── api.js                   ← fetch wrappers for all endpoints
        └── components/
            ├── AddProductForm.jsx       ← multipart upload form
            ├── ProductGrid.jsx          ← card grid with skeleton loading
            └── PriceFetcher.jsx         ← batch async price lookup UI
```

---

## API Endpoints

### `POST /api/products`
Add a new product. Accepts `multipart/form-data`.

| Field   | Type             | Description         |
|---------|------------------|---------------------|
| `name`  | `string`         | Product name        |
| `price` | `number`         | Price (USD)         |
| `image` | `file` (binary)  | Product image       |

**Response:** `ProductResponse` JSON object.

---

### `GET /api/products`
Returns all products sorted by newest first.

**Response:** `ProductResponse[]`

---

### `GET /api/products/{id}`
Returns a single product by ID.

**Response:** `ProductResponse` or `404`

---

### `POST /api/products/fetch-prices`
**Async** batch price fetch from a third-party API.
Each product name is queried **concurrently** using `CompletableFuture`.

**Request body:**
```json
{
  "productNames": ["Laptop", "Phone", "Wireless Headphones"]
}
```

**Response:**
```json
{
  "totalRequested": 3,
  "totalSucceeded": 3,
  "totalFailed": 0,
  "results": [
    {
      "productName": "Laptop",
      "fetchedPrice": 999.00,
      "currency": "USD",
      "source": "PriceAPI",
      "status": "SUCCESS"
    }
  ]
}
```

---

## Setup

### Prerequisites
- Java 17+
- Maven 3.8+
- Node.js 18+

### Backend

```bash
cd backend

# Configure the price API key in src/main/resources/application.properties
# app.price-api.base-url=https://api.example.com/prices
# app.price-api.api-key=your-key-here

mvn spring-boot:run
# Server starts on http://localhost:8080
```

> **Note:** If no real API key is configured, `PriceApiService` automatically
> falls back to a deterministic simulated price (based on the product name hash),
> so the app is fully functional without a third-party key.

### Frontend

```bash
cd frontend
npm install
npm start
# App opens at http://localhost:3000
```

---

## Async Price Fetching — How It Works

```
POST /api/products/fetch-prices
         │
         ▼
  ProductController
         │  calls fetchPricesAsync(names)
         ▼
  ProductService
         │
         ├─ CompletableFuture<PriceResult>  for "Laptop"   ─┐
         ├─ CompletableFuture<PriceResult>  for "Phone"    ─┤  (parallel)
         └─ CompletableFuture<PriceResult>  for "Tablet"   ─┘
                   │
                   │  allOf(...).thenApply(...)
                   ▼
         BatchPriceResponse (aggregated once ALL futures complete)
```

Each individual fetch:
1. Issues a non-blocking HTTP GET via Spring **WebClient** (reactor-based)
2. Maps the JSON response to `PriceResult`
3. On error, `.exceptionally(...)` catches the failure and returns a
   `PriceResult` with `status=ERROR` rather than propagating the exception
4. This means a failure for one product **never blocks or cancels** the others

---

## Connecting a Real Price API

Edit `PriceApiService.java`:

```java
// 1. Set the URL in application.properties
//    app.price-api.base-url=https://real-price-api.com

// 2. Adjust the URI template for the real endpoint
.uri(priceApiBaseUrl + "/v1/price?q={product}", productName)

// 3. Update mapToResult() to match the actual JSON schema
private PriceResult mapToResult(String productName, Map<?,?> response) {
    // e.g. response.get("current_price") instead of response.get("price")
}
```

---

## Production Considerations

| Concern | Recommendation |
|---|---|
| Persistence | Replace `ConcurrentHashMap` with Spring Data JPA + PostgreSQL |
| Image storage | Use AWS S3 / GCS instead of local disk |
| Auth | Add Spring Security + JWT |
| Rate limiting | Add `@RateLimiter` (Resilience4j) on the price fetch endpoint |
| Config | Externalize secrets to env vars or Vault |
