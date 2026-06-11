const BASE_URL = process.env.REACT_APP_API_URL || 'http://localhost:8080/api';

// Parse error responses — surfaces structured `fields` from GlobalExceptionHandler
async function parseError(res) {
  let body;
  try { body = await res.json(); } catch { /* ignore */ }
  const err = new Error(body?.error || `Request failed: ${res.statusText}`);
  if (body?.fields) err.fields = body.fields;
  return err;
}

// ── Add a product (multipart form-data) ──────────────────────────────────────
export async function addProduct({ name, price, image }) {
  const formData = new FormData();
  formData.append('name', name);
  formData.append('price', price);
  formData.append('image', image);

  const res = await fetch(`${BASE_URL}/products`, {
    method: 'POST',
    body: formData,
  });

  if (!res.ok) throw await parseError(res);
  return res.json();
}

// ── Get all products ─────────────────────────────────────────────────────────
export async function getProducts() {
  const res = await fetch(`${BASE_URL}/products`);
  if (!res.ok) throw await parseError(res);
  return res.json();
}

// ── Batch async price fetch ───────────────────────────────────────────────────
export async function fetchPrices(productNames) {
  const res = await fetch(`${BASE_URL}/products/fetch-prices`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ productNames }),
  });

  if (!res.ok) throw await parseError(res);
  return res.json();
}
