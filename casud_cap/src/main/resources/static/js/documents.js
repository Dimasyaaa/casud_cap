/**
 * скрипт для работы с документами
 * работает и на странице списка, и на странице формы
 */

// функция для показа сообщений
function showMessage(text, type) {
    var successDiv = document.getElementById('successMessage');
    var errorDiv = document.getElementById('errorMessage');

    if (!successDiv || !errorDiv) return;

    successDiv.style.display = 'none';
    errorDiv.style.display = 'none';

    if (type === 'success') {
        successDiv.style.display = 'block';
        successDiv.textContent = text;
    } else {
        errorDiv.style.display = 'block';
        errorDiv.textContent = text;
    }

    setTimeout(function() {
        if (successDiv) successDiv.style.display = 'none';
        if (errorDiv) errorDiv.style.display = 'none';
    }, 3000);
}

// функция для удаления документа
function deleteDocument(button) {
    var id = button.getAttribute('data-id');
    var title = button.getAttribute('data-title');

    if (confirm('Вы уверены, что хотите удалить документ "' + title + '"?')) {
        fetch('/api/admin/documents/' + id, {
            method: 'DELETE',
            headers: {
                'Content-Type': 'application/json'
            }
        })
        .then(function(response) {
            if (response.status === 204) {
                showMessage('Документ успешно удален', 'success');
                setTimeout(function() {
                    window.location.reload();
                }, 1500);
            } else if (response.status === 404) {
                showMessage('Документ не найден', 'error');
            } else {
                showMessage('Ошибка при удалении документа', 'error');
            }
        })
        .catch(function(error) {
            showMessage('Ошибка сети: ' + error, 'error');
        });
    }
}

// логика для формы создания/редактирования документа
document.addEventListener('DOMContentLoaded', function() {

    // для формы редактирования
    var documentForm = document.getElementById('documentForm');
    if (documentForm) {
        documentForm.addEventListener('submit', function(e) {
            e.preventDefault();

            var form = this;
            var url = form.action;
            var formData = new FormData(form);
            var methodInput = document.querySelector('input[name="_method"]');

            var documentData = {
                title: formData.get('title'),
                description: formData.get('description'),
                fileName: formData.get('fileName'),
                filePath: formData.get('filePath')
            };

            var method = 'PUT';
            if (!methodInput) {
                method = 'POST';
            }

            fetch(url, {
                method: method,
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify(documentData)
            }).then(function(response) {
                if (response.ok) {
                    showMessage('Документ успешно сохранен', 'success');
                    setTimeout(function() {
                        window.location.href = '/admin/documents';
                    }, 1500);
                } else {
                    showMessage('Ошибка при сохранении документа', 'error');
                }
            }).catch(function(error) {
                showMessage('Ошибка сети: ' + error, 'error');
            });
        });
    }

    // для формы загрузки
    var uploadForm = document.getElementById('uploadForm');
    if (uploadForm) {
        uploadForm.addEventListener('submit', function(e) {
            e.preventDefault();

            const formData = new FormData(this);
            const userId = document.getElementById('currentUserId')?.value;

            if (userId) {
                formData.append('uploadedById', userId);
            }

            fetch('/api/admin/files/upload', {
                method: 'POST',
                body: formData
            })
            .then(response => {
                if (response.ok) {
                    showMessage('Документ успешно загружен', 'success');
                    setTimeout(() => {
                        window.location.href = '/admin/documents';
                    }, 1500);
                } else {
                    return response.text().then(text => {
                        showMessage('Ошибка: ' + text, 'error');
                    });
                }
            })
            .catch(error => {
                showMessage('Ошибка сети: ' + error, 'error');
            });
        });
    }
});