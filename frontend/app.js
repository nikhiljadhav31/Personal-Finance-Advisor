const API_BASE = 'http://localhost:8080/api';

const authPanel = document.getElementById('auth-panel');
const dashboard = document.getElementById('dashboard');
const logoutBtn = document.getElementById('logout-btn');
const notification = document.getElementById('notification');
const showRegister = document.getElementById('show-register');
const showLogin = document.getElementById('show-login');
const registerCard = document.getElementById('register-card');

const loginForm = document.getElementById('login-form');
const registerForm = document.getElementById('register-form');
const categoryForm = document.getElementById('category-form');
const incomeForm = document.getElementById('income-form');
const expenseForm = document.getElementById('expense-form');

const categoryCount = document.getElementById('category-count');
const incomeCount = document.getElementById('income-count');
const expenseCount = document.getElementById('expense-count');
const budgetCount = document.getElementById('budget-count');
const goalCount = document.getElementById('goal-count');

const categoryList = document.getElementById('category-list');
const incomeList = document.getElementById('income-list');
const expenseList = document.getElementById('expense-list');
const budgetList = document.getElementById('budget-list');
const goalList = document.getElementById('goal-list');
const expenseCategory = document.getElementById('expense-category');
const budgetCategory = document.getElementById('budget-category');
const budgetForm = document.getElementById('budget-form');
const goalForm = document.getElementById('goal-form');

function showNotification(message, type = 'success') {
  notification.textContent = message;
  notification.className = `notification ${type}`;
  notification.classList.remove('hidden');
  setTimeout(() => notification.classList.add('hidden'), 4000);
}

function setAuthState(loggedIn) {
  authPanel.classList.toggle('hidden', loggedIn);
  dashboard.classList.toggle('hidden', !loggedIn);
  logoutBtn.classList.toggle('hidden', !loggedIn);
}

function getToken() {
  return localStorage.getItem('token');
}

function setToken(token) {
  localStorage.setItem('token', token);
}

function clearToken() {
  localStorage.removeItem('token');
}

function buildHeaders() {
  const headers = { 'Content-Type': 'application/json' };
  const token = getToken();
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  return headers;
}

async function request(path, options = {}) {
  let response;
  try {
    response = await fetch(`${API_BASE}${path}`, {
      headers: buildHeaders(),
      ...options,
    });
  } catch (networkError) {
    console.error(`Request to ${path} failed`, networkError);
    throw new Error('Cannot reach the server. Please check your connection and try again.');
  }

  const body = await response.json().catch(() => null);

  if (!response.ok) {
    if (response.status === 401 && !path.startsWith('/auth/')) {
      clearToken();
      setAuthState(false);
    }
    const message = body && body.message ? body.message : `Request failed (HTTP ${response.status})`;
    console.error(`Request to ${path} failed: ${message}`);
    throw new Error(message);
  }

  if (!body) {
    throw new Error('Server returned an unreadable response');
  }
  return body;
}

function formatMoney(value) {
  return Number(value).toFixed(2);
}

function renderCategories(categories) {
  categoryCount.textContent = categories.length;
  categoryList.innerHTML = categories.map(item => `
    <li>
      <span>${item.name} ${item.icon ? '(' + item.icon + ')' : ''}</span>
      <button class="small-button" onclick="deleteCategory(${item.id})">Delete</button>
    </li>
  `).join('') || '<li>No categories yet</li>';
}

function renderIncomes(incomes) {
  incomeCount.textContent = incomes.length;
  incomeList.innerHTML = incomes.map(item => `
    <li>
      <span>${formatMoney(item.amount)} · ${item.source} · ${item.date}</span>
      <button class="small-button" onclick="deleteIncome(${item.id})">Delete</button>
    </li>
  `).join('') || '<li>No incomes yet</li>';
}

function renderExpenses(expenses) {
  expenseCount.textContent = expenses.length;
  expenseList.innerHTML = expenses.map(item => `
    <li>
      <span>${formatMoney(item.amount)} · ${item.category?.name || 'Unknown'} · ${item.date}</span>
      <button class="small-button" onclick="deleteExpense(${item.id})">Delete</button>
    </li>
  `).join('') || '<li>No expenses yet</li>';
}

