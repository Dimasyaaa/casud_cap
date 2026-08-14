/**
 * скрипты для работы с поручениями администратора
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

// удаление поручения
function deleteTask(button) {
    var id = button.getAttribute('data-id');

    if (confirm('Вы уверены, что хотите удалить это поручение?')) {
        fetch('/api/admin/tasks/' + id, {
            method: 'DELETE',
            headers: {
                'Content-Type': 'application/json'
            }
        })
        .then(response => response.text())
        .then(text => {
            if (text.startsWith('SUCCESS:')) {
                showMessage(text.replace('SUCCESS:', ''), 'success');
                setTimeout(() => {
                    window.location.reload();
                }, 1500);
            } else if (text.startsWith('ERROR:')) {
                showMessage(text.replace('ERROR:', ''), 'error');
            } else {
                showMessage('Ошибка: ' + text, 'error');
            }
        })
        .catch(error => {
            showMessage('Ошибка сети: ' + error, 'error');
        });
    }
}

// обработка форм изменения статуса (на странице просмотра)
document.addEventListener('DOMContentLoaded', function() {

    // обработка всех форм с классом status-form
    document.querySelectorAll('.status-form').forEach(form => {
        form.addEventListener('submit', function(e) {
            e.preventDefault();

            fetch(this.action, {
                method: 'POST',
                body: new FormData(this)
            })
            .then(response => response.text())
            .then(text => {
                if (text.startsWith('SUCCESS:')) {
                    showMessage(text.replace('SUCCESS:', ''), 'success');
                    setTimeout(() => {
                        window.location.reload();
                    }, 1500);
                } else {
                    showMessage('Ошибка: ' + text, 'error');
                }
            })
            .catch(error => showMessage('Ошибка сети: ' + error, 'error'));
        });
    });

    // обработка формы выполнения поручения (task-complete)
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
                if (text.startsWith('SUCCESS:')) {
                    showMessage(text.replace('SUCCESS:', ''), 'success');
                    setTimeout(() => {
                        window.location.href = '/admin/tasks';
                    }, 1500);
                } else {
                    showMessage('Ошибка: ' + text, 'error');
                }
            })
            .catch(error => showMessage('Ошибка сети: ' + error, 'error'));
        });
    }

    // обработка формы создания/редактирования поручения (task-form)
    const taskForm = document.getElementById('taskForm');
    if (taskForm) {
        taskForm.addEventListener('submit', function(e) {
            e.preventDefault();

            const formData = new FormData(this);
            const url = this.action;
            const methodInput = document.querySelector('input[name="_method"]');
            const hasFile = document.getElementById('file')?.files.length > 0;

            if (methodInput && methodInput.value === 'PUT') {
                // редактирование
                const taskData = {
                    description: formData.get('description')
                };

                const deadline = formData.get('deadline');
                if (deadline) {
                    taskData.dueDate = deadline + ':00';
                }

                fetch(url, {
                    method: 'PUT',
                    headers: {
                        'Content-Type': 'application/json'
                    },
                    body: JSON.stringify(taskData)
                })
                .then(response => {
                    if (response.ok) {
                        showMessage('Поручение успешно обновлено', 'success');
                        setTimeout(() => {
                            window.location.href = '/admin/tasks';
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
            } else {
                // создание нового
                if (hasFile) {
                    fetch(url, {
                        method: 'POST',
                        body: formData
                    })
                    .then(response => {
                        if (response.ok) {
                            showMessage('Поручение успешно создано', 'success');
                            setTimeout(() => {
                                window.location.href = '/admin/tasks';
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

                    fetch(url, {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/json'
                        },
                        body: JSON.stringify(taskData)
                    })
                    .then(response => {
                        if (response.ok) {
                            showMessage('Поручение успешно создано', 'success');
                            setTimeout(() => {
                                window.location.href = '/admin/tasks';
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
                }
            }
        });
    }

    // Поиск и фильтр по таблице поручений
    var searchInput = document.getElementById('searchTasks');
    var statusFilter = document.getElementById('filterStatus');
    var table = document.getElementById('tasksTable');
    var searchInfo = document.getElementById('searchTasksInfo');

    if (searchInput && table) {
        searchInput.addEventListener('input', function() {
            filterTasksTable();
        });
    }

    if (statusFilter && table) {
        statusFilter.addEventListener('change', function() {
            filterTasksTable();
        });
    }

    function filterTasksTable() {
        if (!table) return;

        var searchQuery = searchInput ? searchInput.value.toLowerCase().trim() : '';
        var statusFilterValue = statusFilter ? statusFilter.value.toLowerCase() : '';
        var rows = table.querySelectorAll('tbody tr');
        var visibleCount = 0;
        var totalCount = rows.length;

        rows.forEach(function(row) {
            // Проверяем что это не строка "Поручений не найдено"
            if (row.querySelector('.no-data')) return;

            var text = row.textContent.toLowerCase();
            var matchesSearch = !searchQuery || text.indexOf(searchQuery) > -1;

            var statusCell = row.querySelector('td:nth-child(8)');
            var statusText = statusCell ? statusCell.textContent.toLowerCase().trim() : '';
            var matchesStatus = !statusFilterValue || statusText.indexOf(statusFilterValue) > -1;

            if (matchesSearch && matchesStatus) {
                row.classList.remove('hidden');
                visibleCount++;
            } else {
                row.classList.add('hidden');
            }
        });

        if (searchInfo) {
            if ((searchQuery || statusFilterValue) && visibleCount !== totalCount) {
                searchInfo.textContent = 'Найдено: ' + visibleCount + ' из ' + totalCount;
                searchInfo.classList.add('show');
            } else {
                searchInfo.classList.remove('show');
            }
        }
    }
});