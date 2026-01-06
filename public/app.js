let currentUser = null;
let cartSelections = {};

async function api(endpoint, method = 'GET', body = null) {
  const opts = { method, headers: { 'Content-Type': 'application/json' } };
  if (body) opts.body = JSON.stringify(body);
  const res = await fetch(endpoint, opts);
  if (!res.ok) throw new Error(await res.text());
  return res.json();
}

async function checkSession() {
  try {
    currentUser = await api('/api/session');
  } catch (e) {
    currentUser = null;
  }
  updateAuthBar();
}

function updateAuthBar() {
  const bar = document.getElementById('auth-bar');
  if (!bar) return;
  if (currentUser) {
    let html = '<div style="display: flex; justify-content: space-between; align-items: center;">';
    html += '<span>' + currentUser.username + (currentUser.isAdmin ? ' (Admin)' : '') + '</span>';
    html += '<div>';
    html += '<button onclick="showOrders()" style="margin-right: 10px;">My Orders</button>';
    if (currentUser && currentUser.isAdmin) {
      html += '<button class="admin-btn" onclick="showAdminOrders()">Admin Panel</button>';
    }
    html += '<button onclick="logout()">Logout</button>';
    html += '</div></div>';
    bar.innerHTML = html;
    const sec = document.getElementById('checkout-section');
    if (sec) sec.style.display = 'block';
  } else {
    let html = '<div class="auth-form">';
    html += '<input type="text" id="username" placeholder="Username">';
    html += '<input type="password" id="password" placeholder="Password">';
    html += '<button onclick="login()">Login</button>';
    html += '<button onclick="register()">Register</button>';
    html += '</div>';
    bar.innerHTML = html;
    const sec = document.getElementById('checkout-section');
    if (sec) sec.style.display = 'none';
  }
}

async function login() {
  const username = document.getElementById('username')?.value;
  const password = document.getElementById('password')?.value;
  if (!username || !password) return alert('Enter username and password');
  try {
    await api('/api/login', 'POST', { username, password });
    await checkSession();
    await loadCart();
    await loadProducts();
  } catch (e) {
    alert('Login failed: ' + e.message);
  }
}

async function register() {
  const username = document.getElementById('username')?.value;
  const password = document.getElementById('password')?.value;
  if (!username || !password) return alert('Enter username and password');
  try {
    await api('/api/register', 'POST', { username, password });
    await checkSession();
    await loadCart();
    await loadProducts();
  } catch (e) {
    alert('Register failed: ' + e.message);
  }
}

async function logout() {
  try {
    await api('/api/logout', 'POST');
  } catch (e) {
    console.warn('Logout error:', e);
  }
  currentUser = null;
  cartSelections = {};
  const items = document.getElementById('cart-items');
  if (items) items.innerHTML = '<p style="color: #999;">Cart is empty</p>';
  const total = document.getElementById('cart-total');
  if (total) total.textContent = 'Total: $0.00';
  const selected = document.getElementById('selected-total');
  if (selected) selected.textContent = 'Selected Total: $0.00';
  await checkSession();
}

async function loadProducts() {
  try {
    const products = await api('/api/products');
    const grid = document.getElementById('products');
    if (!grid) return;
    let html = '';
    for (const p of products) {
      html += '<div class="product">';
      html += '<h3>' + p.name + '</h3>';
      html += '<p style="color: #666; font-size: 12px; margin: 5px 0;">' + (p.description || '') + '</p>';
      html += '<div class="price">$' + p.price.toFixed(2) + '</div>';
      html += '<div class="stock">Stock: ' + p.stock + '</div>';
      html += '<input type="number" id="qty-' + p.id + '" min="1" max="' + p.stock + '" value="1">';
      html += '<button onclick="addToCart(\'' + p.id + '\', ' + p.stock + ')">Add to Cart</button>';
      html += '</div>';
    }
    grid.innerHTML = html;
  } catch (e) {
    console.error('Failed loading products:', e);
  }
}

async function addToCart(productId, maxStock) {
  if (!currentUser) return alert('Please login first');
  const qtyInput = document.getElementById('qty-' + productId);
  const qty = qtyInput ? parseInt(qtyInput.value) || 1 : 1;
  if (qty > maxStock) return alert('Not enough stock');
  try {
    await api('/api/cart/add', 'POST', { productId, qty });
    await loadCart();
  } catch (e) {
    alert('Error: ' + e.message);
  }
}

