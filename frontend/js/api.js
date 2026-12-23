const API_BASE = "http://localhost:8080";

const STORAGE_KEYS = {
  user: "tipidbuddyUser",
  cart: "tipidbuddyCart"
};

const getUser = () => {
  try { return JSON.parse(localStorage.getItem(STORAGE_KEYS.user) || "null"); }
  catch { return null; }
};

const saveUser = (user) => {
  // Store the exact account fields returned by the backend.
  const account = {
    userId: user.userId,
    email: user.email,
    role: user.role,
    storeName: user.storeName ?? null,
    token: user.token
  };
  localStorage.setItem(STORAGE_KEYS.user, JSON.stringify(account));
};

const getCart = () => {
  try { return JSON.parse(localStorage.getItem(STORAGE_KEYS.cart) || "[]"); }
  catch { return []; }
};

const saveCart = (cart) => localStorage.setItem(STORAGE_KEYS.cart, JSON.stringify(cart));

async function apiRequest(path, options = {}) {
  const user = getUser();
  const headers = { "Content-Type": "application/json", ...(options.headers || {}) };
  if (options.auth) {
    if (!user?.token) throw new Error("Please log in first.");
    headers.Authorization = `Bearer ${user.token}`;
  }

  let response;
  try {
    response = await fetch(`${API_BASE}${path}`, {
      method: options.method || "GET",
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body)
    });
  } catch (error) {
    throw new Error("Could not connect to the backend. Check that it is running and that API_BASE is correct.");
  }

  const data = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(data.error || `Request failed (${response.status}).`);
  return data;
}

function showMessage(message, type = "error") {
  const box = document.getElementById("message");
  if (!box) return;
  box.textContent = message;
  box.className = `message show ${type}`;
}

function clearMessage() {
  const box = document.getElementById("message");
  if (box) {
    box.textContent = "";
    box.className = "message";
  }
}

function requireRole(role) {
  const user = getUser();
  if (!user) {
    window.location.href = "login.html";
    return false;
  }
  if (user.role !== role) {
    window.location.href = user.role === "SELLER" ? "seller.html" : "index.html";
    return false;
  }
  return true;
}

function updateNavigation() {
  const user = getUser();
  document.querySelectorAll("[data-guest-only]").forEach(el => el.hidden = !!user);
  document.querySelectorAll("[data-auth-only]").forEach(el => el.hidden = !user);
  document.querySelectorAll("[data-customer-only]").forEach(el => el.hidden = user?.role !== "CUSTOMER");
  document.querySelectorAll("[data-seller-only]").forEach(el => el.hidden = user?.role !== "SELLER");
  const logout = document.getElementById("logout-button");
  logout?.addEventListener("click", () => {
    localStorage.removeItem(STORAGE_KEYS.user);
    window.location.href = "login.html";
  });
}

function money(value) {
  return new Intl.NumberFormat("en-PH", { style: "currency", currency: "PHP" }).format(Number(value) || 0);
}

function categoryLabel(category) {
  return ({ SARI_SARI: "Sari-sari", WET_MARKET: "Wet market", FOOD: "Food" })[category] || category;
}

function escapeHTML(value) {
  return String(value ?? "").replace(/[&<>"']/g, char => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
  })[char]);
}

async function uploadProductImage(file) {
  const user = getUser();
  if (!user?.token) throw new Error("Please log in first.");
  const formData = new FormData();
  formData.append("file", file);

  let response;
  try {
    response = await fetch(`${API_BASE}/api/seller/products/upload-image`, {
      method: "POST",
      headers: { Authorization: `Bearer ${user.token}` },
      body: formData
    });
  } catch (error) {
    throw new Error("Could not connect to the backend. Check that it is running.");
  }

  const data = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(data.error || `Upload failed (${response.status}).`);
  return data.imageUrl;
}

function resolveImageUrl(imageUrl) {
  if (!imageUrl) return "assets/kiko%20the%20carabao.png";
  if (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) return imageUrl;
  return `${API_BASE}${imageUrl}`;
}

