import { useCallback, useEffect, useState } from 'react';
import { productApi } from '../api/client';
import { useAuth } from '../context/AuthContext';
import ProductModal from './ProductModal';

function formatPrice(value) {
  const num = Number(value);
  if (Number.isNaN(num)) return value;
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency: 'USD',
  }).format(num);
}

function formatDate(dateString) {
  if (!dateString) return '-';
  const date = new Date(dateString);
  if (Number.isNaN(date.getTime())) return dateString;
  return date.toLocaleString();
}

export default function ProductList() {
  const { token } = useAuth();
  const [products, setProducts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');

  const [filters, setFilters] = useState({ name: '', minPrice: '', maxPrice: '' });
  const [activeFilters, setActiveFilters] = useState({ name: '', minPrice: '', maxPrice: '' });

  const [modalOpen, setModalOpen] = useState(false);
  const [editingProduct, setEditingProduct] = useState(null);
  const [deletingProduct, setDeletingProduct] = useState(null);
  const [deleteBusy, setDeleteBusy] = useState(false);

  const fetchProducts = useCallback(
    async (criteria) => {
      setLoading(true);
      setError('');
      try {
        const hasFilter =
          criteria.name.trim() !== '' ||
          criteria.minPrice !== '' ||
          criteria.maxPrice !== '';
        const response = hasFilter
          ? await productApi.search(criteria, token)
          : await productApi.getAll(token);
        setProducts(response.data || []);
      } catch (err) {
        setError(err.message || 'Failed to load products');
      } finally {
        setLoading(false);
      }
    },
    [token]
  );

  useEffect(() => {
    fetchProducts(activeFilters);
  }, [fetchProducts, activeFilters]);

  const showNotice = (msg) => {
    setFeedback(msg);
    setTimeout(() => setFeedback(''), 4000);
  };

  const handleSearchSubmit = (e) => {
    e.preventDefault();
    if (
      filters.minPrice !== '' &&
      filters.maxPrice !== '' &&
      Number(filters.minPrice) > Number(filters.maxPrice)
    ) {
      setError('Minimum price cannot be greater than maximum price.');
      return;
    }
    setActiveFilters({ ...filters });
  };

  const handleResetFilters = () => {
    const empty = { name: '', minPrice: '', maxPrice: '' };
    setFilters(empty);
    setActiveFilters(empty);
  };

  const openCreateModal = () => {
    setEditingProduct(null);
    setModalOpen(true);
  };

  const openEditModal = (product) => {
    setEditingProduct(product);
    setModalOpen(true);
  };

  const handleSaveProduct = async (payload) => {
    if (editingProduct) {
      await productApi.update(editingProduct.id, payload, token);
      showNotice(`Product "${payload.name}" updated successfully.`);
    } else {
      await productApi.create(payload, token);
      showNotice(`Product "${payload.name}" created successfully.`);
    }
    setModalOpen(false);
    setEditingProduct(null);
    await fetchProducts(activeFilters);
  };

  const handleConfirmDelete = async () => {
    if (!deletingProduct) return;
    setDeleteBusy(true);
    setError('');
    try {
      await productApi.remove(deletingProduct.id, token);
      showNotice(`Product "${deletingProduct.name}" deleted.`);
      setDeletingProduct(null);
      await fetchProducts(activeFilters);
    } catch (err) {
      setError(err.message || 'Failed to delete product');
    } finally {
      setDeleteBusy(false);
    }
  };

  return (
    <div className="container py-4">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
        <div>
          <h3 className="fw-bold mb-1">Product Catalog</h3>
          <p className="text-muted small mb-0">
            Showing {products.length} {products.length === 1 ? 'product' : 'products'}
          </p>
        </div>
        <button type="button" className="btn btn-primary" onClick={openCreateModal}>
          + Add Product
        </button>
      </div>

      {/* Search & Price Filter Bar */}
      <div className="card shadow-sm border-0 mb-4">
        <div className="card-body">
          <form onSubmit={handleSearchSubmit} className="row g-3 align-items-end">
            <div className="col-md-4">
              <label htmlFor="filter-name" className="form-label small fw-semibold">
                Search by Name
              </label>
              <input
                id="filter-name"
                type="text"
                className="form-control"
                placeholder="Product name..."
                value={filters.name}
                onChange={(e) => setFilters((p) => ({ ...p, name: e.target.value }))}
              />
            </div>

            <div className="col-6 col-md-2">
              <label htmlFor="filter-min-price" className="form-label small fw-semibold">
                Min Price ($)
              </label>
              <input
                id="filter-min-price"
                type="number"
                step="0.01"
                min="0"
                className="form-control"
                placeholder="0.00"
                value={filters.minPrice}
                onChange={(e) => setFilters((p) => ({ ...p, minPrice: e.target.value }))}
              />
            </div>

            <div className="col-6 col-md-2">
              <label htmlFor="filter-max-price" className="form-label small fw-semibold">
                Max Price ($)
              </label>
              <input
                id="filter-max-price"
                type="number"
                step="0.01"
                min="0"
                className="form-control"
                placeholder="9999.00"
                value={filters.maxPrice}
                onChange={(e) => setFilters((p) => ({ ...p, maxPrice: e.target.value }))}
              />
            </div>

            <div className="col-md-4 d-flex gap-2">
              <button type="submit" className="btn btn-dark flex-grow-1">
                Search / Filter
              </button>
              <button
                type="button"
                className="btn btn-outline-secondary"
                onClick={handleResetFilters}
              >
                Reset
              </button>
            </div>
          </form>
        </div>
      </div>

      {feedback && (
        <div className="alert alert-success alert-dismissible fade show py-2 small" role="alert">
          {feedback}
          <button
            type="button"
            className="btn-close"
            aria-label="Close"
            onClick={() => setFeedback('')}
          />
        </div>
      )}

      {error && (
        <div className="alert alert-danger py-2 small" role="alert">
          {error}
        </div>
      )}

      {/* Product Table */}
      <div className="card shadow-sm border-0">
        <div className="table-responsive">
          <table className="table table-hover align-middle mb-0">
            <thead className="table-light">
              <tr>
                <th style={{ width: '70px' }}>ID</th>
                <th>Name</th>
                <th>Description</th>
                <th className="text-end" style={{ width: '140px' }}>
                  Price
                </th>
                <th style={{ width: '190px' }}>Created At</th>
                <th className="text-end" style={{ width: '160px' }}>
                  Actions
                </th>
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr>
                  <td colSpan="6" className="text-center py-5 text-muted">
                    <div className="spinner-border spinner-border-sm me-2" role="status" />
                    Loading products...
                  </td>
                </tr>
              ) : products.length === 0 ? (
                <tr>
                  <td colSpan="6" className="text-center py-5 text-muted">
                    No products found. Click <strong>+ Add Product</strong> to create one.
                  </td>
                </tr>
              ) : (
                products.map((product) => (
                  <tr key={product.id}>
                    <td className="text-muted">#{product.id}</td>
                    <td className="fw-semibold">{product.name}</td>
                    <td className="text-muted product-desc-cell">
                      {product.description || <span className="fst-italic">No description</span>}
                    </td>
                    <td className="text-end fw-semibold text-success">
                      {formatPrice(product.price)}
                    </td>
                    <td className="small text-muted">{formatDate(product.createdAt)}</td>
                    <td className="text-end">
                      <div className="btn-group btn-group-sm">
                        <button
                          type="button"
                          className="btn btn-outline-primary"
                          onClick={() => openEditModal(product)}
                        >
                          Edit
                        </button>
                        <button
                          type="button"
                          className="btn btn-outline-danger"
                          onClick={() => setDeletingProduct(product)}
                        >
                          Delete
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Add / Edit Modal */}
      <ProductModal
        show={modalOpen}
        initialProduct={editingProduct}
        onClose={() => {
          setModalOpen(false);
          setEditingProduct(null);
        }}
        onSave={handleSaveProduct}
      />

      {/* Delete Confirmation Modal */}
      {deletingProduct && (
        <>
          <div className="modal d-block" tabIndex="-1" role="dialog" aria-modal="true">
            <div className="modal-dialog modal-dialog-centered modal-sm">
              <div className="modal-content shadow border-0">
                <div className="modal-header">
                  <h6 className="modal-title fw-semibold">Delete Product</h6>
                  <button
                    type="button"
                    className="btn-close"
                    aria-label="Close"
                    onClick={() => setDeletingProduct(null)}
                    disabled={deleteBusy}
                  />
                </div>
                <div className="modal-body small">
                  Are you sure you want to delete <strong>{deletingProduct.name}</strong>? This
                  action cannot be undone.
                </div>
                <div className="modal-footer">
                  <button
                    type="button"
                    className="btn btn-sm btn-outline-secondary"
                    onClick={() => setDeletingProduct(null)}
                    disabled={deleteBusy}
                  >
                    Cancel
                  </button>
                  <button
                    type="button"
                    className="btn btn-sm btn-danger"
                    onClick={handleConfirmDelete}
                    disabled={deleteBusy}
                  >
                    {deleteBusy ? 'Deleting...' : 'Delete'}
                  </button>
                </div>
              </div>
            </div>
          </div>
          <div className="modal-backdrop fade show" />
        </>
      )}
    </div>
  );
}