function renderBudgets(budgets) {
  budgetCount.textContent = budgets.length;
  budgetList.innerHTML = budgets.map(item => `
    <li>
      <span>${item.categoryName} · ${formatMoney(item.limitAmount)} limit · ${item.month}/${item.year} · ${item.percentage?.toFixed(1) || 0}%</span>
      <button class="small-button" onclick="deleteBudget(${item.id})">Delete</button>
    </li>
  `).join('') || '<li>No budgets yet</li>';
}

function renderGoals(goals) {
  goalCount.textContent = goals.length;
  goalList.innerHTML = goals.map(item => `
    <li>
      <span>${item.goalName} · ${formatMoney(item.currentAmount)} / ${formatMoney(item.targetAmount)} · ${item.status} · due ${item.deadline}</span>
      <button class="small-button" onclick="deleteGoal(${item.id})">Delete</button>
    </li>
  `).join('') || '<li>No savings goals yet</li>';
}

async function loadDashboard() {
  try {
    const [categories, incomes, expenses, budgets, goals] = await Promise.all([
      request('/categories'),
      request('/incomes'),
      request('/expenses'),
      request('/budgets'),
      request('/savings-goals'),
    ]);

    renderCategories(categories.data ?? []);
    renderIncomes(incomes.data ?? []);
    renderExpenses(expenses.data ?? []);
    renderBudgets(budgets.data ?? []);
    renderGoals(goals.data ?? []);

    const categoryOptions = (categories.data ?? []).map(item => `<option value="${item.id}">${item.name}</option>`).join('');
    expenseCategory.innerHTML = '<option value="">Select category</option>' + categoryOptions;
    budgetCategory.innerHTML = '<option value="">Select category</option>' + categoryOptions;
  } catch (error) {
    showNotification(error.message, 'error');
  }
}

