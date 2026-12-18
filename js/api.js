// Spring Boot API client with session cookies, CSRF handling, and upload progress.
const API_HOST = window.location.hostname === 'localhost' ? 'localhost' : '127.0.0.1';
const API_BASE_URL = `http://${API_HOST}:8080/api`;

function getCsrfToken() {
  return document.cookie.split('; ').find((item) => item.startsWith('XSRF-TOKEN='))?.split('=')[1];
}

async function ensureCsrfToken(method, path) {
  if (['GET', 'HEAD', 'OPTIONS'].includes(method)) return null;
  let token = getCsrfToken();
  if (!token && path !== '/auth/csrf') {
    await fetch(`${API_BASE_URL}/auth/csrf`, { credentials: 'include' });
    token = getCsrfToken();
  }
  return token ? decodeURIComponent(token) : null;
}

function parseErrorText(text, status) {
  let message = `Request failed (${status})`;
  if (text) {
    try {
      const body = JSON.parse(text);
      if (body.data && typeof body.data === 'object' && !Array.isArray(body.data)) {
        const firstFieldError = Object.values(body.data)[0];
        message = firstFieldError || body.message || message;
      } else {
        message = body.message || message;
      }
    } catch {
      message = text;
    }
  }
  const error = new Error(message);
  error.status = status;
  return error;
}

async function apiRequest(path, options) {
  const method = (options?.method || 'GET').toUpperCase();
  const csrfToken = await ensureCsrfToken(method, path);
  const response = await fetch(`${API_BASE_URL}${path}`, {
    credentials: 'include',
    ...options,
    headers: {
      ...(options?.body instanceof FormData ? {} : { 'Content-Type': 'application/json' }),
      ...(csrfToken ? { 'X-CSRF-TOKEN': csrfToken } : {}),
      ...(options && options.headers)
    }
  });
  if (!response.ok) {
    const text = await response.text();
    throw parseErrorText(text, response.status);
  }
  if (response.status === 204) return null;
  return response.json();
}

async function apiUpload(path, formData, onProgress) {
  const csrfToken = await ensureCsrfToken('POST', path);
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open('POST', `${API_BASE_URL}${path}`, true);
    xhr.withCredentials = true;
    if (csrfToken) {
      xhr.setRequestHeader('X-CSRF-TOKEN', csrfToken);
    }
    xhr.upload.onprogress = (event) => {
      if (onProgress && event.lengthComputable) {
        onProgress(Math.round((event.loaded / event.total) * 100));
      }
    };
    xhr.onload = () => {
      if (xhr.status >= 200 && xhr.status < 300) {
        try {
          resolve(xhr.responseText ? JSON.parse(xhr.responseText) : null);
        } catch {
          reject(new Error('Invalid JSON response from server.'));
        }
      } else {
        reject(parseErrorText(xhr.responseText, xhr.status));
      }
    };
    xhr.onerror = () => reject(new Error('Network error while uploading resume. Check that the backend is running.'));
    xhr.send(formData);
  });
}

window.SkillSyncApi = {
  baseUrl: API_BASE_URL,
  get: (path) => apiRequest(path),
  post: (path, body) => apiRequest(path, { method: 'POST', body: body !== undefined ? JSON.stringify(body) : undefined }),
  put: (path, body) => apiRequest(path, { method: 'PUT', body: JSON.stringify(body) }),
  patch: (path, body) => apiRequest(path, { method: 'PATCH', body: body !== undefined ? JSON.stringify(body) : undefined }),
  delete: (path) => apiRequest(path, { method: 'DELETE' }),
  postForm: (path, formData) => apiRequest(path, { method: 'POST', body: formData }),
  upload: (path, formData, onProgress) => apiUpload(path, formData, onProgress)
};
