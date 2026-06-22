/**
 * скрипты для управления назначениями
 */

// функция для удаления назначения
function deleteAssignment(button) {
    var id = button.getAttribute('data-id');

    if (confirm('Вы уверены, что хотите удалить это назначение?')) {
        fetch('/api/admin/assignments/' + id, {
            method: 'DELETE',
            headers: {
                'Content-Type': 'application/json'
            }
        })
        .then(function(response) {
            if (response.status === 204) {
                showMessage('Назначение успешно удалено', 'success');
                setTimeout(function() {
                    window.location.reload();
                }, 1500);
            } else if (response.status === 404) {
                showMessage('Назначение не найдено', 'error');
            } else {
                showMessage('Ошибка при удалении назначения', 'error');
            }
        })
        .catch(function(error) {
            showMessage('Ошибка сети: ' + error, 'error');
        });
    }
}

// функция для показа сообщений
function showMessage(text, type) {
    var successDiv = document.getElementById('successMessage');
    var errorDiv = document.getElementById('errorMessage');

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

    setTimeout(function() {
        if (successDiv) successDiv.style.display = 'none';
        if (errorDiv) errorDiv.style.display = 'none';
    }, 3000);
}

// обработка формы создания назначения
document.addEventListener('DOMContentLoaded', function() {
    var assignmentForm = document.getElementById('assignmentForm');
    if (assignmentForm) {
        assignmentForm.addEventListener('submit', function(e) {
            e.preventDefault();

            var userId = document.querySelector('select[name="userId"]').value;
            var documentId = document.querySelector('select[name="documentId"]').value;

            if (!userId || !documentId) {
                alert('Пожалуйста, заполните все поля');
                return;
            }

            fetch('/api/admin/assignments?userId=' + userId +
                  '&documentId=' + documentId, {
                method: 'POST'
            })
            .then(function(response) {
                if (response.ok) {
                    return response.json();
                } else {
                    return response.text().then(function(text) {
                        throw new Error(text);
                    });
                }
            })
            .then(function(data) {
                showMessage('Назначение успешно создано', 'success');
                setTimeout(function() {
                    window.location.href = '/admin/assignments';
                }, 1500);
            })
            .catch(function(error) {
                showMessage('Ошибка: ' + error.message, 'error');
            });
        });
    }
});