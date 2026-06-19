// Redirect to dashboard if already logged in
if (localStorage.getItem('jwt_token')) window.location.href = '/index.html';

function showTab(tab) {
    document.getElementById('login-form').classList.toggle('hidden', tab !== 'login');
    document.getElementById('register-form').classList.toggle('hidden', tab !== 'register');
    document.querySelectorAll('.auth-tab').forEach((el, i) => {
        el.classList.toggle('active', (i === 0 && tab === 'login') || (i === 1 && tab === 'register'));
    });
}

async function handleLogin(e) {
    e.preventDefault();
    const btn = document.getElementById('login-btn');
    const err = document.getElementById('login-error');
    err.classList.remove('visible');
    btn.textContent = 'Signing in…'; btn.disabled = true;

    try {
        const res = await fetch('/api/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                username: document.getElementById('login-username').value,
                password: document.getElementById('login-password').value
            })
        });
        const data = await res.json();
        if (res.ok) {
            localStorage.setItem('jwt_token', data.token);
            localStorage.setItem('username',  data.username);
            localStorage.setItem('role',      data.role);
            window.location.href = '/index.html';
        } else {
            err.textContent = data.message || 'Invalid username or password';
            err.classList.add('visible');
        }
    } catch {
        err.textContent = 'Connection error. Please try again.';
        err.classList.add('visible');
    } finally {
        btn.textContent = 'Sign In →'; btn.disabled = false;
    }
}

async function handleRegister(e) {
    e.preventDefault();
    const btn = document.getElementById('register-btn');
    const err = document.getElementById('register-error');
    err.classList.remove('visible');
    btn.textContent = 'Creating account…'; btn.disabled = true;

    try {
        const res = await fetch('/api/auth/register', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                username: document.getElementById('reg-username').value,
                email:    document.getElementById('reg-email').value,
                password: document.getElementById('reg-password').value
            })
        });
        const data = await res.json();
        if (res.ok) {
            localStorage.setItem('jwt_token', data.token);
            localStorage.setItem('username',  data.username);
            localStorage.setItem('role',      data.role);
            window.location.href = '/index.html';
        } else {
            const msg = data.message || (data.errors ? Object.values(data.errors).join(', ') : 'Registration failed');
            err.textContent = msg;
            err.classList.add('visible');
        }
    } catch {
        err.textContent = 'Connection error. Please try again.';
        err.classList.add('visible');
    } finally {
        btn.textContent = 'Create Account →'; btn.disabled = false;
    }
}