// LOGIN AND REGISTER
function initLoginPage() {
  const user = getUser();
  if (user) {
    window.location.href = user.role === "SELLER" ? "seller.html" : "index.html";
    return;
  }

  const roleSelect = document.getElementById("register-role");
  const storeGroup = document.getElementById("store-name-group");
  const storeInput = document.getElementById("register-store-name");
  const updateStoreField = () => {
    const seller = roleSelect.value === "SELLER";
    storeGroup.hidden = !seller;
    storeInput.required = seller;
    if (!seller) storeInput.value = "";
  };
  roleSelect.addEventListener("change", updateStoreField);
  updateStoreField();

  document.getElementById("login-form").addEventListener("submit", async event => {
    event.preventDefault();
    clearMessage();
    const form = new FormData(event.currentTarget);
    try {
      const result = await apiRequest("/api/auth/login", {
        method: "POST",
        body: { email: form.get("email"), password: form.get("password") }
      });
      saveUser(result);
      window.location.href = result.role === "SELLER" ? "seller.html" : "index.html";
    } catch (error) { showMessage(error.message); }
  });

  document.getElementById("register-form").addEventListener("submit", async event => {
    event.preventDefault();
    clearMessage();
    const form = new FormData(event.currentTarget);
    const body = {
      email: form.get("email"),
      password: form.get("password"),
      role: form.get("role")
    };
    if (body.role === "SELLER") body.storeName = form.get("storeName").trim();
    try {
      const result = await apiRequest("/api/auth/register", { method: "POST", body });
      saveUser(result);
      window.location.href = result.role === "SELLER" ? "seller.html" : "index.html";
    } catch (error) { showMessage(error.message); }
  });
}

// CUSTOMER MARKETPLACE AND CART
let productsCache = [];

async function loadProducts() {
  clearMessage();
  const category = document.getElementById("category-filter").value;
  const query = document.getElementById("search-input").value.trim();
  const params = new URLSearchParams();
  if (category) params.set("category", category);
  if (query) params.set("q", query);
  const url = `/api/products${params.toString() ? `?${params.toString()}` : ""}`;
  const container = document.getElementById("product-list");
  try {
    productsCache = await apiRequest(url);
    renderProducts();
  } catch (error) {
    container.innerHTML = "";
    showMessage(error.message);
  }
}

function renderProducts() {
  const container = document.getElementById("product-list");
  if (!productsCache.length) {
    container.innerHTML = '<p class="muted">No available products found.</p>';
    return;
  }
  container.innerHTML = productsCache.map(product => `
    <article class="product-card">
      <img class="product-image" src="${escapeHTML(resolveImageUrl(product.imageUrl))}" alt="${escapeHTML(product.name)}" onerror="this.onerror=null;this.src='assets/kiko%20the%20carabao.png';">
      <div class="product-top">
        <div><h3>${escapeHTML(product.name)}</h3><p class="store-name">${escapeHTML(product.storeName)}</p></div>
        <span class="category-tag">${escapeHTML(categoryLabel(product.category))}</span>
      </div>
      ${(product.storeDescription || product.storeAddress || product.storeContactNumber) ? `
        <div class="store-meta">
          ${product.storeDescription ? `<p>${escapeHTML(product.storeDescription)}</p>` : ""}
          ${product.storeAddress ? `<p>${escapeHTML(product.storeAddress)}</p>` : ""}
          ${product.storeContactNumber ? `<p>Contact: ${escapeHTML(product.storeContactNumber)}</p>` : ""}
        </div>
      ` : ""}
      <div class="product-bottom">
        <div><div class="price">${money(product.price)}</div><div class="stock">${Number(product.stockQuantity)} in stock</div></div>
        <button class="btn btn-primary add-to-cart" data-product-id="${Number(product.id)}" type="button">Add</button>
      </div>
    </article>
  `).join("");
  container.querySelectorAll(".add-to-cart").forEach(button => {
    button.addEventListener("click", () => addToCart(Number(button.dataset.productId)));
  });
}

function addToCart(productId) {
  const product = productsCache.find(item => Number(item.id) === productId);
  if (!product) return;
  const cart = getCart();
  const existing = cart.find(item => Number(item.productId) === productId);
  if (existing) existing.quantity += 1;
  else cart.push({ productId, quantity: 1, name: product.name, price: product.price, storeName: product.storeName });
  saveCart(cart);
  renderCart();
  showMessage(`${product.name} added to your cart.`, "success");
}

