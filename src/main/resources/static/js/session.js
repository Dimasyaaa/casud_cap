/**
 * Скрипт для редиректа при бездействии
 * Если пользователь не взаимодействует с системой 60 секунд - редирект на /login/pass
 */

// Таймаут сессии в секунда
var SESSION_TIMEOUT = 300;
var remainingTime = SESSION_TIMEOUT;
var displayTimer;

// Создаём элемент для отображения таймера в навигации
function createTimerDisplay() {
    var navRight = document.querySelector('.nav-right');
    if (!navRight) return;

    var timerSpan = document.createElement('span');
    timerSpan.id = 'sessionTimer';
    timerSpan.className = 'session-timer';

    // Вставляем перед user-info
    var userInfo = navRight.querySelector('.user-info');
    if (userInfo) {
        navRight.insertBefore(timerSpan, userInfo);
    } else {
        navRight.insertBefore(timerSpan, navRight.firstChild);
    }

    updateTimerDisplay();
}

// Обновление отображения таймера
function updateTimerDisplay() {
    var timerSpan = document.getElementById('sessionTimer');
    if (!timerSpan) return;

    var minutes = Math.floor(remainingTime / 60);
    var seconds = remainingTime % 60;

    // Форматируем время
    var timeStr = minutes + ':' + (seconds < 10 ? '0' : '') + seconds;

    timerSpan.textContent = 'Осталось: ' + timeStr;

    // Меняем цвет в зависимости от оставшегося времени
    if (remainingTime <= 60) {
        timerSpan.className = 'session-timer timer-critical';
    } else if (remainingTime <= 120) {
        timerSpan.className = 'session-timer timer-warning';
    } else if (remainingTime <= 240) {
        timerSpan.className = 'session-timer timer-caution';
    } else {
        timerSpan.className = 'session-timer timer-ok';
    }
}

// Сброс таймера при активности пользователя
function resetSessionTimer() {
    remainingTime = SESSION_TIMEOUT;
    updateTimerDisplay();
}

// Основной цикл таймера
function startSessionTimer() {
    // Обновляем каждую секунду
    displayTimer = setInterval(function() {
        remainingTime--;

        if (remainingTime <= 0) {
            // Время вышло - редирект на страницу входа
            clearInterval(displayTimer);
            window.location.href = '/login/pass';
        } else {
            updateTimerDisplay();
        }
    }, 1000);
}

// Слушатели активности пользователя
var activityEvents = ['mousedown', 'mousemove', 'keypress', 'scroll', 'touchstart', 'click'];
activityEvents.forEach(function(event) {
    document.addEventListener(event, resetSessionTimer, true);
});

// Запуск при загрузке страницы
document.addEventListener('DOMContentLoaded', function() {
    createTimerDisplay();
    startSessionTimer();
});