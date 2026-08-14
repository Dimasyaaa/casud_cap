/**
 * скрипты для управления назначениями
 */

// ==================== ПОКАЗ СООБЩЕНИЙ ====================

// Показать сообщение через модальное окно
function showMessage(text, type) {
    var modal = document.getElementById('notificationModal');
    var overlay = document.getElementById('modalOverlay');
    var title = document.getElementById('modalTitle');
    var body = document.getElementById('modalBody');

    if (!modal || !overlay) return;

    modal.classList.remove('modal-success', 'modal-error', 'modal-warning', 'modal-info');

    if (type === 'success') {
        modal.classList.add('modal-success');
        title.textContent = 'Успешно';
    } else if (type === 'error') {
        modal.classList.add('modal-error');
        title.textContent = 'Ошибка';
    } else if (type === 'warning') {
        modal.classList.add('modal-warning');
        title.textContent = 'Внимание';
    } else {
        modal.classList.add('modal-info');
        title.textContent = 'Информация';
    }

    body.innerHTML = text;
    modal.style.display = 'flex';
    overlay.style.display = 'block';
    document.body.style.overflow = 'hidden';
}

// Закрыть модальное окно
function closeModal() {
    var modal = document.getElementById('notificationModal');
    var overlay = document.getElementById('modalOverlay');

    if (modal) modal.style.display = 'none';
    if (overlay) overlay.style.display = 'none';
    document.body.style.overflow = '';
}

// ==================== ОЧИСТКА ФОРМЫ ====================

function clearForm() {
    var docCheckboxes = document.querySelectorAll('.docCheckbox');
    docCheckboxes.forEach(function(cb) {
        cb.checked = false;
    });

    var userCheckboxes = document.querySelectorAll('.userCheckbox');
    userCheckboxes.forEach(function(cb) {
        cb.checked = false;
    });

    updateSelectedCount('docCheckbox', 'selectedDocsCount');
    updateSelectedCount('userCheckbox', 'selectedUsersCount');

    var dueDateInput = document.getElementById('dueDate');
    if (dueDateInput) {
        dueDateInput.value = '';
    }

    var departmentFilter = document.getElementById('departmentFilter');
    if (departmentFilter) {
        departmentFilter.value = '';
    }

    var subDepartmentFilter = document.getElementById('subDepartmentFilter');
    if (subDepartmentFilter) {
        subDepartmentFilter.value = '';
    }

    // Показываем всех пользователей после очистки
    filterByDepartmentAndSubDepartment();
}

// ==================== УДАЛЕНИЕ НАЗНАЧЕНИЯ ====================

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
            return response.text().then(function(text) {
                return { status: response.status, text: text };
            });
        })
        .then(function(result) {
            if (result.status === 200 && result.text.startsWith('SUCCESS')) {
                showMessage('Назначение успешно удалено', 'success');
                setTimeout(function() {
                    window.location.reload();
                }, 1500);
            } else if (result.status === 404) {
                showMessage('Назначение не найдено', 'error');
            } else {
                var errorMsg = result.text.startsWith('ERROR:')
                    ? result.text.replace('ERROR:', '')
                    : 'Ошибка при удалении назначения';
                showMessage(errorMsg, 'error');
            }
        })
        .catch(function(error) {
            showMessage('Ошибка сети: ' + error, 'error');
        });
    }
}

// ==================== ФИЛЬТРАЦИЯ СПИСКОВ ====================

// Фильтрация списка с чекбоксами
function filterList(inputId, listId) {
    var input = document.getElementById(inputId);
    var list = document.getElementById(listId);

    if (!input || !list) return;

    var filter = input.value.toLowerCase();
    var items = list.querySelectorAll('.checkbox-item');

    items.forEach(function(item) {
        var name = item.getAttribute('data-name') || '';
        if (name.indexOf(filter) > -1) {
            item.style.display = '';
        } else {
            item.style.display = 'none';
        }
    });
}

// ОБНОВЛЕННАЯ ФУНКЦИЯ: фильтрация по СП и ВСП
function filterByDepartmentAndSubDepartment() {
    var departmentSelect = document.getElementById('departmentFilter');
    var subDepartmentSelect = document.getElementById('subDepartmentFilter');
    var usersList = document.getElementById('usersList');

    if (!departmentSelect || !usersList) return;

    var selectedDepartment = departmentSelect.value;
    var selectedSubDepartment = subDepartmentSelect ? subDepartmentSelect.value : '';

    var items = usersList.querySelectorAll('.checkbox-item');

    // Собираем уникальные ВСП для выбранного СП
    var uniqueSubDepartments = new Set();

    items.forEach(function(item) {
        var itemDepartment = item.getAttribute('data-department') || '';
        var itemSubDepartment = item.getAttribute('data-sub-department') || '';

        // Собираем ВСП для выбранного СП
        if (selectedDepartment === '' || itemDepartment === selectedDepartment) {
            if (itemSubDepartment) {
                uniqueSubDepartments.add(itemSubDepartment);
            }
        }

        // Применяем фильтры
        var showByDepartment = (selectedDepartment === '' || itemDepartment === selectedDepartment);
        var showBySubDepartment = (selectedSubDepartment === '' || itemSubDepartment === selectedSubDepartment);

        if (showByDepartment && showBySubDepartment) {
            item.classList.remove('filtered-out');
            item.style.display = '';
        } else {
            item.classList.add('filtered-out');
            item.style.display = 'none';
        }
    });

    // Обновляем список ВСП в выпадающем списке
    updateSubDepartmentFilter(uniqueSubDepartments, selectedSubDepartment);

    // Обновляем счётчик
    updateSelectedCount('userCheckbox', 'selectedUsersCount');
}

