import React from 'react';

export default function ProductGrid({ products, loading }) {
  if (loading) {
    return (
      <div className="grid-placeholder">
        {[...Array(3)].map((_, i) => (
          <div key={i} className="product-card product-card--skeleton" />
        ))}
      </div>
    );
  }

  if (!products.length) {
    return (
      <div className="empty-state">
        <div className="empty-icon">📦</div>
        <p className="empty-title">No products yet</p>
        <p className="empty-sub">Add your first product using the form on the left.</p>
      </div>
    );
  }

  return (
    <div className="product-grid">
      {products.map(product => (
        <ProductCard key={product.id} product={product} />
      ))}
    </div>
  );
}

function ProductCard({ product }) {
  const imgSrc = product.imageUrl
    ? `http://localhost:8080${product.imageUrl}`
    : null;

  return (
    <div className="product-card">
      <div className="product-card__image-wrap">
        {imgSrc ? (
          <img src={imgSrc} alt={product.name} className="product-card__image" />
        ) : (
          <div className="product-card__image-placeholder">🖼</div>
        )}
      </div>
      <div className="product-card__body">
        <h3 className="product-card__name">{product.name}</h3>
        <p className="product-card__price">${Number(product.price).toFixed(2)}</p>
        <p className="product-card__date">{product.createdAt}</p>
      </div>
    </div>
  );
}
