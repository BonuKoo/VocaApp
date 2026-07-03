const PART_OF_SPEECH_LABEL = {
    NOUN: '명사', VERB: '동사', ADJECTIVE: '형용사', ADVERB: '부사',
    PREPOSITION: '전치사', CONJUNCTION: '접속사', INTERJECTION: '감탄사'
};
const BOOK_TYPE_LABEL = { CUSTOM: '사용자 생성', DEFAULT: '기본 제공' };
const MEDIA_CATEGORY_LABEL = { PRONUNCIATION: '발음 영상', EXAMPLE_SENTENCE: '예문 활용 영상' };
const MEDIA_CATEGORIES = ['PRONUNCIATION', 'EXAMPLE_SENTENCE'];
const MEDIA_TYPE = 'VIDEO'; // 이 데모 화면은 영상 슬롯만 다룸 (오디오/이미지는 추후 UI 추가)
const PAGE_SIZE = 10;

const state = {
    recentAccounts: [],
    books: { page: 0, filter: {} },
    items: { page: 0, filter: {} },
    selectedBookId: null,
    selectedItemId: null,
};

function escapeHtml(str) {
    if (str === null || str === undefined) return '';
    return String(str).replace(/[&<>"']/g, (c) => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[c]));
}

function formatDate(iso) {
    if (!iso) return '-';
    return iso.replace('T', ' ').substring(0, 16);
}

let bannerTimer = null;
function showBanner(message, type) {
    const banner = document.getElementById('banner');
    banner.textContent = message;
    banner.className = `banner ${type}`;
    clearTimeout(bannerTimer);
    bannerTimer = setTimeout(() => banner.classList.add('hidden'), 4000);
}
function showError(err) { showBanner(err.message || String(err), 'error'); }
function showSuccess(msg) { showBanner(msg, 'success'); }

function showView(viewId) {
    document.querySelectorAll('.view').forEach((v) => v.classList.remove('active'));
    document.getElementById(viewId).classList.add('active');
    document.querySelectorAll('.nav-btn').forEach((b) => b.classList.toggle('active', b.dataset.view === viewId));
}

/* ---------------- 인증 ---------------- */

function updateAuthUi() {
    const loggedIn = auth.isLoggedIn();
    document.getElementById('main-nav').classList.toggle('hidden', !loggedIn);
    document.getElementById('auth-info').classList.toggle('hidden', !loggedIn);
    if (loggedIn) {
        const account = auth.account || {};
        document.getElementById('auth-user').textContent =
            `${account.name || account.email || ''} (${account.role || ''})`;
        navigate('view-accounts');
    } else {
        showView('view-login');
    }
}

document.getElementById('form-login').addEventListener('submit', async (e) => {
    e.preventDefault();
    const form = e.target;
    try {
        const login = await api.login({ email: form.email.value, password: form.password.value });
        auth.save(login);
        form.reset();
        updateAuthUi();
        showSuccess(`${login.name || login.email}님, 환영합니다.`);
    } catch (err) { showError(err); }
});

document.getElementById('form-signup').addEventListener('submit', async (e) => {
    e.preventDefault();
    const form = e.target;
    const dto = {
        email: form.email.value,
        password: form.password.value,
        name: form.name.value,
        role: form.role.value,
    };
    try {
        await api.createAccount(dto);
        // 가입 직후 같은 자격으로 바로 로그인해 토큰을 확보한다
        const login = await api.login({ email: dto.email, password: dto.password });
        auth.save(login);
        form.reset();
        updateAuthUi();
        showSuccess('가입이 완료되어 자동으로 로그인했습니다.');
    } catch (err) { showError(err); }
});

document.getElementById('btn-logout').addEventListener('click', async () => {
    // 서버 쪽 리프레시 토큰도 폐기 (실패해도 로컬 로그아웃은 진행)
    const refreshToken = auth.refreshToken;
    if (refreshToken) {
        try { await api.revokeRefreshToken(refreshToken); } catch (e) { /* 무시 */ }
    }
    auth.clear();
    updateAuthUi();
    showSuccess('로그아웃되었습니다.');
});

// 토큰 만료(401) 시 로그인 화면으로 복귀
setUnauthorizedHandler(() => {
    updateAuthUi();
    showBanner('세션이 만료되었습니다. 다시 로그인하세요.', 'error');
});

function navigate(viewId) {
    showView(viewId);
    if (viewId === 'view-books') loadBooks();
    if (viewId === 'view-items') loadItems();
}

document.querySelectorAll('[data-view]').forEach((btn) => {
    btn.addEventListener('click', () => navigate(btn.dataset.view));
});

function renderPagination(containerId, page, onNavigate) {
    const el = document.getElementById(containerId);
    el.innerHTML = '';
    if (page.totalElements === 0) {
        el.innerHTML = '<span class="hint">결과가 없습니다.</span>';
        return;
    }
    const prevBtn = document.createElement('button');
    prevBtn.textContent = '이전';
    prevBtn.className = 'secondary';
    prevBtn.disabled = page.page <= 0;
    prevBtn.addEventListener('click', () => onNavigate(page.page - 1));

    const label = document.createElement('span');
    label.textContent = `${page.page + 1} / ${Math.max(page.totalPages, 1)} 페이지 (총 ${page.totalElements}건)`;

    const nextBtn = document.createElement('button');
    nextBtn.textContent = '다음';
    nextBtn.className = 'secondary';
    nextBtn.disabled = page.last;
    nextBtn.addEventListener('click', () => onNavigate(page.page + 1));

    el.append(prevBtn, label, nextBtn);
}

/* ---------------- 계정 ---------------- */

document.getElementById('form-create-account').addEventListener('submit', async (e) => {
    e.preventDefault();
    const form = e.target;
    const dto = {
        email: form.email.value,
        password: form.password.value,
        name: form.name.value,
        role: form.role.value,
    };
    try {
        const account = await api.createAccount(dto);
        state.recentAccounts.unshift(account);
        renderRecentAccounts();
        showSuccess(`계정이 등록되었습니다. id=${account.id}`);
        form.reset();
    } catch (err) { showError(err); }
});

document.getElementById('form-lookup-account').addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = e.target.accountId.value;
    const resultEl = document.getElementById('account-lookup-result');
    try {
        const account = await api.getAccount(id);
        resultEl.innerHTML = `<p>id=${account.id}, ${escapeHtml(account.email)}, ${escapeHtml(account.name)}, ${account.roleDescription}</p>`;
    } catch (err) {
        resultEl.innerHTML = '';
        showError(err);
    }
});