// Обновление списка ВСП в фильтре
function updateSubDepartmentFilter(uniqueSubDepartments, selectedValue) {
    var subDepartmentSelect = document.getElementById('subDepartmentFilter');
    if (!subDepartmentSelect) return;

    // Сохраняем текущее выбранное значение
    var currentValue = selectedValue || subDepartmentSelect.value;

    // Очищаем список, оставляя только "Все ВСП"
    while (subDepartmentSelect.options.length > 0) {
        subDepartmentSelect.remove(0);
    }

    // Добавляем опцию "Все ВСП"
    var allOption = document.createElement('option');
    allOption.value = '';
    allOption.textContent = 'Все ВСП';
    subDepartmentSelect.appendChild(allOption);

    // Добавляем уникальные ВСП
    var sortedSubDepartments = Array.from(uniqueSubDepartments).sort();
    sortedSubDepartments.forEach(function(subDept) {
        var option = document.createElement('option');
        option.value = subDept;
        option.textContent = subDept;
        subDepartmentSelect.appendChild(option);
    });

    // Восстанавливаем выбранное значение, если оно есть в списке
    var found = false;
    for (var i = 0; i < subDepartmentSelect.options.length; i++) {
        if (subDepartmentSelect.options[i].value === currentValue) {
            subDepartmentSelect.selectedIndex = i;
            found = true;
            break;
        }
    }

    // Если значение не найдено, выбираем "Все ВСП"
    if (!found) {
        subDepartmentSelect.selectedIndex = 0;
    }
}

// ==================== УПРАВЛЕНИЕ ЧЕКБОКСАМИ ====================

// Выбрать все видимые чекбоксы
function selectAll(checkboxClass) {
    var checkboxes = document.querySelectorAll('.' + checkboxClass);
    checkboxes.forEach(function(cb) {
        if (cb.closest('.checkbox-item').style.display !== 'none' &&
            !cb.closest('.checkbox-item').classList.contains('filtered-out')) {
            cb.checked = true;
        }
    });

    var countId = checkboxClass === 'userCheckbox' ? 'selectedUsersCount' : 'selectedDocsCount';
    updateSelectedCount(checkboxClass, countId);
}

// Снять выбор со всех чекбоксов
function deselectAll(checkboxClass) {
    var checkboxes = document.querySelectorAll('.' + checkboxClass);
    checkboxes.forEach(function(cb) {
        cb.checked = false;
    });

    var countId = checkboxClass === 'userCheckbox' ? 'selectedUsersCount' : 'selectedDocsCount';
    updateSelectedCount(checkboxClass, countId);
}

// Обновление счётчика выбранных элементов
function updateSelectedCount(checkboxClass, countId) {
    var checkboxes = document.querySelectorAll('.' + checkboxClass + ':checked');
    var countSpan = document.getElementById(countId);

    if (countSpan) {
        countSpan.textContent = 'Выбрано: ' + checkboxes.length;
    }

    updateAssignmentInfo();
}

// Обновление информации о назначениях
function updateAssignmentInfo() {
    var docsCount = document.querySelectorAll('.docCheckbox:checked').length;
    var usersCount = document.querySelectorAll('.userCheckbox:checked').length;
    var totalAssignments = docsCount * usersCount;

    var selectedInfo = document.getElementById('selectedInfo');
    var selectedDocsCountInfo = document.getElementById('selectedDocsCountInfo');
    var selectedUsersCountInfo = document.getElementById('selectedUsersCountInfo');
    var totalAssignmentsSpan = document.getElementById('totalAssignments');

    if (selectedInfo && selectedDocsCountInfo && selectedUsersCountInfo && totalAssignmentsSpan) {
        if (docsCount > 0 && usersCount > 0) {
            selectedInfo.style.display = 'block';
            selectedDocsCountInfo.textContent = docsCount;
            selectedUsersCountInfo.textContent = usersCount;
            totalAssignmentsSpan.textContent = totalAssignments;
        } else {
            selectedInfo.style.display = 'none';
        }
    }
}

