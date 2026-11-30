// Frontend for the Personal Finance Tracker REST API (served by Spring Boot from /static).
// All user text is inserted with textContent, never innerHTML, so it cannot inject HTML.

const API = '/api/transactions';
const money = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' });

const state = {
  month: currentMonth(), // "2025-11", or null for all time
  editingId: null,
};

const els = {
  month: document.getElementById('month'),
  allTime: document.getElementById('allTime'),
  income: document.getElementById('income'),
  expense: document.getElementById('expense'),
  balance: document.getElementById('balance'),
  form: document.getElementById('txnForm'),
  formTitle: document.getElementById('formTitle'),
  submitBtn: document.getElementById('submitBtn'),
  cancelEdit: document.getElementById('cancelEdit'),
  formErrors: document.getElementById('formErrors'),
  categoryList: document.getElementById('categoryList'),
  categories: document.getElementById('categories'),
  list: document.getElementById('list'),
  count: document.getElementById('count'),
  empty: document.getElementById('empty'),
};

function currentMonth() {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
}

function today() {
  const now = new Date();
  const local = new Date(now.getTime() - now.getTimezoneOffset() * 60000);
  return local.toISOString().slice(0, 10);
}

function monthQuery() {
  return state.month ? `?month=${encodeURIComponent(state.month)}` : '';
}

// fetch wrapper: parses JSON and turns error responses (RFC 7807 problem details) into exceptions
async function request(url, options = {}) {
  const response = await fetch(url, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
  });
  if (response.status === 204) {
    return null;
  }
  const body = await response.json().catch(() => null);
  if (!response.ok) {
    const error = new Error((body && body.detail) || `Request failed (${response.status})`);
    error.body = body;
    throw error;
  }
  return body;
}

async function refresh() {
  try {
    const [transactions, summary, categories] = await Promise.all([
      request(API + monthQuery()),
      request(`${API}/summary${monthQuery()}`),
      request(`${API}/categories`),
    ]);
    renderTransactions(transactions);
    renderSummary(summary);
    renderCategoryOptions(categories);
  } catch (error) {
    showErrors([error.message]);
  }
}

function renderSummary(summary) {
  els.income.textContent = money.format(summary.totalIncome);
  els.expense.textContent = money.format(summary.totalExpense);
  els.balance.textContent = money.format(summary.balance);
  els.balance.classList.toggle('negative', Number(summary.balance) < 0);

  els.categories.replaceChildren();
  const entries = Object.entries(summary.expenseByCategory);
  if (entries.length === 0) {
    els.categories.append(element('p', 'muted', 'No expenses in this period.'));
    return;
  }
  const largest = Number(entries[0][1]);
  for (const [category, amount] of entries) {
    const row = element('div', 'category-row');
    const label = element('div', 'category-label');
    label.append(element('span', '', category), element('span', 'muted', money.format(amount)));
    const bar = element('div', 'bar');
    const fill = element('div', 'bar-fill');
    fill.style.width = `${Math.max(4, (Number(amount) / largest) * 100)}%`;
    bar.append(fill);
    row.append(label, bar);
    els.categories.append(row);
  }
}

function renderTransactions(transactions) {
  els.list.replaceChildren();
  els.empty.hidden = transactions.length > 0;
  els.count.textContent = `${transactions.length} ${transactions.length === 1 ? 'entry' : 'entries'}`;

  for (const t of transactions) {
    const item = element('li', 'txn');

    const info = element('div', 'txn-info');
    const title = element('div', 'txn-title', t.title);
    const meta = element('div', 'txn-meta');
    meta.append(element('span', '', formatDate(t.date)));
    if (t.category) {
      meta.append(element('span', 'chip', t.category));
    }
    info.append(title, meta);
    if (t.note) {
      info.append(element('div', 'txn-note', t.note));
    }

    const side = element('div', 'txn-side');
    const sign = t.type === 'INCOME' ? '+' : '−';
    side.append(element('div', `txn-amount ${t.type === 'INCOME' ? 'income' : 'expense'}`,
      `${sign}${money.format(t.amount)}`));

    const buttons = element('div', 'txn-actions');
    const edit = element('button', 'link', 'Edit');
    edit.type = 'button';
    edit.addEventListener('click', () => startEdit(t));
    const remove = element('button', 'link danger', 'Delete');
    remove.type = 'button';
    remove.addEventListener('click', () => deleteTransaction(t));
    buttons.append(edit, remove);
    side.append(buttons);

    item.append(info, side);
    els.list.append(item);
  }
}

function renderCategoryOptions(categories) {
  els.categoryList.replaceChildren(...categories.map((c) => {
    const option = document.createElement('option');
    option.value = c;
    return option;
  }));
}

function element(tag, className, text) {
  const el = document.createElement(tag);
  if (className) el.className = className;
  if (text !== undefined) el.textContent = text;
  return el;
}

function formatDate(isoDate) {
  const [year, month, day] = isoDate.split('-').map(Number);
  return new Date(year, month - 1, day).toLocaleDateString('en-IN', {
    day: 'numeric', month: 'short', year: 'numeric',
  });
}

function showErrors(messages) {
  els.formErrors.replaceChildren(...messages.map((m) => element('li', '', m)));
  els.formErrors.hidden = messages.length === 0;
}

function formData() {
  const data = Object.fromEntries(new FormData(els.form));
  return {
    title: data.title.trim(),
    amount: data.amount === '' ? null : Number(data.amount),
    type: data.type,
    date: data.date || null,
    category: data.category.trim() || null,
    note: data.note.trim() || null,
  };
}

function startEdit(t) {
  state.editingId = t.id;
  els.form.elements.title.value = t.title;
  els.form.elements.amount.value = t.amount;
  els.form.elements.type.value = t.type;
  els.form.elements.date.value = t.date;
  els.form.elements.category.value = t.category || '';
  els.form.elements.note.value = t.note || '';
  els.formTitle.textContent = 'Edit transaction';
  els.submitBtn.textContent = 'Save changes';
  els.cancelEdit.hidden = false;
  showErrors([]);
  els.form.scrollIntoView({ behavior: 'smooth', block: 'start' });
}

function resetForm() {
  state.editingId = null;
  els.form.reset();
  els.form.elements.date.value = today();
  els.formTitle.textContent = 'Add transaction';
  els.submitBtn.textContent = 'Add transaction';
  els.cancelEdit.hidden = true;
  showErrors([]);
}

async function deleteTransaction(t) {
  if (!confirm(`Delete "${t.title}"?`)) return;
  try {
    await request(`${API}/${t.id}`, { method: 'DELETE' });
    if (state.editingId === t.id) resetForm();
    await refresh();
  } catch (error) {
    showErrors([error.message]);
  }
}

els.form.addEventListener('submit', async (event) => {
  event.preventDefault();
  const editing = state.editingId !== null;
  try {
    await request(editing ? `${API}/${state.editingId}` : API, {
      method: editing ? 'PUT' : 'POST',
      body: JSON.stringify(formData()),
    });
    resetForm();
    await refresh();
  } catch (error) {
    // Validation errors come back as { errors: { field: message } }
    const fieldErrors = error.body && error.body.errors ? Object.values(error.body.errors) : [];
    showErrors(fieldErrors.length ? fieldErrors : [error.message]);
  }
});

els.cancelEdit.addEventListener('click', resetForm);

els.month.addEventListener('change', () => {
  state.month = els.month.value || null;
  refresh();
});

els.allTime.addEventListener('click', () => {
  state.month = null;
  els.month.value = '';
  refresh();
});

els.month.value = state.month;
resetForm();
refresh();