async function loadCart() {
  try {
    const cart = await api('/api/cart');
    const itemsDiv = document.getElementById('cart-items');
    if (!itemsDiv) return;
    if (!cart || cart.length === 0) {
      itemsDiv.innerHTML = '<p style="color: #999;">Cart is empty</p>';
      const total = document.getElementById('cart-total');
      if (total) total.textContent = 'Total: $0.00';
      const selected = document.getElementById('selected-total');
      if (selected) selected.textContent = 'Selected Total: $0.00';
      return;
    }
    let html = '';
    for (const item of cart) {
      const isSelected = !!cartSelections[item.productId];
      const bgColor = isSelected ? '#e8f5e9' : 'white';
      const borderColor = isSelected ? '#4caf50' : '#ddd';
      html += '<div class="cart-item" style="background: ' + bgColor + '; padding: 12px; margin: 8px 0; border-radius: 5px; border: 2px solid ' + borderColor + '; display: flex; justify-content: space-between; align-items: center;">';
      html += '<div style="display: flex; align-items: center; gap: 10px;">';
      html += '<input type="checkbox" ' + (isSelected ? 'checked' : '') + ' onchange="toggleItemSelection(\'' + item.productId + '\')" style="width: 18px; height: 18px; cursor: pointer;">';
      html += '<div>';
      html += '<strong>' + item.name + '</strong><br>';
      html += '<span style="color: #666; font-size: 12px;">$' + item.price.toFixed(2) + ' x ' + item.qty + ' = $' + (item.price * item.qty).toFixed(2) + '</span>';
      html += '</div></div>';
      html += '<button class="delete" onclick="removeFromCart(\'' + item.productId + '\')">Remove</button>';
      html += '</div>';
    }
    itemsDiv.setAttribute('data-cart', JSON.stringify(cart));
    itemsDiv.innerHTML = html;
    html = '<div style="display: flex; gap: 8px; margin: 10px 0; padding: 10px 0; border-top: 1px solid #ddd; border-bottom: 1px solid #ddd;">';
    html += '<button onclick="selectAllItems()" style="flex: 1; background: #4caf50; color: white; border: none; padding: 8px; border-radius: 4px; cursor: pointer;">Select All</button>';
    html += '<button onclick="deselectAllItems()" style="flex: 1; background: #f44336; color: white; border: none; padding: 8px; border-radius: 4px; cursor: pointer;">Deselect All</button>';
    html += '</div>';
    itemsDiv.innerHTML += html;
    const total = cart.reduce((s, i) => s + i.price * i.qty, 0);
    const totalEl = document.getElementById('cart-total');
    if (totalEl) totalEl.textContent = 'Total: $' + total.toFixed(2);
    updateCartTotal();
  } catch (e) {
    console.error('Cart error:', e);
  }
}

async function removeFromCart(productId) {
  try {
    await api('/api/cart/remove', 'POST', { productId });
  } catch (e) {
    console.warn('removeFromCart error:', e);
  }
  delete cartSelections[productId];
  await loadCart();
}

function toggleItemSelection(productId) {
  cartSelections[productId] = !cartSelections[productId];
  updateCartTotal();
}

function selectAllItems() {
  const cartData = document.getElementById('cart-items')?.getAttribute('data-cart');
  if (!cartData) return;
  const items = JSON.parse(cartData);
  items.forEach(item => cartSelections[item.productId] = true);
  loadCart();
}

function deselectAllItems() {
  cartSelections = {};
  loadCart();
}

function updateCartTotal() {
  const itemsDiv = document.getElementById('cart-items');
  const cartData = itemsDiv ? itemsDiv.getAttribute('data-cart') : null;
  if (!cartData) return;
  const cart = JSON.parse(cartData);
  const total = cart.reduce((s, i) => s + i.price * i.qty, 0);
  const selectedItems = cart.filter(i => cartSelections[i.productId]);
  const selectedTotal = selectedItems.reduce((s, i) => s + i.price * i.qty, 0);
  const totalEl = document.getElementById('cart-total');
  if (totalEl) totalEl.textContent = 'Total: $' + total.toFixed(2);
  const selectedEl = document.getElementById('selected-total');
  if (selectedEl) selectedEl.textContent = 'Selected Total: $' + selectedTotal.toFixed(2);
  const checkoutBtn = document.getElementById('checkout-button');
  if (checkoutBtn) checkoutBtn.style.display = selectedItems.length > 0 ? 'block' : 'none';
}

