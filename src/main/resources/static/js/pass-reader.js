/**
 * pass-reader.js - работа со сканером пропусков через READER API
 *
 * Сканирование происходит ТОЛЬКО по нажатию кнопки.
 * Это предотвращает перегрузку READER постоянными запросами.
 *
 * Автоматическая инициализация:
 * При загрузке страницы скрипт ищет все элементы с атрибутом data-pass-reader
 * и создаёт для них экземпляр PassReader с нужным режимом.
 *
 * Поддерживаемые значения data-pass-reader:
 *   - "login"       - режим входа (отправляет форму #passForm)
 *   - "acknowledge" - режим подписания (вызывает acknowledgeWithPass)
 */

// ==================== КЛАСС PassReader ====================

class PassReader {
    constructor(options = {}) {
        // режим работы: 'manual' (по кнопке) или 'auto-polling' (автоматический)
        this.mode = options.mode || 'manual';
        // задержка между последовательными запросами (мс)
        this.pollingDelay = options.pollingDelay || 12000;
        // задержка после ошибки (мс)
        this.errorDelay = options.errorDelay || 15000;
        // задержка перед сбросом последнего считанного пропуска (мс)
        this.resetDelay = options.resetDelay || 2000;

        this.isPolling = false;
        this.isRequestInProgress = false;
        this.lastNomkard = null;
        this.enabled = true;

        // callback'и
        this.onScan = options.onScan || function() {};
        this.onError = options.onError || function() {};
        this.onStatusChange = options.onStatusChange || function() {};

        this.init();
    }

    // инициализация
    init() {
            if (this.mode === 'manual') {
                // Для страницы входа
                const scanButton = document.getElementById('scanButton');
                if (scanButton) {
                    // Начальное состояние
                    this.setButtonState('waiting', 'Нажмите для входа в систему');

                    scanButton.addEventListener('click', () => this.scanCard());
                    console.log('Сканер пропусков активирован (режим по кнопке)');
                } else {
                    console.error('Кнопка #scanButton не найдена');
                }
            } else if (this.mode === 'auto-polling') {
                this.setButtonState('waiting', 'Приложите пропуск к считывателю...');
                this.startPolling();
                console.log('Сканер пропусков активирован (автоматический режим)');
            }
    }

    /**
     * Ручное сканирование по кнопке
     */
    async scanCard() {
            if (this.isRequestInProgress) {
                console.log('Сканирование уже выполняется...');
                return;
            }
            if (!this.enabled) {
                console.log('Сканер отключён');
                return;
            }

            this.isRequestInProgress = true;
            this.setButtonState('reading', 'Приложите пропуск к считывателю...');
            this.disableButton();

            try {
                const response = await fetch('/api/reader/read');
                const data = await response.json();

                if (data.status === 'ok' && data.nomkard) {
                    const nomkard = data.nomkard;
                    if (nomkard !== this.lastNomkard) {
                        this.lastNomkard = nomkard;
                        console.log('Считан пропуск:', nomkard);
                        this.setButtonState('success', 'Пропуск считан: ' + nomkard);
                        this.onScan(nomkard);
                        setTimeout(() => {
                            this.lastNomkard = null;
                            if (this.enabled) {
                                this.setButtonState('waiting', 'Нажмите для входа в систему');
                                this.enableButton();
                            }
                        }, this.resetDelay);
                    } else {
                        this.setButtonState('error', 'Этот пропуск уже был считан');
                        setTimeout(() => {
                            this.setButtonState('waiting', 'Нажмите для входа в систему');
                            this.enableButton();
                        }, 2000);
                    }
                } else {
                    this.setButtonState('error', 'Пропуск не считан. Попробуйте ещё раз.');
                    setTimeout(() => {
                        this.setButtonState('waiting', 'Нажмите для входа в систему');
                        this.enableButton();
                    }, 2000);
                }
            } catch (error) {
                console.error('Ошибка опроса READER:', error);
                this.setButtonState('error', ' Ошибка соединения с сервером');
                setTimeout(() => {
                    this.setButtonState('waiting', 'Нажмите для входа в систему');
                    this.enableButton();
                }, 2000);
            } finally {
                this.isRequestInProgress = false;
            }
        }

