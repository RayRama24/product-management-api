import { useEffect, useState } from 'react';

export default function ProductModal({ show, initialProduct, onClose, onSave }) {
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [price, setPrice] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});

  const isEditing = Boolean(initialProduct);

  useEffect(() => {
    if (show) {
      setName(initialProduct?.name || '');
      setDescription(initialProduct?.description || '');
      setPrice(initialProduct?.price != null ? String(initialProduct.price) : '');
      setError('');
      setFieldErrors({});
      setSaving(false);
    }
  }, [show, initialProduct]);

  if (!show) return null;

  const validateClient = () => {
    const errors = {};
    if (!name.trim() || name.trim().length < 2) {
      errors.name = 'Product name must be at least 2 characters';
    }
    const parsedPrice = Number(price);
    if (price === '' || Number.isNaN(parsedPrice) || parsedPrice <= 0) {
      errors.price = 'Price must be a number greater than 0';
    }
    return errors;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    const clientErrors = validateClient();
    if (Object.keys(clientErrors).length > 0) {
      setFieldErrors(clientErrors);
      return;
    }

    setFieldErrors({});
    setSaving(true);
    try {
      await onSave({
        name: name.trim(),
        description: description.trim(),
        price: Number(price),
      });
    } catch (err) {
      setError(err.message || 'Failed to save product');
      if (err.validationErrors) {
        setFieldErrors(err.validationErrors);
      }
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <div className="modal d-block" tabIndex="-1" role="dialog" aria-modal="true">
        <div className="modal-dialog modal-dialog-centered">
          <div className="modal-content shadow border-0">
            <div className="modal-header">
              <h5 className="modal-title fw-semibold">
                {isEditing ? `Edit Product #${initialProduct.id}` : 'Add New Product'}
              </h5>
              <button
                type="button"
                className="btn-close"
                aria-label="Close"
                onClick={onClose}
                disabled={saving}
              />
            </div>

            <form onSubmit={handleSubmit} noValidate>
              <div className="modal-body">
                {error && (
                  <div className="alert alert-danger py-2 small" role="alert">
                    {error}
                  </div>
                )}

                <div className="mb-3">
                  <label htmlFor="product-name" className="form-label">
                    Name <span className="text-danger">*</span>
                  </label>
                  <input
                    id="product-name"
                    type="text"
                    className={`form-control ${fieldErrors.name ? 'is-invalid' : ''}`}
                    value={name}
                    onChange={(e) => {
                      setName(e.target.value);
                      if (fieldErrors.name) setFieldErrors((p) => ({ ...p, name: '' }));
                    }}
                    placeholder="e.g., Mechanical Keyboard"
                    required
                    autoFocus
                  />
                  {fieldErrors.name && (
                    <div className="invalid-feedback">{fieldErrors.name}</div>
                  )}
                </div>

                <div className="mb-3">
                  <label htmlFor="product-price" className="form-label">
                    Price <span className="text-danger">*</span>
                  </label>
                  <div className="input-group has-validation">
                    <span className="input-group-text">$</span>
                    <input
                      id="product-price"
                      type="number"
                      step="0.01"
                      min="0.01"
                      className={`form-control ${fieldErrors.price ? 'is-invalid' : ''}`}
                      value={price}
                      onChange={(e) => {
                        setPrice(e.target.value);
                        if (fieldErrors.price) setFieldErrors((p) => ({ ...p, price: '' }));
                      }}
                      placeholder="0.00"
                      required
                    />
                    {fieldErrors.price && (
                      <div className="invalid-feedback">{fieldErrors.price}</div>
                    )}
                  </div>
                </div>

                <div className="mb-2">
                  <label htmlFor="product-description" className="form-label">
                    Description
                  </label>
                  <textarea
                    id="product-description"
                    rows="3"
                    className={`form-control ${fieldErrors.description ? 'is-invalid' : ''}`}
                    value={description}
                    onChange={(e) => setDescription(e.target.value)}
                    placeholder="Optional product description (max 1000 chars)"
                    maxLength={1000}
                  />
                  {fieldErrors.description && (
                    <div className="invalid-feedback">{fieldErrors.description}</div>
                  )}
                </div>
              </div>

              <div className="modal-footer">
                <button
                  type="button"
                  className="btn btn-outline-secondary"
                  onClick={onClose}
                  disabled={saving}
                >
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  {saving ? (
                    <>
                      <span className="spinner-border spinner-border-sm me-2" role="status" />
                      Saving...
                    </>
                  ) : isEditing ? (
                    'Update Product'
                  ) : (
                    'Create Product'
                  )}
                </button>
              </div>
            </form>
          </div>
        </div>
      </div>
      <div className="modal-backdrop fade show" />
    </>
  );
}
