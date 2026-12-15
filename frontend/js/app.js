const API_BASE_URL = 'http://localhost:8080/api';

let currentQuestions = [];
let currentQuestionIndex = 0;
let score = 0;
let currentTopic = "";
let linkId = null;

// User Management
let currentUser = JSON.parse(localStorage.getItem('user'));
if (!currentUser) {
    currentUser = { username: "Guest" };
}

// Elements
const topicInputContainer = document.getElementById('topic-input-container');
const topicForm = document.getElementById('topic-form');
const topicInput = document.getElementById('topic');
const questionContainer = document.getElementById('question-container');
const resultsContainer = document.getElementById('results-container');
const loadingIndicator = document.getElementById('loading');

const topicDisplay = document.getElementById('topic-display');
const progressDisplay = document.getElementById('progress-display');
const questionText = document.getElementById('question-text');
const optionsGrid = document.getElementById('options-grid');
const feedbackContainer = document.getElementById('feedback-container');
const feedbackText = document.getElementById('feedback-text');
const explanationText = document.getElementById('explanation-text');
const nextBtn = document.getElementById('next-btn');

const scoreDisplay = document.getElementById('score-display');
const restartBtn = document.getElementById('restart-btn');

document.addEventListener('DOMContentLoaded', () => {
    // Check for linkId in URL
    const urlParams = new URLSearchParams(window.location.search);
    linkId = urlParams.get('linkId');

    if (linkId) {
        if(topicInputContainer) topicInputContainer.style.display = 'none';
        topicDisplay.textContent = `Loading specific quiz link...`;
        fetchQuizByLink(linkId);
    } else {
        if(topicForm) {
            topicForm.addEventListener('submit', (e) => {
                e.preventDefault();
                const topic = topicInput.value.trim();
                if (topic) {
                    fetchQuizFromBackend(topic, 10);
                }
            });
        }
    }

    if(nextBtn) nextBtn.addEventListener('click', handleNextQuestion);
    if(restartBtn) restartBtn.addEventListener('click', resetQuiz);
    
    const userDisplay = document.getElementById('currentUserDisplay');
    if(userDisplay) {
        userDisplay.textContent = currentUser.username;
    }
});

async function fetchQuizByLink(id) {
    showLoading();
    try {
        const response = await fetch(`${API_BASE_URL}/quiz/link/${id}`);
        if (!response.ok) throw new Error("Link not found or expired.");
        const data = await response.json();
        
        if (data.results && data.results.length > 0) {
            currentTopic = data.topic_requested;
            showSourceNotice(data);
            initializeQuiz(data.results);
        } else {
            showError("No questions found for this link.");
        }
    } catch (error) {
        showError("Unable to fetch quiz link. It might be invalid.");
    } finally {
        hideLoading();
    }
}

async function fetchQuizFromBackend(topic, amount) {
    showLoading();
    try {
        const response = await fetch(`${API_BASE_URL}/quiz/generate?topic=${encodeURIComponent(topic)}&amount=${amount}`);
        const data = await response.json();

        if (data.results && data.results.length > 0) {
            currentTopic = topic;
            showSourceNotice(data);
            initializeQuiz(data.results);
        } else {
            showError("Could not generate questions for this topic.");
        }
    } catch (error) {
        showError("Failed to connect to the TopicWise Engine. Make sure the backend is running.");
    } finally {
        hideLoading();
    }
}

function showSourceNotice(data) {
    const el = document.getElementById('source-notice');
    if (!el) return;
    if (data.source === 'offline' && data.notice) {
        el.textContent = 'Offline question bank: ' + data.notice;
        el.style.display = 'block';
    } else {
        el.style.display = 'none';
    }
}

function initializeQuiz(questions) {
    currentQuestions = questions;
    currentQuestionIndex = 0;
    score = 0;
    
    if(topicInputContainer) topicInputContainer.style.display = 'none';
    resultsContainer.style.display = 'none';
    questionContainer.style.display = 'block';
    
    topicDisplay.textContent = `Topic: ${currentTopic}`;
    displayQuestion();
}

function displayQuestion() {
    const q = currentQuestions[currentQuestionIndex];
    progressDisplay.textContent = `Question ${currentQuestionIndex + 1} of ${currentQuestions.length}`;
    
    // Decode HTML entities
    const txt = document.createElement("textarea");
    txt.innerHTML = q.question;
    questionText.textContent = txt.value;
    
    optionsGrid.innerHTML = '';
    feedbackContainer.style.display = 'none';
    nextBtn.style.display = 'none';
    
    let options = [...q.incorrect_answers];
    const correctIndex = Math.floor(Math.random() * (options.length + 1));
    options.splice(correctIndex, 0, q.correct_answer);
    
    options.forEach(opt => {
        txt.innerHTML = opt;
        const decodedOpt = txt.value;
        const btn = document.createElement('button');
        btn.className = 'answer-btn';
        btn.textContent = decodedOpt;
        btn.onclick = () => selectAnswer(btn, decodedOpt, q.correct_answer, q.explanation);
        optionsGrid.appendChild(btn);
    });
}

function selectAnswer(selectedBtn, selectedText, correctText, explanation) {
    const buttons = optionsGrid.querySelectorAll('.answer-btn');
    buttons.forEach(btn => btn.disabled = true);
    
    const isCorrect = (selectedText === correctText);
    
    if (isCorrect) {
        selectedBtn.classList.add('correct');
        score++;
        feedbackText.textContent = "Correct!";
        feedbackText.style.color = "#10b981";
    } else {
        selectedBtn.classList.add('wrong');
        feedbackText.textContent = `Incorrect. The correct answer was: ${correctText}`;
        feedbackText.style.color = "#ef4444";
        
        buttons.forEach(btn => {
            if (btn.textContent === correctText) {
                btn.classList.add('correct');
            }
        });
    }
    
    explanationText.textContent = explanation || "";
    feedbackContainer.style.display = 'block';
    nextBtn.style.display = 'block';
}

function handleNextQuestion() {
    currentQuestionIndex++;
    if (currentQuestionIndex < currentQuestions.length) {
        displayQuestion();
    } else {
        showResults();
    }
}

async function showResults() {
    questionContainer.style.display = 'none';
    resultsContainer.style.display = 'block';
    scoreDisplay.textContent = `You scored ${score} out of ${currentQuestions.length}!`;
    
    // Submit score to leaderboard
    if (currentUser.username !== 'Guest') {
        try {
            await fetch(`${API_BASE_URL}/admin/score`, {
                method: 'POST',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify({
                    username: currentUser.username,
                    topic: currentTopic,
                    score: score,
                    total: currentQuestions.length,
                    linkId: linkId || 'direct'
                })
            });
        } catch(e) {
            console.error("Failed to submit score", e);
        }
    }
}

function resetQuiz() {
    if (linkId) {
        window.location.href = `quiz.html?linkId=${linkId}`;
    } else {
        resultsContainer.style.display = 'none';
        if(topicInputContainer) topicInputContainer.style.display = 'block';
        topicInput.value = '';
        topicDisplay.textContent = 'Enter a Topic';
    }
}

function showLoading() { if(loadingIndicator) loadingIndicator.style.display = 'block'; }
function hideLoading() { if(loadingIndicator) loadingIndicator.style.display = 'none'; }
function showError(msg) { alert(msg); }
