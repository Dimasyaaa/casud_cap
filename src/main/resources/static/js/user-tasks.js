/**
 * user-tasks.js - скрипты для работы с поручениями пользователя
 */

// показать сообщение
function showMessage(text, type) {
    let successDiv = document.getElementById('successMessage');
    let errorDiv = document.getElementById('errorMessage');

    if (successDiv) successDiv.style.display = 'none';
    if (errorDiv) errorDiv.style.display = 'none';

    if (type === 'success') {
        if (successDiv) {
            successDiv.style.display = 'block';
            successDiv.textContent = text;
        }
    } else {
        if (errorDiv) {
            errorDiv.style.display = 'block';
            errorDiv.textContent = text;
        }
    }

    setTimeout(() => {
        if (successDiv) successDiv.style.display = 'none';
        if (errorDiv) errorDiv.style.display = 'none';
    }, 3000);
}

// показать уведомление о смене статуса
function showStatusNotification(taskTitle, oldStatus, newStatus) {
    const statusNames = {
        'NEW': 'Новое',
        'IN_PROGRESS': 'В работе',
        'COMPLETED': 'Выполнено',
        'CANCELED': 'Отменено',
        'REASSIGNED': 'Переадресовано'
    };

    const oldName = statusNames[oldStatus] || oldStatus;
    const newName = statusNames[newStatus] || newStatus;

    const notification = document.createElement('div');
    notification.className = 'status-notification';

    let icon = '';
    let color = '';
    if (newStatus === 'IN_PROGRESS') {
        icon = '▶';
        color = '#17a2b8';
    }
    if (newStatus === 'COMPLETED') {
        icon = '✓';
        color = '#28a745';
    }

    notification.style.borderLeftColor = color;
    notification.innerHTML = `
        <div class="notification-content">
            <span class="notification-icon">${icon}</span>
            <div class="notification-text">
                <strong>${taskTitle}</strong><br>
                <span>Статус изменён: ${oldName} → ${newName}</span>
            </div>
        </div>
    `;

    document.body.appendChild(notification);

    setTimeout(() => {
        notification.classList.add('show');
    }, 10);

    setTimeout(() => {
        notification.classList.remove('show');
        setTimeout(() => {
            notification.remove();
        }, 300);
    }, 3000);
}

// обработка всех форм и кнопок после загрузки страницы
document.addEventListener('DOMContentLoaded', function() {

    // ===== ФОРМА СОЗДАНИЯ ПОРУЧЕНИЯ =====
    const taskForm = document.getElementById('taskForm');
    if (taskForm) {
        taskForm.addEventListener('submit', function(e) {
            e.preventDefault();

            const formData = new FormData(this);
            const fileInput = document.getElementById('file');
            const hasFile = fileInput && fileInput.files.length > 0;

            if (hasFile) {
                fetch('/user/api/tasks/with-file', {
                    method: 'POST',
                    body: formData
                })
                .then(response => response.text())
                .then(text => {
                    if (text.startsWith('SUCCESS')) {
                        showMessage('Поручение успешно создано', 'success');
                        setTimeout(() => {
                            window.location.href = '/user/tasks';
                        }, 1500);
                    } else {
                        showMessage('Ошибка: ' + text, 'error');
                    }
                })
                .catch(error => {
                    showMessage('Ошибка сети: ' + error, 'error');
                });
            } else {
                const taskData = {
                    title: formData.get('title'),
                    description: formData.get('description'),
                    assignee: { id: formData.get('assigneeId') },
                    priority: formData.get('priority')
                };

                const deadline = formData.get('deadline');
                if (deadline) {
                    taskData.dueDate = deadline + ':00';
                }

                const parentTaskId = formData.get('parentTask.id');
                if (parentTaskId) {
                    taskData.parentTask = { id: parentTaskId };
                }

                fetch('/user/api/tasks', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify(taskData)
                })
                .then(response => response.text())
                .then(text => {
                    if (text.startsWith('SUCCESS')) {
                        showMessage('Поручение успешно создано', 'success');
                        setTimeout(() => {
                            window.location.href = '/user/tasks';
                        }, 1500);
                    } else {
                        showMessage('Ошибка: ' + text, 'error');
                    }
                })
                .catch(error => {
                    showMessage('Ошибка сети: ' + error, 'error');
                });
            }
        });
    }

    // ===== ФОРМА ВЫПОЛНЕНИЯ ПОРУЧЕНИЯ =====
    const completeForm = document.getElementById('completeForm');
    if (completeForm) {
        completeForm.addEventListener('submit', function(e) {
            e.preventDefault();

            fetch(this.action, {
                method: 'POST',
                body: new FormData(this)
            })
            .then(response => response.text())
            .then(text => {
                if (text.startsWith('SUCCESS')) {
                    showMessage('Поручение успешно выполнено', 'success');
                    setTimeout(() => {
                        window.location.href = '/user/tasks';
                    }, 1500);
                } else {
                    showMessage('Ошибка: ' + text, 'error');
                }
            })
            .catch(error => {
                showMessage('Ошибка сети: ' + error, 'error');
            });
        });
    }

    // ===== ФОРМЫ ИЗМЕНЕНИЯ СТАТУСА =====
    document.querySelectorAll('.status-form').forEach(form => {
        form.addEventListener('submit', function(e) {
            e.preventDefault();

            const formElement = this;
            const newStatus = formElement.querySelector('input[name="status"]').value;
            const taskTitle = formElement.querySelector('button')?.dataset.title || 'Поручение';
            // Определяем старый статус по типу кнопки
            const oldStatus = newStatus === 'IN_PROGRESS' ? 'NEW' : 'IN_PROGRESS';

            fetch(this.action, {
                method: 'POST',
                body: new FormData(this)
            })
            .then(response => response.text())
            .then(text => {
                if (text.startsWith('SUCCESS')) {
                    showStatusNotification(taskTitle, oldStatus, newStatus);
                    showMessage('Статус поручения изменён', 'success');
                    setTimeout(() => {
                        window.location.reload();
                    }, 1500);
                } else {
                    showMessage('Ошибка: ' + text, 'error');
                }
            })
            .catch(error => {
                showMessage('Ошибка сети: ' + error, 'error');
            });
        });
    });

    // ===== КНОПКИ ИЗМЕНЕНИЯ СТАТУСА =====
    document.querySelectorAll('.change-status').forEach(button => {
        button.addEventListener('click', function() {
            const taskId = this.dataset.id;
            const status = this.dataset.status;
            const taskTitle = this.dataset.title || 'Поручение';

            const formData = new FormData();
            formData.append('status', status);

            const oldStatus = status === 'IN_PROGRESS' ? 'NEW' : 'IN_PROGRESS';

            fetch('/user/api/tasks/' + taskId + '/status', {
                method: 'POST',
                body: formData
            })
            .then(response => response.text())
            .then(text => {
                if (text.startsWith('SUCCESS')) {
                    showStatusNotification(taskTitle, oldStatus, status);
                    showMessage('Статус поручения изменён', 'success');
                    setTimeout(() => {
                        location.reload();
                    }, 1500);
                } else {
                    showMessage('Ошибка: ' + text, 'error');
                }
            })
            .catch(error => {
                showMessage('Ошибка сети: ' + error, 'error');
            });
        });
    });
});