const API_BASE_URL = 'http://localhost:8080/api';
let currentUser = JSON.parse(localStorage.getItem('user'));

function initAdmin() {
    if (!currentUser || currentUser.role !== 'ADMIN') {
        window.location.href = 'login.html';
        return;
    }
    document.getElementById('welcomeAdmin').textContent = `Welcome, ${currentUser.username}`;
    fetchLeaderboard();
    fetchLinks();
}

function logout() {
    localStorage.removeItem('user');
    window.location.href = 'index.html';
}

document.getElementById('generateLinkForm')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const topic = document.getElementById('topicInput').value;
    
    try {
        const response = await fetch(`${API_BASE_URL}/admin/link/generate?topic=${encodeURIComponent(topic)}&adminUsername=${currentUser.username}`, {
            method: 'POST'
        });
        const linkData = await response.json();
        
        const generatedUrl = new URL(`quiz.html?linkId=${linkData.id}`, window.location.href).href;
        // Resolved relative to the current page, so it works wherever the frontend is served from.
        
        const container = document.getElementById('generatedLinkContainer');
        const urlEl = document.getElementById('generatedUrl');
        
        urlEl.textContent = generatedUrl;
        urlEl.href = `quiz.html?linkId=${linkData.id}`;
        container.style.display = 'block';
        
        fetchLinks(); // Refresh table
    } catch (error) {
        alert("Error generating link.");
    }
});

async function fetchLeaderboard() {
    try {
        const response = await fetch(`${API_BASE_URL}/admin/leaderboard`);
        const data = await response.json();
        
        const tbody = document.querySelector('#leaderboardTable tbody');
        tbody.innerHTML = '';
        
        data.forEach((score, index) => {
            const tr = document.createElement('tr');
            const date = new Date(score.timestamp).toLocaleDateString();
            tr.innerHTML = `
                <td>#${index + 1}</td>
                <td>${score.username}</td>
                <td><span class="category-badge">${score.topic}</span></td>
                <td style="font-weight: 600; color: #10b981;">${score.score}/${score.total}</td>
                <td>${date}</td>
            `;
            tbody.appendChild(tr);
        });
    } catch (e) {
        console.error(e);
    }
}

async function fetchLinks() {
    try {
        const response = await fetch(`${API_BASE_URL}/admin/links`);
        const data = await response.json();
        
        const tbody = document.querySelector('#linksTable tbody');
        tbody.innerHTML = '';
        
        data.forEach((link) => {
            const tr = document.createElement('tr');
            tr.innerHTML = `
                <td style="font-family: monospace;">${link.id}</td>
                <td>${link.topic}</td>
                <td><a href="quiz.html?linkId=${link.id}" target="_blank" style="color: var(--primary);">Open Quiz Link</a></td>
            `;
            tbody.appendChild(tr);
        });
    } catch (e) {
        console.error(e);
    }
}

// Initialize purely distinct flawlessly actively securely
initAdmin();