function renderRecentAccounts() {
    const tbody = document.getElementById('recent-accounts-body');
    tbody.innerHTML = state.recentAccounts.map((a) => `
        <tr><td>${a.id}</td><td>${escapeHtml(a.email)}</td><td>${escapeHtml(a.name)}</td><td>${a.roleDescription}</td></tr>
    `).join('');
}

/* ---------------- 단어장 ---------------- */

document.getElementById('form-create-book').addEventListener('submit', async (e) => {
    e.preventDefault();
    const form = e.target;
    const dto = { title: form.title.value, bookType: form.bookType.value, creatorId: Number(form.creatorId.value) };
    try {
        const book = await api.createBook(dto);
        showSuccess(`단어장이 생성되었습니다. id=${book.id}`);
        form.reset();
        loadBooks();
    } catch (err) { showError(err); }
});

document.getElementById('form-search-books').addEventListener('submit', (e) => {
    e.preventDefault();
    const form = e.target;
    state.books.filter = { bookType: form.bookType.value, creatorId: form.creatorId.value };
    state.books.page = 0;
    loadBooks();
});

async function loadBooks() {
    try {
        const params = { ...state.books.filter, page: state.books.page, size: PAGE_SIZE };
        const result = await api.searchBooks(params);
        renderBooks(result);
    } catch (err) { showError(err); }
}

function renderBooks(result) {
    const tbody = document.getElementById('books-body');
    tbody.innerHTML = result.content.map((b) => `
        <tr>
            <td>${b.id}</td>
            <td>${escapeHtml(b.title)}</td>
            <td>${BOOK_TYPE_LABEL[b.bookType] || b.bookType}</td>
            <td>${escapeHtml(b.creatorName)} (#${b.creatorId})</td>
            <td class="actions">
                <button data-action="book-detail" data-id="${b.id}">상세</button>
                <button class="secondary" data-action="book-edit" data-id="${b.id}" data-title="${escapeHtml(b.title)}">수정</button>
                <button class="danger" data-action="book-delete" data-id="${b.id}">삭제</button>
            </td>
        </tr>
    `).join('');
    renderPagination('books-pagination', result, (page) => { state.books.page = page; loadBooks(); });
}