function changeCartQuantity(productId, change) {
  const cart = getCart();
  const item = cart.find(row => Number(row.productId) === productId);
  if (!item) return;
  item.quantity += change;
  saveCart(cart.filter(row => row.quantity > 0));
  renderCart();
}

function renderCart() {
  const cart = getCart();
  const container = document.getElementById("cart-items");
  if (!container) return;
  container.innerHTML = cart.length ? cart.map(item => `
    <div class="cart-row">
      <div><strong>${escapeHTML(item.name || `Product #${item.productId}`)}</strong><small>${money(item.price)} each</small></div>
      <div class="qty-controls">
        <button type="button" data-change="-1" data-id="${Number(item.productId)}" aria-label="Decrease quantity">−</button>
        <span>${Number(item.quantity)}</span>
        <button type="button" data-change="1" data-id="${Number(item.productId)}" aria-label="Increase quantity">+</button>
      </div>
    </div>
  `).join("") : '<p class="muted small">Your cart is empty.</p>';
  const total = cart.reduce((sum, item) => sum + Number(item.price || 0) * Number(item.quantity || 0), 0);
  document.getElementById("cart-total").textContent = money(total);
  container.querySelectorAll("button[data-change]").forEach(button => {
    button.addEventListener("click", () => changeCartQuantity(Number(button.dataset.id), Number(button.dataset.change)));
  });
}

async function checkout() {
  clearMessage();
  const user = getUser();
  if (!user || user.role !== "CUSTOMER") {
    showMessage("Please log in with a customer account to checkout.");
    return;
  }
  const cart = getCart();
  if (!cart.length) {
    showMessage("Your cart is empty.");
    return;
  }
  const items = cart.map(item => ({ productId: Number(item.productId), quantity: Number(item.quantity) }));
  const button = document.getElementById("checkout-button");
  button.disabled = true;
  button.textContent = "Processing...";
  try {
    const result = await apiRequest("/api/orders", {
      method: "POST",
      auth: true,
      body: { items }
    });
    saveCart([]);
    renderCart();
    showMessage(`Order #${result.orderId} placed successfully. Total: ${money(result.totalAmount)}.`, "success");
  } catch (error) {
    showMessage(error.message);
  } finally {
    button.disabled = false;
    button.textContent = "Checkout";
  }
}

function initMarketplacePage() {
  const user = getUser();
  if (user?.role === "SELLER") {
    // Sellers can browse, but checkout is only available to customers.
    document.getElementById("checkout-button").disabled = true;
    document.getElementById("checkout-button").textContent = "Customer account required";
  }
  document.getElementById("search-button").addEventListener("click", loadProducts);
  document.getElementById("search-input").addEventListener("keydown", event => {
    if (event.key === "Enter") loadProducts();
  });
  document.getElementById("category-filter").addEventListener("change", loadProducts);
  document.getElementById("checkout-button").addEventListener("click", checkout);
  renderCart();
  loadProducts();
}

// CUSTOMER ORDER HISTORY
async function initOrdersPage() {
  if (!requireRole("CUSTOMER")) return;
  const container = document.getElementById("orders-list");
  try {
    const orders = await apiRequest("/api/orders", { auth: true });
    if (!orders.length) {
      container.innerHTML = '<p class="muted">You have no orders yet.</p>';
      return;
    }
    container.innerHTML = orders.map(order => `
      <article class="order-card">
        <div class="order-head">
          <div><strong>Order #${Number(order.orderId)}</strong><div class="order-meta">${escapeHTML(order.createdAt)}</div></div>
          <strong>${money(order.totalAmount)}</strong>
        </div>
        ${(order.items || []).map(item => `
          <div class="order-line">
            <div><strong>${escapeHTML(item.productName)}</strong><div class="order-meta">${escapeHTML(item.storeName)} · Qty ${Number(item.quantity)} · ${money(item.unitPrice)} each</div></div>
            <span class="status ${item.status === "COMPLETED" ? "completed" : ""}">${escapeHTML(item.status)}</span>
          </div>
        `).join("")}
      </article>
    `).join("");
  } catch (error) {
    container.innerHTML = "";
    showMessage(error.message);
  }
}

