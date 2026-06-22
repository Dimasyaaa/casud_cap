/**
 * скрипт для работы с поручениями
 */

// Функция для удаления поручения
function deleteTask(button) {
    const taskId = button.getAttribute('data-id');
    if (confirm('Вы уверены, что хотите удалить это поручение?')) {
        fetch('/api/admin/tasks/' + taskId, {
            method: 'DELETE',
            headers: {
                'Content-Type': 'application/json'
            }
        })
        .then(response => {
            if (response.ok) {
                showMessage('Поручение успешно удалено', 'success');
                setTimeout(() => {
                    location.reload();
                }, 1500);
            } else {
                showMessage('Ошибка при удалении поручения', 'error');
            }
        })
        .catch(error => {
            showMessage('Ошибка сети: ' + error, 'error');
        });
    }
}

// Функция для показа сообщений
function showMessage(text, type) {
    let successDiv = document.getElementById('successMessage');
    let errorDiv = document.getElementById('errorMessage');

    if (successDiv) successDiv.style.display = 'none';
    if (errorDiv) errorDiv.style.display = 'none';

    if (type === 'success') {
        successDiv.style.display = 'block';
        successDiv.textContent = text;
    } else {
        errorDiv.style.display = 'block';
        errorDiv.textContent = text;
    }

    setTimeout(() => {
        if (successDiv) successDiv.style.display = 'none';
        if (errorDiv) errorDiv.style.display = 'none';
    }, 3000);
}

// Скрипт для отправки формы
document.addEventListener('DOMContentLoaded', function() {
    const taskForm = document.getElementById('taskForm');
    if (taskForm) {
        taskForm.addEventListener('submit', function(e) {
            e.preventDefault();

            const formData = new FormData(this);
            const taskData = {
                title: formData.get('title'),
                description: formData.get('description'),
                assignee: { id: formData.get('assigneeId') },
                dueDate: formData.get('deadline'),
                priority: formData.get('priority'),
                status: formData.get('status')
            };

            // если есть родительское поручение
            const parentTaskId = formData.get('parentTask.id');
            if (parentTaskId) {
                taskData.parentTask = { id: parentTaskId };
            }

            fetch('/api/admin/tasks', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify(taskData)
            })
            .then(response => {
                if (response.ok) {
                    window.location.href = '/admin/tasks';
                } else {
                    response.text().then(text => alert('Ошибка: ' + text));
                }
            })
            .catch(error => alert('Ошибка сети: ' + error));
        });
    }
});