async function login(event) {
  event.preventDefault();
  const email = document.getElementById('login-email').value.trim();
  const password = document.getElementById('login-password').value.trim();

  try {
    const result = await request('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    });
    if (!result.data || !result.data.token) {
      throw new Error(result.message || 'Login did not return a token');
    }
    setToken(result.data.token);
    setAuthState(true);
    showNotification('Logged in successfully');
    await loadDashboard();
  } catch (error) {
    showNotification(error.message, 'error');
  }
}

async function register(event) {
  event.preventDefault();
  const name = document.getElementById('register-name').value.trim();
  const email = document.getElementById('register-email').value.trim();
  const password = document.getElementById('register-password').value.trim();

  try {
    const result = await request('/auth/register', {
      method: 'POST',
      body: JSON.stringify({ name, email, password }),
    });
    if (!result.data || !result.data.token) {
      throw new Error(result.message || 'Registration did not return a token');
    }
    setToken(result.data.token);
    setAuthState(true);
    showNotification('Account created and logged in');
    await loadDashboard();
  } catch (error) {
    showNotification(error.message, 'error');
  }
}

async function addCategory(event) {
  event.preventDefault();
  const name = document.getElementById('category-name').value.trim();
  const icon = document.getElementById('category-icon').value.trim();
  const colorCode = document.getElementById('category-color').value.trim();

  try {
    await request('/categories', {
      method: 'POST',
      body: JSON.stringify({ name, icon, colorCode }),
    });
    document.getElementById('category-name').value = '';
    document.getElementById('category-icon').value = '';
    document.getElementById('category-color').value = '';
    showNotification('Category added');
    await loadDashboard();
  } catch (error) {
    showNotification(error.message, 'error');
  }
}

async function addIncome(event) {
  event.preventDefault();
  const amount = document.getElementById('income-amount').value;
  const source = document.getElementById('income-source').value.trim();
  const date = document.getElementById('income-date').value;

  try {
    await request('/incomes', {
      method: 'POST',
      body: JSON.stringify({ amount: Number(amount), source, date }),
    });
    document.getElementById('income-amount').value = '';
    document.getElementById('income-source').value = '';
    document.getElementById('income-date').value = '';
    showNotification('Income saved');
    await loadDashboard();
  } catch (error) {
    showNotification(error.message, 'error');
  }
}

async function addExpense(event) {
  event.preventDefault();
  const amount = document.getElementById('expense-amount').value;
  const categoryId = document.getElementById('expense-category').value;
  const date = document.getElementById('expense-date').value;

  if (!categoryId) {
    showNotification('Please select a category', 'error');
    return;
  }

  try {
    await request('/expenses', {
      method: 'POST',
      body: JSON.stringify({ amount: Number(amount), categoryId: Number(categoryId), date }),
    });
    document.getElementById('expense-amount').value = '';
    document.getElementById('expense-category').value = '';
    document.getElementById('expense-date').value = '';
    showNotification('Expense saved');
    await loadDashboard();
  } catch (error) {
    showNotification(error.message, 'error');
  }
}

async function addBudget(event) {
  event.preventDefault();
  const categoryId = document.getElementById('budget-category').value;
  const amount = document.getElementById('budget-amount').value;
  const month = document.getElementById('budget-month').value;
  const year = document.getElementById('budget-year').value;

  if (!categoryId) {
    showNotification('Please select a category for the budget', 'error');
    return;
  }

  try {
    await request('/budgets', {
      method: 'POST',
      body: JSON.stringify({ categoryId: Number(categoryId), limitAmount: Number(amount), month: Number(month), year: Number(year) }),
    });
    document.getElementById('budget-category').value = '';
    document.getElementById('budget-amount').value = '';
    document.getElementById('budget-month').value = '';
    document.getElementById('budget-year').value = '';
    showNotification('Budget saved');
    await loadDashboard();
  } catch (error) {
    showNotification(error.message, 'error');
  }
}

async function addGoal(event) {
  event.preventDefault();
  const name = document.getElementById('goal-name').value.trim();
  const amount = document.getElementById('goal-amount').value;
  const deadline = document.getElementById('goal-deadline').value;

  try {
    await request('/savings-goals', {
      method: 'POST',
      body: JSON.stringify({ goalName: name, targetAmount: Number(amount), deadline }),
    });
    document.getElementById('goal-name').value = '';
    document.getElementById('goal-amount').value = '';
    document.getElementById('goal-deadline').value = '';
    showNotification('Savings goal created');
    await loadDashboard();
  } catch (error) {
    showNotification(error.message, 'error');
  }
}

async function deleteCategory(id) {
  try {
    await request(`/categories/${id}`, { method: 'DELETE' });
    showNotification('Category deleted');
    await loadDashboard();
  } catch (error) {
    showNotification(error.message, 'error');
  }
}

async function deleteIncome(id) {
  try {
    await request(`/incomes/${id}`, { method: 'DELETE' });
    showNotification('Income deleted');
    await loadDashboard();
  } catch (error) {
    showNotification(error.message, 'error');
  }
}

async function deleteExpense(id) {
  try {
    await request(`/expenses/${id}`, { method: 'DELETE' });
    showNotification('Expense deleted');
    await loadDashboard();
  } catch (error) {
    showNotification(error.message, 'error');
  }
}

async function deleteBudget(id) {
  try {
    await request(`/budgets/${id}`, { method: 'DELETE' });
    showNotification('Budget deleted');
    await loadDashboard();
  } catch (error) {
    showNotification(error.message, 'error');
  }
}

async function deleteGoal(id) {
  try {
    await request(`/savings-goals/${id}`, { method: 'DELETE' });
    showNotification('Savings goal deleted');
    await loadDashboard();
  } catch (error) {
    showNotification(error.message, 'error');
  }
}

function logout() {
  clearToken();
  setAuthState(false);
  showNotification('Logged out');
}

showRegister.addEventListener('click', () => {
  registerCard.classList.remove('hidden');
  loginForm.closest('.auth-card').classList.add('hidden');
});

showLogin.addEventListener('click', () => {
  registerCard.classList.add('hidden');
  loginForm.closest('.auth-card').classList.remove('hidden');
});

loginForm.addEventListener('submit', login);
registerForm.addEventListener('submit', register);
categoryForm.addEventListener('submit', addCategory);
incomeForm.addEventListener('submit', addIncome);
expenseForm.addEventListener('submit', addExpense);
budgetForm.addEventListener('submit', addBudget);
goalForm.addEventListener('submit', addGoal);
logoutBtn.addEventListener('click', logout);

(function init() {
  if (getToken()) {
    setAuthState(true);
    loadDashboard().catch(error => showNotification(error.message, 'error'));
  } else {
    setAuthState(false);
  }
})();
