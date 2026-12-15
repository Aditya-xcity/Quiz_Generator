const API_BASE_URL = 'http://localhost:8080/api';

document.getElementById('loginForm')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const username = document.getElementById('username').value;
    const password = document.getElementById('password').value;
    const alertBox = document.getElementById('authAlert');

    try {
        const response = await fetch(`${API_BASE_URL}/auth/login`, {
            method: 'POST',
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify({username, password})
        });
        
        const data = await response.json();
        
        if (data.success) {
            localStorage.setItem('user', JSON.stringify(data.user));
            if (data.user.role === 'ADMIN') {
                window.location.href = 'admin.html';
            } else {
                window.location.href = 'dashboard.html';
            }
        } else {
            alertBox.style.display = 'block';
            alertBox.className = 'alert';
            alertBox.textContent = data.message;
        }
    } catch (error) {
        alertBox.style.display = 'block';
        alertBox.textContent = 'Server connection failed.';
    }
});

document.getElementById('toggleRegister')?.addEventListener('click', (e) => {
    e.preventDefault();
    const regForm = document.getElementById('registerForm');
    regForm.style.display = regForm.style.display === 'none' ? 'block' : 'none';
});

document.getElementById('registerForm')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const username = document.getElementById('regUsername').value;
    const password = document.getElementById('regPassword').value;
    const role = document.getElementById('regRole').value;
    const alertBox = document.getElementById('authAlert');

    try {
        const response = await fetch(`${API_BASE_URL}/auth/register`, {
            method: 'POST',
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify({username, password, role})
        });
        
        const data = await response.json();
        
        if (data.success) {
            localStorage.setItem('user', JSON.stringify(data.user));
            alertBox.style.display = 'block';
            alertBox.className = 'alert alert-success';
            alertBox.textContent = 'Registration successful! Redirecting...';
            setTimeout(() => {
                window.location.href = data.user.role === 'ADMIN' ? 'admin.html' : 'dashboard.html';
            }, 1000);
        } else {
            alertBox.style.display = 'block';
            alertBox.className = 'alert';
            alertBox.textContent = data.message;
        }
    } catch (error) {
        alertBox.style.display = 'block';
        alertBox.textContent = 'Server connection failed.';
    }
});
