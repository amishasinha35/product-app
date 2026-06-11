import React, { useState } from 'react';
import { fetchPrices } from '../services/api';

export default function PriceFetcher({ existingProducts }) {
  const [input, setInput]     = useState('');
  const [results, setResults] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError]     = useState('');

  // Build the list: parsed from textarea + existing product names (pre-filled chips)
  function getProductNames() {
    const manual = input
      .split('\n')
      .map(s => s.trim())
      .filter(Boolean);
    return [...new Set(manual)];
  }

  function fillFromCatalog() {
    const names = existingProducts.map(p => p.name).join('\n');
    setInput(names);
  }

  async function handleFetch() {
    const names = getProductNames();
    if (!names.length) return setError('Enter at least one product name.');
    setError(''); setResults(null); setLoading(true);

    try {
      const data = await fetchPrices(names);
      setResults(data);
    } catch (err) {
      setError(err.message || 'Price fetch failed.');
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="price-fetcher">
      <h2 className="form-title">Fetch Live Prices</h2>
      <p className="section-sub">
        Queries the third-party price API concurrently for each product.
      </p>

      {error && <div className="alert alert-error">{error}</div>}

      <div className="field">
        <label className="label">Product names (one per line)</label>
        <textarea
          className="textarea"
          rows={5}
          placeholder={"Laptop\nPhone\nWireless Headphones"}
          value={input}
          onChange={e => setInput(e.target.value)}
        />
      </div>

      <div className="btn-row">
        {existingProducts.length > 0 && (
          <button className="btn-secondary" type="button" onClick={fillFromCatalog}>
            Fill from catalog
          </button>
        )}
        <button
          className="btn-primary"
          type="button"
          onClick={handleFetch}
          disabled={loading}
        >
          {loading ? <><span className="spinner" /> Fetching…</> : 'Fetch Prices'}
        </button>
      </div>

      {results && (
        <div className="price-results">
          <div className="price-results__header">
            <span className="badge badge--success">{results.totalSucceeded} succeeded</span>
            {results.totalFailed > 0 && (
              <span className="badge badge--error">{results.totalFailed} failed</span>
            )}
            <span className="badge badge--neutral">{results.totalRequested} total</span>
          </div>

          <table className="price-table">
            <thead>
              <tr>
                <th>Product</th>
                <th>Price</th>
                <th>Currency</th>
                <th>Source</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {results.results.map((r, i) => (
                <tr key={i}>
                  <td>{r.productName}</td>
                  <td>{r.fetchedPrice ? `$${Number(r.fetchedPrice).toFixed(2)}` : '—'}</td>
                  <td>{r.currency || '—'}</td>
                  <td className="source-cell">{r.source || '—'}</td>
                  <td>
                    <span className={`status-pill status-pill--${r.status?.toLowerCase()}`}>
                      {r.status}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>

          {results.results.some(r => r.error) && (
            <div className="errors-section">
              <h4>Errors</h4>
              {results.results.filter(r => r.error).map((r, i) => (
                <p key={i} className="error-line">
                  <strong>{r.productName}:</strong> {r.error}
                </p>
              ))}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
