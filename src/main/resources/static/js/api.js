const JSON_HEADERS = { 'Content-Type': 'application/json' };

/* ---------------- 인증 토큰 관리 ---------------- */

const TOKEN_KEY = 'voca_admin_token';
const REFRESH_TOKEN_KEY = 'voca_admin_refresh_token';
const ACCOUNT_KEY = 'voca_admin_account';

const auth = {
    get token() { return localStorage.getItem(TOKEN_KEY); },
    get refreshToken() { return localStorage.getItem(REFRESH_TOKEN_KEY); },
    get account() {
        try { return JSON.parse(localStorage.getItem(ACCOUNT_KEY)); }
        catch (e) { return null; }
    },
    save(loginResponse) {
        localStorage.setItem(TOKEN_KEY, loginResponse.token);
        localStorage.setItem(REFRESH_TOKEN_KEY, loginResponse.refreshToken);
        localStorage.setItem(ACCOUNT_KEY, JSON.stringify({
            accountId: loginResponse.accountId,
            email: loginResponse.email,
            name: loginResponse.name,
            role: loginResponse.role,
        }));
    },
    clear() {
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(REFRESH_TOKEN_KEY);
        localStorage.removeItem(ACCOUNT_KEY);
    },
    isLoggedIn() { return !!this.token; },
};

// 토큰을 보냈는데도 401이면(만료/무효) 앱이 로그인 화면으로 돌아가도록 훅을 둔다
let onUnauthorized = () => {};
function setUnauthorizedHandler(handler) { onUnauthorized = handler; }

// 액세스 토큰이 만료되면 리프레시 토큰으로 한 번 갱신을 시도한다
async function tryRefresh() {
    const refreshToken = auth.refreshToken;
    if (!refreshToken) return false;
    try {
        const res = await fetch('/api/auth/refresh', {
            method: 'POST', headers: JSON_HEADERS, body: JSON.stringify({ refreshToken }),
        });
        if (!res.ok) return false;
        auth.save(await res.json());
        return true;
    } catch (e) {
        return false;
    }
}

async function apiRequest(path, options = {}, retried = false) {
    const headers = { ...(options.headers || {}) };
    const token = auth.token;
    if (token) {
        headers['Authorization'] = `Bearer ${token}`;
    }
    const res = await fetch(path, { ...options, headers });
    if (res.status === 401 && token) {
        if (!retried && await tryRefresh()) {
            return apiRequest(path, options, true);
        }
        auth.clear();
        onUnauthorized();
        throw new Error('세션이 만료되었습니다. 다시 로그인하세요.');
    }
    if (res.status === 204) {
        return null;
    }
    const contentType = res.headers.get('content-type') || '';
    const body = contentType.includes('application/json') ? await res.json() : null;
    if (!res.ok) {
        const message = (body && body.message) ? body.message : `요청이 실패했습니다. (status ${res.status})`;
        throw new Error(message);
    }
    return body;
}

function toQueryString(params) {
    const query = new URLSearchParams();
    Object.entries(params).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            query.append(key, value);
        }
    });
    const str = query.toString();
    return str ? `?${str}` : '';
}

const api = {
    // 인증
    login: (dto) => apiRequest('/api/auth/login', { method: 'POST', headers: JSON_HEADERS, body: JSON.stringify(dto) }),
    // 서버의 리프레시 토큰을 폐기한다 (로그아웃)
    revokeRefreshToken: (refreshToken) => apiRequest('/api/auth/logout', {
        method: 'POST', headers: JSON_HEADERS, body: JSON.stringify({ refreshToken })
    }),

    // 계정
    createAccount: (dto) => apiRequest('/api/accounts', { method: 'POST', headers: JSON_HEADERS, body: JSON.stringify(dto) }),
    getAccount: (id) => apiRequest(`/api/accounts/${id}`),

    // 단어장
    createBook: (dto) => apiRequest('/api/voca-books', { method: 'POST', headers: JSON_HEADERS, body: JSON.stringify(dto) }),
    getBook: (id) => apiRequest(`/api/voca-books/${id}`),
    updateBook: (id, dto) => apiRequest(`/api/voca-books/${id}`, { method: 'PUT', headers: JSON_HEADERS, body: JSON.stringify(dto) }),
    deleteBook: (id) => apiRequest(`/api/voca-books/${id}`, { method: 'DELETE' }),
    searchBooks: (params) => apiRequest(`/api/voca-books${toQueryString(params)}`),

    // 단어
    createItem: (dto) => apiRequest('/api/voca-items', { method: 'POST', headers: JSON_HEADERS, body: JSON.stringify(dto) }),
    getItem: (id) => apiRequest(`/api/voca-items/${id}`),
    updateItem: (id, dto) => apiRequest(`/api/voca-items/${id}`, { method: 'PUT', headers: JSON_HEADERS, body: JSON.stringify(dto) }),
    deleteItem: (id) => apiRequest(`/api/voca-items/${id}`, { method: 'DELETE' }),
    searchItems: (params) => apiRequest(`/api/voca-items${toQueryString(params)}`),

    // 단어장-단어 매핑
    addItemToBook: (bookId, vocaItemId) => apiRequest(`/api/voca-books/${bookId}/items`, {
        method: 'POST', headers: JSON_HEADERS, body: JSON.stringify({ vocaItemId })
    }),
    getBookItems: (bookId) => apiRequest(`/api/voca-books/${bookId}/items`),
    removeBookItem: (bookId, vocaBookItemId) => apiRequest(`/api/voca-books/${bookId}/items/${vocaBookItemId}`, { method: 'DELETE' }),

    // 미디어 (영상/오디오/이미지)
    getMedia: (itemId) => apiRequest(`/api/voca-items/${itemId}/media`),
    uploadMedia: (itemId, mediaCategory, mediaType, file) => {
        const formData = new FormData();
        formData.append('file', file);
        return apiRequest(`/api/voca-items/${itemId}/media/${mediaCategory}/${mediaType}`, { method: 'PUT', body: formData });
    },
    deleteMedia: (itemId, mediaCategory, mediaType) => apiRequest(`/api/voca-items/${itemId}/media/${mediaCategory}/${mediaType}`, { method: 'DELETE' }),

    // 스트리밍 엔드포인트도 JWT가 필요한데 <video src>는 헤더를 못 보내므로,
    // 인증 헤더를 붙여 blob으로 받은 뒤 Object URL로 재생한다. (데모 콘솔 용도)
    fetchMediaObjectUrl: async (mediaId, retried = false) => {
        const res = await fetch(`/api/media/${mediaId}/stream`, {
            headers: auth.token ? { 'Authorization': `Bearer ${auth.token}` } : {},
        });
        if (res.status === 401) {
            if (!retried && await tryRefresh()) {
                return api.fetchMediaObjectUrl(mediaId, true);
            }
            auth.clear();
            onUnauthorized();
            throw new Error('세션이 만료되었습니다. 다시 로그인하세요.');
        }
        if (!res.ok) {
            throw new Error(`영상을 불러오지 못했습니다. (status ${res.status})`);
        }
        return URL.createObjectURL(await res.blob());
    },
};