// SELLER INVENTORY AND INCOMING ORDERS
let sellerProducts = [];

async function loadSellerProducts() {
  const container = document.getElementById("seller-products");
  try {
    sellerProducts = await apiRequest("/api/seller/products", { auth: true });
    if (!sellerProducts.length) {
      container.innerHTML = '<p class="muted">You have no products yet.</p>';
      return;
    }
    container.innerHTML = sellerProducts.map(product => `
      <div class="seller-product">
        <img class="seller-product-image" src="${escapeHTML(resolveImageUrl(product.imageUrl))}" alt="${escapeHTML(product.name)}" onerror="this.onerror=null;this.src='assets/kiko%20the%20carabao.png';">
        <div>
          <h3>${escapeHTML(product.name)}</h3>
          <p>${escapeHTML(categoryLabel(product.category))} · ${money(product.price)} · Stock: ${Number(product.stockQuantity)}</p>
        </div>
        <div class="seller-actions">
          <button type="button" data-edit="${Number(product.id)}">Edit</button>
          <button type="button" class="delete" data-delete="${Number(product.id)}">Delete</button>
        </div>
      </div>
    `).join("");
    container.querySelectorAll("[data-edit]").forEach(button => button.addEventListener("click", () => editProduct(Number(button.dataset.edit))));
    container.querySelectorAll("[data-delete]").forEach(button => button.addEventListener("click", () => deleteProduct(Number(button.dataset.delete))));
  } catch (error) {
    container.innerHTML = "";
    showMessage(error.message);
  }
}

function editProduct(id) {
  const product = sellerProducts.find(item => Number(item.id) === id);
  if (!product) return;
  document.getElementById("product-id").value = product.id;
  document.getElementById("product-name").value = product.name;
  document.getElementById("product-category").value = product.category;
  document.getElementById("product-price").value = product.price;
  document.getElementById("product-stock").value = product.stockQuantity;
  const preview = document.getElementById("image-preview");
  preview.src = resolveImageUrl(product.imageUrl);
  preview.hidden = !product.imageUrl;
  document.getElementById("save-product-button").textContent = "Save changes";
  document.getElementById("cancel-edit-button").hidden = false;
  document.getElementById("product-name").focus();
}

function resetProductForm() {
  document.getElementById("product-form").reset();
  document.getElementById("product-id").value = "";
  const preview = document.getElementById("image-preview");
  preview.removeAttribute("src");
  preview.hidden = true;
  document.getElementById("save-product-button").textContent = "Add product";
  document.getElementById("cancel-edit-button").hidden = true;
}

async function saveProduct(event) {
  event.preventDefault();
  clearMessage();
  const id = document.getElementById("product-id").value;
  const body = {
    name: document.getElementById("product-name").value.trim(),
    category: document.getElementById("product-category").value,
    price: Number(document.getElementById("product-price").value),
    stockQuantity: Number(document.getElementById("product-stock").value)
  };
  if (!body.name || !(body.price > 0) || !(body.stockQuantity >= 0) || !Number.isInteger(body.stockQuantity)) {
    showMessage("Enter a product name, a price greater than 0, and a whole-number stock quantity of 0 or more.");
    return;
  }
  try {
    const file = document.getElementById("product-image").files[0];
    if (file) body.imageUrl = await uploadProductImage(file);
    else if (id) {
      const current = sellerProducts.find(item => Number(item.id) === Number(id));
      if (current?.imageUrl) body.imageUrl = current.imageUrl;
    }
    await apiRequest(id ? `/api/seller/products/${encodeURIComponent(id)}` : "/api/seller/products", {
      method: id ? "PUT" : "POST",
      auth: true,
      body
    });
    resetProductForm();
    showMessage(id ? "Product updated." : "Product added.", "success");
    await loadSellerProducts();
  } catch (error) { showMessage(error.message); }
}

