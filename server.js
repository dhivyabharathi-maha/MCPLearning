const express = require('express');
const session = require('express-session');
const bodyParser = require('body-parser');
const fs = require('fs');
const path = require('path');
const { v4: uuidv4 } = require('uuid');

const app = express();
const PORT = process.env.PORT || 3000;

app.use(bodyParser.json());
app.use(session({
  secret: 'ecom-secret-key-2024',
  resave: false,
  saveUninitialized: true
}));
app.use(express.static(path.join(__dirname, 'public')));

const dataDir = path.join(__dirname, 'data');
if (!fs.existsSync(dataDir)) fs.mkdirSync(dataDir);

const usersFile = path.join(dataDir, 'users.json');
const productsFile = path.join(dataDir, 'products.json');
const ordersFile = path.join(dataDir, 'orders.json');

function readJSON(file, fallback = []) {
  try {
    return fs.existsSync(file) ? JSON.parse(fs.readFileSync(file, 'utf8')) : fallback;
  } catch {
    return fallback;
  }
}

function writeJSON(file, data) {
  fs.writeFileSync(file, JSON.stringify(data, null, 2));
}

if (!fs.existsSync(usersFile)) {
  writeJSON(usersFile, [
    { id: uuidv4(), username: 'admin', password: 'admin', isAdmin: true, orders: [], cart: [] }
  ]);
}
if (!fs.existsSync(productsFile)) {
  writeJSON(productsFile, [
    { id: 'p1', name: 'Laptop', price: 999.99, stock: 5, description: 'High-performance laptop' },
    { id: 'p2', name: 'Mouse', price: 29.99, stock: 50, description: 'Wireless mouse' },
    { id: 'p3', name: 'Keyboard', price: 79.99, stock: 20, description: 'Mechanical keyboard' },
    { id: 'p4', name: 'Monitor', price: 299.99, stock: 10, description: '27" 4K monitor' }
  ]);
}
if (!fs.existsSync(ordersFile)) {
  writeJSON(ordersFile, []);
}

function getCart(req) {
  if (!req.session.cart) req.session.cart = [];
  return req.session.cart;
}

app.post('/api/register', (req, res) => {
  const { username, password } = req.body;
  if (!username || !password) return res.status(400).json({ error: 'Username and password required' });
  const users = readJSON(usersFile);
  if (users.find(u => u.username === username)) return res.status(400).json({ error: 'Username taken' });
  const user = { id: uuidv4(), username, password, isAdmin: false, orders: [], cart: [] };
  users.push(user);
  writeJSON(usersFile, users);
  req.session.user = { id: user.id, username, isAdmin: false };
  req.session.cart = [];
  res.json({ success: true });
});

app.post('/api/login', (req, res) => {
  const { username, password } = req.body;
  const users = readJSON(usersFile);
  const user = users.find(u => u.username === username && u.password === password);
  if (!user) return res.status(401).json({ error: 'Invalid credentials' });
  req.session.user = { id: user.id, username, isAdmin: user.isAdmin };
  req.session.cart = user.cart || [];
  res.json({ success: true });
});

app.post('/api/logout', (req, res) => {
  if (req.session.user) {
    const users = readJSON(usersFile);
    const user = users.find(u => u.id === req.session.user.id);
    if (user) {
      user.cart = req.session.cart || [];
      writeJSON(usersFile, users);
    }
  }
  req.session.user = null;
    req.session.cart = [];
  res.json({ success: true });
});

app.get('/api/session', (req, res) => {
  res.json(req.session.user || null);
});

app.get('/api/products', (req, res) => {
  const products = readJSON(productsFile);
  const availableProducts = products.filter(p => p.stock > 0);
  res.json(availableProducts);
});

app.get('/api/cart', (req, res) => res.json(getCart(req)));

app.post('/api/cart/add', (req, res) => {
  const { productId, qty } = req.body;
  const products = readJSON(productsFile);
  const product = products.find(p => p.id === productId);
  if (!product) return res.status(400).json({ error: 'Product not found' });
  if (qty > product.stock) return res.status(400).json({ error: 'Not enough stock' });
  
  const cart = getCart(req);
  const item = cart.find(i => i.productId === productId);
  if (item) item.qty += qty;
  else cart.push({ productId, name: product.name, price: product.price, qty });
  
  res.json(cart);
});

app.post('/api/cart/remove', (req, res) => {
  const { productId } = req.body;
  req.session.cart = getCart(req).filter(i => i.productId !== productId);
  res.json(req.session.cart);
});

app.post('/api/cart/clear', (req, res) => {
  req.session.cart = [];
  res.json({ success: true });
});

