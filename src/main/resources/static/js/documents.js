/**
 * скрипт для работы с документами
 */

// функция для показа сообщений
function showMessage(text, type) {
    var successDiv = document.getElementById('successMessage');
    var errorDiv = document.getElementById('errorMessage');

    if (successDiv) {
        successDiv.style.display = 'none';
        successDiv.textContent = '';
    }
    if (errorDiv) {
        errorDiv.style.display = 'none';
        errorDiv.textContent = '';
    }

    if (type === 'success' && successDiv) {
        successDiv.style.display = 'block';
        successDiv.textContent = text;
    } else if (type === 'error' && errorDiv) {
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
                    window.location.href = '/admin/documents';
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
            var documentId = form.getAttribute('data-document-id');

            var documentData = {
                title: document.getElementById('title').value,
                description: document.getElementById('description').value,
            };

            // Отправляем PUT запрос
            fetch('/api/admin/documents/' + documentId, {
                method: 'PUT',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify(documentData)
            }).then(function(response) {
                if (response.ok) {
                    showMessage('Документ успешно сохранён!', 'success');
                    setTimeout(function() {
                        window.location.href = '/admin/documents';
                    }, 1500);
                } else {
                    showMessage('Ошибка при сохранении документа (код: ' + response.status + ')', 'error');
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

    // Поиск по таблице документов
    var searchInput = document.getElementById('searchDocuments');
    var table = document.getElementById('documentsTable');

    if (searchInput && table) {
        searchInput.addEventListener('input', function() {
            applyAllFilters();
        });
    }
});

// Универсальная функция фильтрации таблицы (для совместимости)
function filterTable(query, table, infoElement) {
    var filter = query.toLowerCase().trim();
    var rows = table.querySelectorAll('tbody tr');
    var visibleCount = 0;
    var totalCount = rows.length;

    rows.forEach(function(row) {
        var text = row.textContent.toLowerCase();
        if (text.indexOf(filter) > -1) {
            row.classList.remove('hidden');
            visibleCount++;
        } else {
            row.classList.add('hidden');
        }
    });

    if (infoElement) {
        if (filter && visibleCount !== totalCount) {
            infoElement.textContent = 'Найдено: ' + visibleCount + ' из ' + totalCount;
            infoElement.classList.add('show');
        } else {
            infoElement.classList.remove('show');
        }
    }
}