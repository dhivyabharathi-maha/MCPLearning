let currentUser = null;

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
    updateAuthBar();
  } catch (e) {
    console.error('Session check failed:', e);
  }
}

function updateAuthBar() {
  const bar = document.getElementById('auth-bar');
  if (currentUser) {
    bar.innerHTML = `<div style="display: flex; justify-content: space-between; align-items: center;">
      <span> ${currentUser.username} ${currentUser.isAdmin ? '(Admin)' : ''}</span>
      <div>
        <button onclick="showOrders()" style="margin-right: 10px;">My Orders</button>
        ${currentUser.isAdmin ? '<button class="admin-btn" onclick="showAdminOrders()">Admin Panel</button>' : ''}
        <button onclick="logout()">Logout</button>
      </div>
    </div>`;
    document.getElementById('checkout-section').style.display = 'block';
  } else {
    bar.innerHTML = `<div class="auth-form">
      <input type="text" id="username" placeholder="Username">
      <input type="password" id="password" placeholder="Password">
      <button onclick="login()">Login</button>
      <button onclick="register()">Register</button>
    </div>`;
    document.getElementById('checkout-section').style.display = 'none';
  }
}

async function login() {
  const username = document.getElementById('username').value;
  const password = document.getElementById('password').value;
  try {
    await api('/api/login', 'POST', { username, password });
    await checkSession();
    await loadCart();
    loadProducts();
  } catch (e) {
    alert('Login failed: ' + e.message);
  }
}

async function register() {
  const username = document.getElementById('username').value;
  const password = document.getElementById('password').value;
  if (!username || !password) return alert('Enter username and password');
  try {
    await api('/api/register', 'POST', { username, password });
    await checkSession();
    await loadCart();
    loadProducts();
  } catch (e) {
    alert('Register failed: ' + e.message);
  }
}

async function logout() {
  try {
    await api('/api/logout', 'POST');
    // Save cart on logout (removed auto-clear); 'POST');
    currentUser = null;
    document.getElementById('cart-items').innerHTML = '<p style="color: #999;">Cart is empty</p>';
    document.getElementById('cart-total').textContent = 'Total: $0.00';
    await checkSession();
    alert('Logged out successfully');
  } catch (e) {
    alert('Logout error: ' + e.message);
  }
}

async function loadProducts() {
  try {
    const products = await api('/api/products');
    const html = products.map(p => `<div class="product">
      <h3>${p.name}</h3>
      <p style="color: #666; font-size: 12px; margin: 5px 0;">${p.description}</p>
      <div class="price">$${p.price.toFixed(2)}</div>
      <div class="stock">Stock: ${p.stock}</div>
      <input type="number" id="qty-${p.id}" min="1" max="${p.stock}" value="1">
      <button onclick="addToCart('${p.id}', ${p.stock})">Add to Cart</button>
    </div>`).join('');
    document.getElementById('products').innerHTML = html;
  } catch (e) {
    console.error('Error loading products:', e);
    document.getElementById('products').innerHTML = '<p>Error loading products</p>';
  }
}

async function addToCart(productId, maxStock) {
  if (!currentUser) return alert('Please login first');
  const qty = parseInt(document.getElementById('qty-' + productId).value) || 1;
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
    if (cart.length === 0) {
      itemsDiv.innerHTML = '<p style="color: #999;">Cart is empty</p>';
      document.getElementById('cart-total').textContent = 'Total: $0.00';
      return;
    }
    const html = cart.map(item => `<div class="cart-item">
      <div>
        <strong>${item.name}</strong><br>
        $${item.price.toFixed(2)}  ${item.qty}
      </div>
      <button class="delete" onclick="removeFromCart('${item.productId}')">Remove</button>
    </div>`).join('');
    itemsDiv.innerHTML = html;
    const total = cart.reduce((s, i) => s + i.price * i.qty, 0);
    document.getElementById('cart-total').textContent = `Total: $${total.toFixed(2)}`;
  } catch (e) {
    console.error('Cart error:', e);
  }
}

async function removeFromCart(productId) {
  await api('/api/cart/remove', 'POST', { productId });
  await loadCart();
}

async function checkout() {
  const name = document.getElementById('name').value;
  const email = document.getElementById('email').value;
  const address = document.getElementById('address').value;
  if (!name || !email || !address) return alert('Fill all fields');
  try {
    const result = await api('/api/checkout', 'POST', { name, email, address });
    const msg = document.getElementById('checkout-msg');
    msg.className = 'message success';
    msg.innerHTML = ` Order placed! ID: ${result.order.id}<br>Total: $${result.order.total.toFixed(2)}`;
    document.getElementById('name').value = '';
    document.getElementById('email').value = '';
    document.getElementById('address').value = '';
    await loadCart();
    loadProducts();
    setTimeout(() => { msg.innerHTML = ''; }, 3000);
  } catch (e) {
    const msg = document.getElementById('checkout-msg');
    msg.className = 'message error';
    msg.innerHTML = ' ' + e.message;
  }
}

async function showOrders() {
  try {
    const orders = await api('/api/orders');
    if (orders.length === 0) return alert('No orders yet');
    alert('Your Orders:\n\n' + JSON.stringify(orders, null, 2));
  } catch (e) {
    alert('Error: ' + e.message);
  }
}

async function showAdminOrders() {
  try {
    const orders = await api('/api/admin/orders');
    if (orders.length === 0) return alert('No orders');
    alert('All Orders:\n\n' + JSON.stringify(orders, null, 2));
  } catch (e) {
    alert('Error: ' + e.message);
  }
}

checkSession();
loadProducts();
loadCart();