        /**
         * Установить состояние кнопки (текст + класс)
         */
        setButtonState(state, message) {
            const button = document.getElementById('scanButton');
            if (button) {
                // Убираем все классы состояний
                button.classList.remove('waiting', 'reading', 'success', 'error');
                // Добавляем новый класс состояния
                button.classList.add(state);
                // Меняем текст
                button.textContent = message;
            }
            this.onStatusChange(state, message);
        }

        disableButton() {
            const button = document.getElementById('scanButton');
            if (button) {
                button.disabled = true;
            }
        }

        enableButton() {
            const button = document.getElementById('scanButton');
            if (button) {
                button.disabled = false;
            }
        }

        startPolling() {
            this.isPolling = true;
            this.pollLoop();
        }

        async pollLoop() {
            if (!this.isPolling || !this.enabled) {
                return;
            }

            if (this.isRequestInProgress) {
                setTimeout(() => this.pollLoop(), 1000);
                return;
            }

            try {
                this.isRequestInProgress = true;
                this.setButtonState('reading', 'Считывание...');
                const response = await fetch('/api/reader/read');
                const data = await response.json();
                this.isRequestInProgress = false;

                if (data.status === 'ok' && data.nomkard) {
                    const nomkard = data.nomkard;
                    if (nomkard !== this.lastNomkard) {
                        this.lastNomkard = nomkard;
                        console.log('Считан пропуск:', nomkard);
                        this.setButtonState('success', 'Пропуск считан!!! ');
                        this.onScan(nomkard);
                        this.stopPolling();
                        return;
                    }
                }

                this.setButtonState('waiting', 'Приложите пропуск к считывателю...');

                if (this.isPolling && this.enabled) {
                    setTimeout(() => this.pollLoop(), this.pollingDelay);
                }
            } catch (error) {
                this.isRequestInProgress = false;
                console.error('Ошибка polling:', error);
                this.setButtonState('waiting', 'Приложите пропуск к считывателю...');
                if (this.isPolling && this.enabled) {
                    setTimeout(() => this.pollLoop(), this.errorDelay);
                }
            }
        }

        stopPolling() {
            this.isPolling = false;
        }

        disable() {
            this.enabled = false;
            this.stopPolling();
            this.disableButton();
            this.setButtonState('disabled', 'Сканер отключён');
        }

        enable() {
            this.enabled = true;
            this.setButtonState('waiting', this.mode === 'auto-polling' ? 'Приложите пропуск к считывателю...' : 'Нажмите для входа в систему');
            if (this.mode === 'auto-polling') {
                this.startPolling();
            } else {
                this.enableButton();
            }
        }

        destroy() {
            this.stopPolling();
        }
    }

    window.PassReader = PassReader;


// ==================== АВТОМАТИЧЕСКАЯ ИНИЦИАЛИЗАЦИЯ ====================

document.addEventListener('DOMContentLoaded', function() {
    const readerElements = document.querySelectorAll('[data-pass-reader]');

    readerElements.forEach(function(element) {
        const mode = element.getAttribute('data-pass-reader');
        const resetDelay = parseInt(element.getAttribute('data-reset-delay') || '2000', 10);

        if (mode === 'login') {
            // Режим входа - создаём reader сразу (по кнопке)
            new PassReader({
                mode: 'manual',
                resetDelay: resetDelay,
                onScan: function(nomkard) {
                    const input = document.getElementById('nomkardInput');
                    const form = document.getElementById('passForm');
                    if (input && form) {
                        input.value = nomkard;
                        form.submit();
                    }
                },
                onError: function(error) {
                    console.error('Ошибка сканера:', error);
                }
            });
            console.log('Сканер для входа создан (режим по кнопке)');
        }
        // Для mode === 'acknowledge' НЕ создаём reader сразу - создадим при нажатии "Ознакомлен"
    });
});