document.getElementById('view-books').addEventListener('click', async (e) => {
    const action = e.target.dataset.action;
    if (!action) return;
    const id = e.target.dataset.id;
    if (action === 'book-detail') {
        openBookDetail(id);
    } else if (action === 'book-edit') {
        const newTitle = prompt('새 제목을 입력하세요', e.target.dataset.title);
        if (newTitle === null || newTitle.trim() === '') return;
        try { await api.updateBook(id, { title: newTitle }); showSuccess('단어장이 수정되었습니다.'); loadBooks(); }
        catch (err) { showError(err); }
    } else if (action === 'book-delete') {
        if (!confirm(`단어장 #${id}을(를) 삭제할까요?`)) return;
        try { await api.deleteBook(id); showSuccess('단어장이 삭제되었습니다.'); loadBooks(); }
        catch (err) { showError(err); }
    }
});

/* ---------------- 단어장 상세 (매핑) ---------------- */

async function openBookDetail(id) {
    state.selectedBookId = Number(id);
    showView('view-book-detail');
    try {
        const book = await api.getBook(id);
        document.getElementById('book-detail-title').textContent = `단어장: ${book.title}`;
        document.getElementById('book-detail-info').textContent =
            `id=${book.id} · ${BOOK_TYPE_LABEL[book.bookType] || book.bookType} · 생성자: ${book.creatorName}`;
        await loadBookItems();
    } catch (err) { showError(err); }
}

async function loadBookItems() {
    try {
        const items = await api.getBookItems(state.selectedBookId);
        const tbody = document.getElementById('book-items-body');
        tbody.innerHTML = items.map((bi) => `
            <tr>
                <td>${bi.id}</td>
                <td>${escapeHtml(bi.vocaItem.word)}</td>
                <td>${escapeHtml(bi.vocaItem.meaning)}</td>
                <td>${PART_OF_SPEECH_LABEL[bi.vocaItem.partOfSpeech] || bi.vocaItem.partOfSpeech}</td>
                <td class="actions">
                    <button class="secondary" data-action="item-media" data-id="${bi.vocaItem.id}">영상 관리</button>
                    <button class="danger" data-action="book-item-remove" data-id="${bi.id}">제거</button>
                </td>
            </tr>
        `).join('');
    } catch (err) { showError(err); }
}

document.getElementById('form-add-book-item').addEventListener('submit', async (e) => {
    e.preventDefault();
    const vocaItemId = e.target.vocaItemId.value;
    try {
        await api.addItemToBook(state.selectedBookId, Number(vocaItemId));
        showSuccess('단어가 추가되었습니다.');
        e.target.reset();
        loadBookItems();
    } catch (err) { showError(err); }
});

document.getElementById('view-book-detail').addEventListener('click', async (e) => {
    const action = e.target.dataset.action;
    if (!action) return;
    const id = e.target.dataset.id;
    if (action === 'book-item-remove') {
        if (!confirm('이 단어를 단어장에서 제거할까요?')) return;
        try { await api.removeBookItem(state.selectedBookId, id); showSuccess('제거되었습니다.'); loadBookItems(); }
        catch (err) { showError(err); }
    } else if (action === 'item-media') {
        openItemDetail(id);
    }
});

/* ---------------- 단어 ---------------- */

document.getElementById('form-create-item').addEventListener('submit', async (e) => {
    e.preventDefault();
    const form = e.target;
    const dto = { word: form.word.value, meaning: form.meaning.value, partOfSpeech: form.partOfSpeech.value };
    try {
        const item = await api.createItem(dto);
        showSuccess(`단어가 생성(또는 기존 단어 재사용)되었습니다. id=${item.id}`);
        form.reset();
        loadItems();
    } catch (err) { showError(err); }
});

document.getElementById('form-search-items').addEventListener('submit', (e) => {
    e.preventDefault();
    const form = e.target;
    state.items.filter = { keyword: form.keyword.value, partOfSpeech: form.partOfSpeech.value };
    state.items.page = 0;
    loadItems();
});

async function loadItems() {
    try {
        const params = { ...state.items.filter, page: state.items.page, size: PAGE_SIZE };
        const result = await api.searchItems(params);
        renderItems(result);
    } catch (err) { showError(err); }
}

function renderItems(result) {
    const tbody = document.getElementById('items-body');
    tbody.innerHTML = result.content.map((i) => `
        <tr>
            <td>${i.id}</td>
            <td>${escapeHtml(i.word)}</td>
            <td>${escapeHtml(i.meaning)}</td>
            <td>${PART_OF_SPEECH_LABEL[i.partOfSpeech] || i.partOfSpeech}</td>
            <td>${formatDate(i.updatedAt)}</td>
            <td class="actions">
                <button data-action="item-detail" data-id="${i.id}">영상 관리</button>
                <button class="secondary" data-action="item-edit" data-id="${i.id}" data-meaning="${escapeHtml(i.meaning)}">수정</button>
                <button class="danger" data-action="item-delete" data-id="${i.id}">삭제</button>
            </td>
        </tr>
    `).join('');
    renderPagination('items-pagination', result, (page) => { state.items.page = page; loadItems(); });
}