async function deleteProduct(id) {
  if (!window.confirm("Delete this product from your active inventory?")) return;
  clearMessage();
  try {
    await apiRequest(`/api/seller/products/${encodeURIComponent(id)}`, { method: "DELETE", auth: true });
    showMessage("Product deleted.", "success");
    await loadSellerProducts();
  } catch (error) { showMessage(error.message); }
}

async function loadSellerOrders() {
  const container = document.getElementById("seller-orders");
  try {
    const orders = await apiRequest("/api/seller/orders", { auth: true });
    if (!orders.length) {
      container.innerHTML = '<p class="muted">No incoming orders yet.</p>';
      return;
    }
    container.innerHTML = orders.map(order => `
      <article class="order-card">
        <div class="order-head">
          <div><strong>Order #${Number(order.orderId)}</strong><div class="order-meta">${escapeHTML(order.createdAt)}</div></div>
          <span class="status ${order.status === "COMPLETED" ? "completed" : ""}">${escapeHTML(order.status)}</span>
        </div>
        <div class="order-line">
          <div><strong>${escapeHTML(order.productName)}</strong><div class="order-meta">Qty ${Number(order.quantity)} · ${money(order.unitPrice)} each</div></div>
          ${order.status === "PENDING" ? `<button class="btn btn-secondary complete-order" type="button" data-item-id="${Number(order.orderItemId)}">Mark completed</button>` : ""}
        </div>
      </article>
    `).join("");
    container.querySelectorAll(".complete-order").forEach(button => {
      button.addEventListener("click", () => completeSellerOrder(Number(button.dataset.itemId)));
    });
  } catch (error) {
    container.innerHTML = "";
    showMessage(error.message);
  }
}

async function completeSellerOrder(orderItemId) {
  clearMessage();
  try {
    await apiRequest(`/api/seller/orders/${encodeURIComponent(orderItemId)}/complete`, {
      method: "PATCH",
      auth: true
    });
    showMessage("Order item marked as completed.", "success");
    await loadSellerOrders();
  } catch (error) { showMessage(error.message); }
}

async function loadStoreDetails() {
  try {
    const store = await apiRequest("/api/seller/store", { auth: true });
    document.getElementById("store-name").value = store.storeName || "";
    document.getElementById("store-description").value = store.description || "";
    document.getElementById("store-address").value = store.address || "";
    document.getElementById("store-contact-number").value = store.contactNumber || "";
  } catch (error) {
    showMessage(error.message);
  }
}

async function saveStoreDetails(event) {
  event.preventDefault();
  clearMessage();
  const button = document.getElementById("save-store-details-button");
  button.disabled = true;
  button.textContent = "Saving...";
  try {
    await apiRequest("/api/seller/store", {
      method: "PUT",
      auth: true,
      body: {
        storeName: document.getElementById("store-name").value.trim(),
        description: document.getElementById("store-description").value.trim(),
        address: document.getElementById("store-address").value.trim(),
        contactNumber: document.getElementById("store-contact-number").value.trim()
      }
    });
    showMessage("Store details updated.", "success");
  } catch (error) {
    showMessage(error.message);
  } finally {
    button.disabled = false;
    button.textContent = "Save store details";
  }
}

function initSellerPage() {
  if (!requireRole("SELLER")) return;
  document.getElementById("store-details-form").addEventListener("submit", saveStoreDetails);
  document.getElementById("product-form").addEventListener("submit", saveProduct);
  document.getElementById("cancel-edit-button").addEventListener("click", resetProductForm);
  document.getElementById("product-image").addEventListener("change", event => {
    const preview = document.getElementById("image-preview");
    const file = event.target.files[0];
    if (!file) {
      preview.removeAttribute("src");
      preview.hidden = true;
      return;
    }
    preview.src = URL.createObjectURL(file);
    preview.hidden = false;
  });
  loadStoreDetails();
  loadSellerProducts();
  loadSellerOrders();
}

// START PAGE
document.addEventListener("DOMContentLoaded", () => {
  updateNavigation();
  const page = document.body.dataset.page;
  if (page === "login") initLoginPage();
  if (page === "marketplace") initMarketplacePage();
  if (page === "orders") initOrdersPage();
  if (page === "seller") initSellerPage();
});