app.post('/api/checkout', (req, res) => {
  if (!req.session.user) return res.status(401).json({ error: 'Login required' });
  
  const cart = getCart(req);
  if (cart.length === 0) return res.status(400).json({ error: 'Cart is empty' });
  
  const { name, email, address, selectedProductIds } = req.body;
  
  // Filter cart to only selected items
  const itemsToCheckout = selectedProductIds && selectedProductIds.length > 0 
    ? cart.filter(i => selectedProductIds.includes(i.productId))
    : cart;
  
  if (itemsToCheckout.length === 0) {
    return res.status(400).json({ error: 'No items selected for checkout' });
  }
  const products = readJSON(productsFile);
  
  for (const item of itemsToCheckout) {
    const product = products.find(p => p.id === item.productId);
    if (!product || item.qty > product.stock) {
      return res.status(400).json({ error: `Insufficient stock for ${item.name}` });
    }
  }
  
  for (const item of itemsToCheckout) {
    const product = products.find(p => p.id === item.productId);
    product.stock -= item.qty;
  }
  writeJSON(productsFile, products);
  
  const order = {
    id: uuidv4(),
    userId: req.session.user.id,
    username: req.session.user.username,
    items: itemsToCheckout,
    total: itemsToCheckout.reduce((s, i) => s + i.price * i.qty, 0),
    customer: { name, email, address },
    createdAt: new Date().toISOString(),
    status: 'confirmed'
  };
  
  const orders = readJSON(ordersFile);
  orders.push(order);
  writeJSON(ordersFile, orders);
  
  const users = readJSON(usersFile);
  const user = users.find(u => u.id === req.session.user.id);
  if (user) {
    user.orders = user.orders || [];
    user.orders.push(order.id);
    user.cart = cart.filter(i => !selectedProductIds.includes(i.productId));
    writeJSON(usersFile, users);
  }
  
  req.session.cart = cart.filter(i => !selectedProductIds.includes(i.productId));
  res.json({ success: true, order });
});

app.get('/api/orders', (req, res) => {
  if (!req.session.user) return res.status(401).json({ error: 'Login required' });
  const orders = readJSON(ordersFile);
  const userOrders = orders.filter(o => o.userId === req.session.user.id);
  res.json(userOrders);
});

app.get('/api/admin/orders', (req, res) => {
  if (!req.session.user || !req.session.user.isAdmin) {
    return res.status(401).json({ error: 'Admin access required' });
  }
  res.json(readJSON(ordersFile));
});

app.get('/api/admin/products', (req, res) => {
  if (!req.session.user || !req.session.user.isAdmin) {
    return res.status(401).json({ error: 'Admin access required' });
  }
  const products = readJSON(productsFile);
  res.json(products);
});

app.post('/api/admin/products', (req, res) => {
  if (!req.session.user || !req.session.user.isAdmin) {
    return res.status(401).json({ error: 'Admin access required' });
  }
  const { name, price, stock, description } = req.body;
  if (!name || !price || stock === undefined) {
    return res.status(400).json({ error: 'Name, price, and stock required' });
  }
  const products = readJSON(productsFile);
  const product = {
    id: uuidv4(),
    name,
    price: parseFloat(price),
    stock: parseInt(stock),
    description: description || ''
  };
  products.push(product);
  writeJSON(productsFile, products);
  res.json(product);
});

app.put('/api/admin/products/:id', (req, res) => {
  if (!req.session.user || !req.session.user.isAdmin) {
    return res.status(401).json({ error: 'Admin access required' });
  }
  const { name, price, stock, description } = req.body;
  const products = readJSON(productsFile);
  const product = products.find(p => p.id === req.params.id);
  if (!product) return res.status(404).json({ error: 'Product not found' });
  
  if (name !== undefined) product.name = name;
  if (price !== undefined) product.price = parseFloat(price);
  if (stock !== undefined) product.stock = parseInt(stock);
  if (description !== undefined) product.description = description;
  
  writeJSON(productsFile, products);
  res.json(product);
});

app.delete('/api/admin/products/:id', (req, res) => {
  if (!req.session.user || !req.session.user.isAdmin) {
    return res.status(401).json({ error: 'Admin access required' });
  }
  const products = readJSON(productsFile);
  const filtered = products.filter(p => p.id !== req.params.id);
  if (filtered.length === products.length) {
    return res.status(404).json({ error: 'Product not found' });
  }
  writeJSON(productsFile, filtered);
  res.json({ success: true });
});

app.listen(PORT, () => {
  console.log(` E-commerce server running on http://localhost:${PORT}`);
});