document.getElementById('view-items').addEventListener('click', async (e) => {
    const action = e.target.dataset.action;
    if (!action) return;
    const id = e.target.dataset.id;
    if (action === 'item-detail') {
        openItemDetail(id);
    } else if (action === 'item-edit') {
        const newMeaning = prompt('새 뜻을 입력하세요', e.target.dataset.meaning);
        if (newMeaning === null || newMeaning.trim() === '') return;
        try { await api.updateItem(id, { meaning: newMeaning }); showSuccess('단어가 수정되었습니다.'); loadItems(); }
        catch (err) { showError(err); }
    } else if (action === 'item-delete') {
        if (!confirm(`단어 #${id}를 삭제할까요?`)) return;
        try { await api.deleteItem(id); showSuccess('단어가 삭제되었습니다.'); loadItems(); }
        catch (err) { showError(err); }
    }
});

/* ---------------- 단어 상세 (영상 관리) ---------------- */

async function openItemDetail(id) {
    state.selectedItemId = Number(id);
    showView('view-item-detail');
    try {
        const item = await api.getItem(id);
        document.getElementById('item-detail-title').textContent = `단어: ${item.word}`;
        document.getElementById('item-detail-info').textContent =
            `id=${item.id} · 뜻: ${item.meaning} · 품사: ${item.partOfSpeechDescription}`;
        await loadMedia();
    } catch (err) { showError(err); }
}

async function loadMedia() {
    try {
        const media = await api.getMedia(state.selectedItemId);
        renderMediaSlots(media);
    } catch (err) { showError(err); }
}

function renderMediaSlots(mediaList) {
    const container = document.getElementById('media-slots');
    container.innerHTML = '';
    MEDIA_CATEGORIES.forEach((category) => {
        const media = mediaList.find((m) => m.mediaCategory === category && m.mediaType === MEDIA_TYPE);
        const slot = document.createElement('div');
        slot.className = 'card media-slot';

        const title = document.createElement('h3');
        title.textContent = MEDIA_CATEGORY_LABEL[category];
        slot.appendChild(title);

        if (media) {
            const videoEl = document.createElement('video');
            videoEl.controls = true;
            // 스트리밍 엔드포인트도 JWT 인증이 필요해 인증 헤더를 붙인 blob으로 로드한다
            api.fetchMediaObjectUrl(media.id)
                .then((url) => { videoEl.src = url; })
                .catch((err) => showError(err));
            slot.appendChild(videoEl);

            const info = document.createElement('p');
            info.className = 'hint';
            info.textContent = `${media.uploadFileName} · ${(media.fileSize / 1024).toFixed(1)} KB`;
            slot.appendChild(info);

            const deleteBtn = document.createElement('button');
            deleteBtn.className = 'danger';
            deleteBtn.textContent = '삭제';
            deleteBtn.addEventListener('click', async () => {
                if (!confirm('이 영상을 삭제할까요?')) return;
                try { await api.deleteMedia(state.selectedItemId, category, MEDIA_TYPE); showSuccess('영상이 삭제되었습니다.'); loadMedia(); }
                catch (err) { showError(err); }
            });
            slot.appendChild(deleteBtn);
        } else {
            const empty = document.createElement('div');
            empty.className = 'empty';
            empty.textContent = '업로드된 영상 없음';
            slot.appendChild(empty);
        }

        const fileInput = document.createElement('input');
        fileInput.type = 'file';
        fileInput.accept = 'video/mp4,video/webm,video/quicktime';

        const uploadBtn = document.createElement('button');
        uploadBtn.textContent = media ? '교체 업로드' : '업로드';
        uploadBtn.style.marginTop = '8px';
        uploadBtn.addEventListener('click', async () => {
            const file = fileInput.files[0];
            if (!file) { showError(new Error('파일을 선택하세요.')); return; }
            try {
                await api.uploadMedia(state.selectedItemId, category, MEDIA_TYPE, file);
                showSuccess('영상이 업로드되었습니다.');
                loadMedia();
            } catch (err) { showError(err); }
        });

        slot.appendChild(fileInput);
        slot.appendChild(uploadBtn);
        container.appendChild(slot);
    });
}

/* ---------------- 초기화 ---------------- */
// 저장된 토큰이 있으면 바로 콘솔로, 없으면 로그인 화면으로
updateAuthUi();
