/**
 * document-view.js - скрипты для просмотра документа
 */

let currentZoom = 1;

// увеличение масштаба
function zoomIn() {
    currentZoom += 0.1;
    applyZoom();
}

// уменьшение масштаба
function zoomOut() {
    if (currentZoom > 0.5) {
        currentZoom -= 0.1;
        applyZoom();
    }
}

// сброс масштаба
function resetZoom() {
    currentZoom = 1;
    applyZoom();
}

// применение масштаба
function applyZoom() {
    const viewer = document.getElementById('viewerContent');
    const pdfViewer = document.getElementById('pdfViewer');
    const imageViewer = document.getElementById('imageViewer');

    if (pdfViewer) {
        pdfViewer.style.transform = `scale(${currentZoom})`;
        pdfViewer.style.transformOrigin = 'top left';
    }

    if (imageViewer) {
        imageViewer.style.transform = `scale(${currentZoom})`;
        imageViewer.style.transformOrigin = 'top center';
    }

    if (viewer) {
        viewer.style.overflow = 'auto';
    }
}

/**
 * Начало процесса ознакомления
 * Скрывает кнопку "Ознакомлен" и запускает автоматический polling
 */
function startAcknowledgment() {
    console.log('Начало процесса ознакомления - запуск автоматического сканирования');

    // Скрываем шаг 1 (кнопка "Ознакомлен")
    const step1 = document.getElementById('step1');
    if (step1) {
        step1.style.display = 'none';
    }

    // Показываем шаг 2 (индикатор сканера)
    const step2 = document.getElementById('step2');
    if (step2) {
        step2.style.display = 'block';
    }

    // Прокручиваем к блоку подписи
    const signSection = document.getElementById('sign-section');
    if (signSection) {
        signSection.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }

    // Создаём и запускаем reader с автоматическим polling
    if (!window.acknowledgeReader) {
        window.acknowledgeReader = new PassReader({
            mode: 'auto-polling',
            pollingDelay: 12000,  // 12 секунд между запросами
            resetDelay: 3000,
            onScan: function(nomkard) {
                acknowledgeWithPass(nomkard);
            },
            onError: function(error) {
                console.error('Ошибка сканера:', error);
            }
        });
        console.log('Сканер для ознакомления создан и запущен (auto-polling)');
    } else {
        // Если reader уже создан - просто включаем его
        window.acknowledgeReader.enable();
        console.log('Сканер для ознакомления включён');
    }
}

/**
 * Ознакомление с документом с проверкой пропуска
 * Вызывается автоматически при считывании пропуска
 *
 * @param {string} passNumber - номер пропуска (nomkard)
 */
function acknowledgeWithPass(passNumber) {
    const status = document.getElementById('readerStatus');

    // Обновляем статус
    if (status) {
        status.textContent = 'Проверка пропуска...';
        status.className = 'reader-status reading';
    }

    // Отправляем AJAX-запрос с номером пропуска
    fetch('/user/documents/acknowledge/quick/' + ASSIGNMENT_ID, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json'
        },
        body: JSON.stringify({ nomkard: passNumber })
    })
    .then(response => {
        if (response.ok) {
            // Успех
            if (status) {
                status.textContent = 'Ознакомлен с документом!';
                status.className = 'reader-status success';
            }

            setTimeout(() => {
                window.location.href = '/user/pending';
            }, 1500);
        } else if (response.status === 400) {
            return response.text().then(text => {
                if (status) {
                    status.textContent = text + '. Попробуйте ещё раз.';
                    status.className = 'reader-status error';
                }
                // после ошибки продолжаем polling через 3 секунды
                setTimeout(() => {
                    if (window.acknowledgeReader) {
                        window.acknowledgeReader.enable();
                    }
                }, 3000);
            });
        } else if (response.status === 403) {
            if (status) {
                status.textContent = 'Пропуск не распознан или не принадлежит вам. Попробуйте ещё раз.';
                status.className = 'reader-status error';
            }
            setTimeout(() => {
                if (window.acknowledgeReader) {
                    window.acknowledgeReader.enable();
                }
            }, 3000);
        } else {
            if (status) {
                status.textContent = 'Ошибка при подписании документа';
                status.className = 'reader-status error';
            }
            setTimeout(() => {
                if (window.acknowledgeReader) {
                    window.acknowledgeReader.enable();
                }
            }, 3000);
        }
    })
    .catch(error => {
        console.error('Error:', error);
        if (status) {
            status.textContent = 'Ошибка соединения с сервером';
            status.className = 'reader-status error';
        }
        setTimeout(() => {
            if (window.acknowledgeReader) {
                window.acknowledgeReader.enable();
            }
        }, 3000);
    });
}

// инициализация при загрузке
document.addEventListener('DOMContentLoaded', function() {
    console.log('Страница просмотра документа загружена');
});