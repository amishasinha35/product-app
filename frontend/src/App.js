import React, { useState, useEffect, useCallback } from 'react';
import AddProductForm from './components/AddProductForm';
import ProductGrid    from './components/ProductGrid';
import PriceFetcher   from './components/PriceFetcher';
import { getProducts } from './services/api';
import './App.css';

const TABS = ['catalog', 'add', 'prices'];

export default function App() {
  const [tab, setTab]           = useState('catalog');
  const [products, setProducts] = useState([]);
  const [loading, setLoading]   = useState(true);

  const loadProducts = useCallback(async () => {
    setLoading(true);
    try {
      const data = await getProducts();
      setProducts(data);
    } catch {
      // silently fail – backend may not be running
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { loadProducts(); }, [loadProducts]);

  function handleProductAdded(product) {
    setProducts(prev => [product, ...prev]);
    setTimeout(() => setTab('catalog'), 600);
  }

  return (
    <div className="app">
      {/* ── Sidebar ── */}
      <aside className="sidebar">
        <div className="sidebar__logo">
          <span className="logo-icon">🛒</span>
          <span className="logo-text">ProductVault</span>
        </div>

        <nav className="sidebar__nav">
          <button
            className={`nav-item ${tab === 'catalog' ? 'nav-item--active' : ''}`}
            onClick={() => { setTab('catalog'); loadProducts(); }}
          >
            <span className="nav-icon">📦</span>
            <span>Catalog</span>
            {products.length > 0 && (
              <span className="nav-badge">{products.length}</span>
            )}
          </button>

          <button
            className={`nav-item ${tab === 'add' ? 'nav-item--active' : ''}`}
            onClick={() => setTab('add')}
          >
            <span className="nav-icon">➕</span>
            <span>Add Product</span>
          </button>

          <button
            className={`nav-item ${tab === 'prices' ? 'nav-item--active' : ''}`}
            onClick={() => setTab('prices')}
          >
            <span className="nav-icon">💹</span>
            <span>Live Prices</span>
          </button>
        </nav>

        <div className="sidebar__footer">
          <p className="sidebar__footer-text">Spring Boot · React</p>
        </div>
      </aside>

      {/* ── Main content ── */}
      <main className="main">
        <header className="topbar">
          <h1 className="topbar__title">
            {tab === 'catalog' && 'Product Catalog'}
            {tab === 'add'     && 'Add New Product'}
            {tab === 'prices'  && 'Live Price Lookup'}
          </h1>
          <div className="topbar__actions">
            {tab === 'catalog' && (
              <button className="btn-primary btn-sm" onClick={() => setTab('add')}>
                + Add Product
              </button>
            )}
          </div>
        </header>

        <div className="content">
          {tab === 'catalog' && (
            <ProductGrid products={products} loading={loading} />
          )}
          {tab === 'add' && (
            <div className="centered-form">
              <AddProductForm onProductAdded={handleProductAdded} />
            </div>
          )}
          {tab === 'prices' && (
            <div className="centered-form centered-form--wide">
              <PriceFetcher existingProducts={products} />
            </div>
          )}
        </div>
      </main>
    </div>
  );
}