async function checkout() {
  try {
    const cartDiv = document.getElementById('cart-items');
    const cartData = cartDiv ? cartDiv.getAttribute('data-cart') : null;
    const cart = cartData ? JSON.parse(cartData) : [];
    const selectedItems = cart.filter(item => cartSelections[item.productId]);
    if (selectedItems.length === 0) return alert('Please select at least one item to checkout');
    const name = document.getElementById('name')?.value;
    const email = document.getElementById('email')?.value;
    const address = document.getElementById('address')?.value;
    if (!name || !email || !address) return alert('Fill all fields');
    const result = await api('/api/checkout', 'POST', {
      name,
      email,
      address,
      selectedProductIds: selectedItems.map(i => i.productId)
    });
    const msg = document.getElementById('checkout-msg');
    if (msg) {
      msg.className = 'message success';
      msg.innerHTML = 'Order placed! ID: ' + result.order.id + '<br>Total: $' + result.order.total.toFixed(2);
    }
    document.getElementById('name').value = '';
    document.getElementById('email').value = '';
    document.getElementById('address').value = '';
    cartSelections = {};
    await loadCart();
    await loadProducts();
    setTimeout(() => { if (msg) msg.innerHTML = ''; }, 3000);
  } catch (e) {
    const msg = document.getElementById('checkout-msg');
    if (msg) {
      msg.className = 'message error';
      msg.innerHTML = ' ' + e.message;
    }
  }
}

function closeOrdersModal() {
  const modal = document.getElementById('orders-modal');
  if (modal) modal.style.display = 'none';
}

async function showOrders() {
  try {
    const orders = await api('/api/orders');
    if (!orders || orders.length === 0) return alert('No orders yet');
    const modal = document.getElementById('orders-modal');
    const modalTitle = document.getElementById('modal-title');
    const content = document.getElementById('orders-content');
    if (!modal || !content) return alert('Modal not found');
    modalTitle.textContent = 'Your Orders';
    let html = '';
    for (const order of orders) {
      html += '<div style="border: 1px solid #ddd; padding: 15px; margin-bottom: 15px; border-radius: 5px; background: #f9f9f9;">';
      html += '<h3 style="margin: 0 0 10px 0; color: #2c3e50;">Order ID: ' + order.id + '</h3>';
      html += '<p><strong>Status:</strong> ' + (order.status || 'Pending') + '</p>';
      html += '<p><strong>Total:</strong> $' + (order.total || 0).toFixed(2) + '</p>';
      html += '<p><strong>Date:</strong> ' + (order.createdAt ? new Date(order.createdAt).toLocaleDateString() : 'N/A') + '</p>';
      if (order.items && order.items.length > 0) {
        html += '<p><strong>Items:</strong></p>';
        html += '<ul style="margin: 0; padding-left: 20px;">';
        for (const item of order.items) {
          html += '<li>' + item.name + ' x' + item.qty + ' = $' + (item.price * item.qty).toFixed(2) + '</li>';
        }
        html += '</ul>';
      }
      html += '</div>';
    }
    content.innerHTML = html;
    modal.style.display = 'block';
  } catch (e) {
    alert('Error: ' + e.message);
  }
}

async function showAdminOrders() {
  try {
    const orders = await api('/api/admin/orders');
    if (!orders || orders.length === 0) return alert('No orders');
    const modal = document.getElementById('orders-modal');
    const modalTitle = document.getElementById('modal-title');
    const content = document.getElementById('orders-content');
    if (!modal || !content) return alert('Modal not found');
    modalTitle.textContent = 'All Orders (Admin)';
    let html = '';
    for (const order of orders) {
      html += '<div style="border: 1px solid #ddd; padding: 15px; margin-bottom: 15px; border-radius: 5px; background: #f9f9f9;">';
      html += '<h3 style="margin: 0 0 10px 0; color: #2c3e50;">Order ID: ' + order.id + '</h3>';
      html += '<p><strong>Customer:</strong> ' + (order.customerName || 'Unknown') + ' (' + (order.customerEmail || 'N/A') + ')</p>';
      html += '<p><strong>Status:</strong> ' + (order.status || 'Pending') + '</p>';
      html += '<p><strong>Total:</strong> $' + (order.total || 0).toFixed(2) + '</p>';
      html += '<p><strong>Date:</strong> ' + (order.createdAt ? new Date(order.createdAt).toLocaleDateString() : 'N/A') + '</p>';
      if (order.items && order.items.length > 0) {
        html += '<p><strong>Items:</strong></p>';
        html += '<ul style="margin: 0; padding-left: 20px;">';
        for (const item of order.items) {
          html += '<li>' + item.name + ' x' + item.qty + ' = $' + (item.price * item.qty).toFixed(2) + '</li>';
        }
        html += '</ul>';
      }
      html += '</div>';
    }
    content.innerHTML = html;
    modal.style.display = 'block';
  } catch (e) {
    alert('Error: ' + e.message);
  }
}

checkSession();
loadProducts();
loadCart();





