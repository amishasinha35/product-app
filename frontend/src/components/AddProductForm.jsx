import React, { useState, useRef } from 'react';
import { addProduct } from '../services/api';

const NAME_MIN = 10;
const NAME_MAX = 100;

function validate({ name, price, image }) {
  const errors = {};
  if (!name || !name.trim()) {
    errors.name = 'Product name is required.';
  } else if (name.trim().length < NAME_MIN) {
    errors.name = `Name must be at least ${NAME_MIN} characters (currently ${name.trim().length}).`;
  } else if (name.trim().length > NAME_MAX) {
    errors.name = `Name must be at most ${NAME_MAX} characters (currently ${name.trim().length}).`;
  }
  if (!price || Number(price) <= 0) {
    errors.price = 'Price must be greater than 0.';
  } else if (!/^\d{1,10}(\.\d{1,2})?$/.test(price)) {
    errors.price = 'Price can have up to 10 digits and 2 decimal places.';
  }
  if (!image) {
    errors.image = 'Please select a product image.';
  }
  return errors;
}

export default function AddProductForm({ onProductAdded }) {
  const [name, setName]       = useState('');
  const [price, setPrice]     = useState('');
  const [image, setImage]     = useState(null);
  const [preview, setPreview] = useState(null);
  const [touched, setTouched] = useState({});
  const [fieldErrors, setFieldErrors] = useState({});
  const [serverErrors, setServerErrors] = useState([]);
  const [loading, setLoading] = useState(false);
  const [success, setSuccess] = useState('');
  const fileRef = useRef();

  function touch(field) {
    setTouched(prev => ({ ...prev, [field]: true }));
  }

  function handleImageChange(e) {
    const file = e.target.files[0];
    if (!file) return;
    setImage(file);
    setPreview(URL.createObjectURL(file));
    touch('image');
  }

  // Revalidate on every keystroke so live feedback is immediate after first touch
  function handleNameChange(e) {
    setName(e.target.value);
    if (touched.name) {
      const errs = validate({ name: e.target.value, price, image });
      setFieldErrors(prev => ({ ...prev, name: errs.name }));
    }
  }

  function handlePriceChange(e) {
    setPrice(e.target.value);
    if (touched.price) {
      const errs = validate({ name, price: e.target.value, image });
      setFieldErrors(prev => ({ ...prev, price: errs.price }));
    }
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setServerErrors([]);
    setSuccess('');

    // Mark all fields as touched so errors surface
    setTouched({ name: true, price: true, image: true });
    const errs = validate({ name, price, image });
    setFieldErrors(errs);
    if (Object.keys(errs).length > 0) return;

    setLoading(true);
    try {
      const product = await addProduct({ name: name.trim(), price: parseFloat(price), image });
      setSuccess(`"${product.name}" added successfully!`);
      setName(''); setPrice(''); setImage(null); setPreview(null);
      setTouched({}); setFieldErrors({});
      if (fileRef.current) fileRef.current.value = '';
      onProductAdded(product);
    } catch (err) {
      // Parse structured validation errors from the backend GlobalExceptionHandler
      if (err.fields) {
        setServerErrors(err.fields);
      } else {
        setServerErrors([{ field: 'request', message: err.message || 'Something went wrong.' }]);
      }
    } finally {
      setLoading(false);
    }
  }

  const nameLen = name.trim().length;

  return (
    <div className="form-card">
      <h2 className="form-title">Add New Product</h2>

      {success && <div className="alert alert-success">{success}</div>}

      {serverErrors.length > 0 && (
        <div className="alert alert-error">
          <strong>Could not save product:</strong>
          <ul className="error-list">
            {serverErrors.map((e, i) => (
              <li key={i}><span className="error-field">{e.field}:</span> {e.message}</li>
            ))}
          </ul>
        </div>
      )}

      <form onSubmit={handleSubmit} noValidate>
        {/* Name */}
        <div className={`field ${touched.name && fieldErrors.name ? 'field--error' : ''}`}>
          <div className="label-row">
            <label className="label">Product Name</label>
            <span className={`char-count ${nameLen < NAME_MIN || nameLen > NAME_MAX ? 'char-count--warn' : 'char-count--ok'}`}>
              {nameLen}/{NAME_MAX}
            </span>
          </div>
          <input
            className={`input ${touched.name && fieldErrors.name ? 'input--error' : ''}`}
            type="text"
            placeholder="e.g. Wireless Noise-Cancelling Headphones"
            value={name}
            onChange={handleNameChange}
            onBlur={() => {
              touch('name');
              const errs = validate({ name, price, image });
              setFieldErrors(prev => ({ ...prev, name: errs.name }));
            }}
            maxLength={NAME_MAX}
          />
          {touched.name && fieldErrors.name && (
            <p className="field-error">{fieldErrors.name}</p>
          )}
          {!fieldErrors.name && nameLen > 0 && nameLen < NAME_MIN && (
            <p className="field-hint">{NAME_MIN - nameLen} more character{NAME_MIN - nameLen !== 1 ? 's' : ''} needed</p>
          )}
        </div>

        {/* Price */}
        <div className={`field ${touched.price && fieldErrors.price ? 'field--error' : ''}`}>
          <label className="label">Price (USD)</label>
          <div className="input-prefix-wrap">
            <span className="input-prefix">$</span>
            <input
              className={`input input-with-prefix ${touched.price && fieldErrors.price ? 'input--error' : ''}`}
              type="number"
              min="0.01"
              step="0.01"
              placeholder="0.00"
              value={price}
              onChange={handlePriceChange}
              onBlur={() => {
                touch('price');
                const errs = validate({ name, price, image });
                setFieldErrors(prev => ({ ...prev, price: errs.price }));
              }}
            />
          </div>
          {touched.price && fieldErrors.price && (
            <p className="field-error">{fieldErrors.price}</p>
          )}
        </div>

        {/* Image */}
        <div className={`field ${touched.image && fieldErrors.image ? 'field--error' : ''}`}>
          <label className="label">Product Image</label>
          <div
            className={`dropzone ${preview ? 'dropzone--has-image' : ''} ${touched.image && fieldErrors.image ? 'dropzone--error' : ''}`}
            onClick={() => fileRef.current.click()}
          >
            {preview ? (
              <img src={preview} alt="Preview" className="dropzone-preview" />
            ) : (
              <>
                <div className="dropzone-icon">📷</div>
                <p className="dropzone-hint">Click to upload an image</p>
                <p className="dropzone-sub">PNG, JPG, WEBP up to 10 MB</p>
              </>
            )}
          </div>
          <input
            ref={fileRef}
            type="file"
            accept="image/*"
            style={{ display: 'none' }}
            onChange={handleImageChange}
          />
          {touched.image && fieldErrors.image && (
            <p className="field-error">{fieldErrors.image}</p>
          )}
          {preview && (
            <button
              type="button"
              className="btn-link"
              onClick={() => { setImage(null); setPreview(null); fileRef.current.value = ''; touch('image'); }}
            >
              Remove image
            </button>
          )}
        </div>

        <button className="btn-primary" type="submit" disabled={loading}>
          {loading ? <span className="spinner" /> : null}
          {loading ? 'Adding…' : 'Add Product'}
        </button>
      </form>
    </div>
  );
}

