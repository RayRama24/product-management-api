const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api';

let unauthorizedHandler = null;

export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = handler;
}

export class ApiError extends Error {
  constructor(message, status, validationErrors = null) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.validationErrors = validationErrors;
  }
}

async function request(path, options = {}) {
  const { method = 'GET', body, token, skipAuthRedirect = false } = options;

  const headers = {
    Accept: 'application/json',
  };

  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const response = await fetch(`${API_BASE}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  const text = await response.text();
  let payload = null;
  try {
    payload = text ? JSON.parse(text) : null;
  } catch {
    payload = null;
  }

  if (!response.ok) {
    if (response.status === 401 && !skipAuthRedirect && unauthorizedHandler) {
      unauthorizedHandler();
    }
    const message = payload?.message || `Request failed with status ${response.status}`;
    throw new ApiError(message, response.status, payload?.validationErrors || null);
  }

  return payload;
}

export const authApi = {
  register: (data) =>
    request('/auth/register', { method: 'POST', body: data, skipAuthRedirect: true }),
  login: (data) =>
    request('/auth/login', { method: 'POST', body: data, skipAuthRedirect: true }),
};

export const productApi = {
  getAll: (token) => request('/products', { token }),
  getById: (id, token) => request(`/products/${id}`, { token }),
  search: ({ name, minPrice, maxPrice }, token) => {
    const params = new URLSearchParams();
    if (name && name.trim() !== '') params.set('name', name.trim());
    if (minPrice !== '' && minPrice !== null && minPrice !== undefined) {
      params.set('minPrice', String(minPrice));
    }
    if (maxPrice !== '' && maxPrice !== null && maxPrice !== undefined) {
      params.set('maxPrice', String(maxPrice));
    }
    const queryString = params.toString();
    const path = queryString ? `/products/search?${queryString}` : '/products';
    return request(path, { token });
  },
  create: (data, token) => request('/products', { method: 'POST', body: data, token }),
  update: (id, data, token) => request(`/products/${id}`, { method: 'PUT', body: data, token }),
  remove: (id, token) => request(`/products/${id}`, { method: 'DELETE', token }),
};