// Сбор выбранных ID из чекбоксов
function getSelectedIds(checkboxClass) {
    var checkboxes = document.querySelectorAll('.' + checkboxClass + ':checked');
    return Array.from(checkboxes).map(function(cb) {
        return parseInt(cb.value);
    });
}

// ==================== УНИВЕРСАЛЬНАЯ ФИЛЬТРАЦИЯ ТАБЛИЦЫ ====================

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

// ==================== ОБРАБОТКА ФОРМЫ СОЗДАНИЯ НАЗНАЧЕНИЯ ====================

document.addEventListener('DOMContentLoaded', function() {
    var assignmentForm = document.getElementById('assignmentForm');

    // Инициализация фильтра ВСП при загрузке страницы
    if (document.getElementById('departmentFilter')) {
        filterByDepartmentAndSubDepartment();
    }

    if (assignmentForm) {
        assignmentForm.addEventListener('submit', function(e) {
            e.preventDefault();

            var dueDateInput = document.getElementById('dueDate');

            var selectedDocumentIds = getSelectedIds('docCheckbox');
            var selectedUserIds = getSelectedIds('userCheckbox');

            var dueDate = dueDateInput ? dueDateInput.value : '';

            if (dueDate && dueDate.length === 10) {
                dueDate = dueDate + 'T23:59:59';
            }

            if (selectedDocumentIds.length === 0) {
                showMessage('Выберите хотя бы один документ', 'error');
                return;
            }

            if (selectedUserIds.length === 0) {
                showMessage('Выберите хотя бы одного пользователя', 'error');
                return;
            }

            if (!dueDate) {
                showMessage('Укажите срок выполнения', 'error');
                return;
            }

            var data = {
                documentIds: selectedDocumentIds,
                userIds: selectedUserIds,
                dueDate: dueDate
            };

            fetch('/api/admin/assignments/batch', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(data)
            })
            .then(function(response) {
                var contentType = response.headers.get('content-type');

                if (contentType && contentType.indexOf('application/json') !== -1) {
                    return response.json().then(function(result) {
                        return { status: response.status, ok: response.ok, result: result };
                    });
                }

                return response.text().then(function(text) {
                    if (text.includes('<!DOCTYPE') || text.includes('<html')) {
                        return {
                            status: response.status,
                            ok: false,
                            result: { message: 'Сервер вернул HTML вместо JSON. Возможно, сессия истекла.' }
                        };
                    }
                    return { status: response.status, ok: response.ok, result: { message: text } };
                });
            })
            .then(function(data) {
                var response = data;
                var result = response.result || {};

                if (response.ok) {
                    var message = '';

                    if (result.created > 0) {
                        message += '<p><strong>Успешно создано назначений:</strong> ' + result.created + '</p>';
                    }

                    if (result.alreadyExists > 0) {
                        message += '<p><strong>Уже существовало:</strong> ' + result.alreadyExists + '</p>';

                        if (result.existingAssignments && result.existingAssignments.length > 0) {
                            message += '<div class="existing-list">';
                            result.existingAssignments.forEach(function(item) {
                                message += '<div>' + item + '</div>';
                            });
                            message += '</div>';
                        }
                    }

                    if (result.alreadyExists > 0 && result.created === 0) {
                        showMessage(message, 'warning');
                    } else if (result.created > 0) {
                        showMessage(message, 'success');
                        clearForm();
                    }
                } else {
                    var errorMsg = 'Неизвестная ошибка';

                    if (response.status === 401 || response.status === 403) {
                        errorMsg = 'Сессия истекла. Пожалуйста, войдите снова.';
                        setTimeout(function() {
                            closeModal();
                            window.location.href = '/login/pass';
                        }, 2000);
                    } else if (response.status === 404) {
                        errorMsg = 'Endpoint не найден. Проверьте URL.';
                    } else if (response.status === 500) {
                        errorMsg = 'Ошибка сервера. Попробуйте позже.';
                    } else if (result.message) {
                        errorMsg = result.message;
                    }

                    showMessage('Ошибка (' + response.status + '): ' + errorMsg, 'error');
                }
            })
            .catch(function(error) {
                console.error('Ошибка сети:', error);
                showMessage('Ошибка сети: ' + error.message, 'error');
            });
        });
    }

    // Поиск по таблице назначений
    var searchAssignmentsInput = document.getElementById('searchAssignments');
    var assignmentsTable = document.getElementById('assignmentsTable');
    var searchAssignmentsInfo = document.getElementById('searchAssignmentsInfo');

    if (searchAssignmentsInput && assignmentsTable) {
        searchAssignmentsInput.addEventListener('input', function() {
            filterTable(this.value, assignmentsTable, searchAssignmentsInfo);
        });
    }
});

// Закрытие модального окна по клавише Escape
document.addEventListener('keydown', function(e) {
    if (e.key === 'Escape') {
        closeModal();
    }
});