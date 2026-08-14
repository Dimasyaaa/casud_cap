/**
 * Скрипты для страницы отчётов
 * - Управление фильтрами
 * - Выбор чекбоксов
 * - Фильтрация списков
 * - Двухуровневая фильтрация по СП и ВСП
 */

// ==================== УПРАВЛЕНИЕ ФИЛЬТРАМИ ====================

// Свернуть/развернуть блок фильтров
function toggleFilters() {
    var filtersContent = document.querySelector('.filters-content');
    var toggleIcon = document.getElementById('toggleIcon');

    if (filtersContent) {
        if (filtersContent.style.display === 'none') {
            filtersContent.style.display = 'block';
            if (toggleIcon) toggleIcon.textContent = '▼';
        } else {
            filtersContent.style.display = 'none';
            if (toggleIcon) toggleIcon.textContent = '▶';
        }
    }
}

// ==================== ДВУХУРОВНЕВАЯ ФИЛЬТРАЦИЯ ПОЛЬЗОВАТЕЛЕЙ ====================

// Фильтрация пользователей по СП и ВСП
function filterUsersByDepartmentAndSubDepartment() {
    var departmentSelect = document.getElementById('reportDepartmentFilter');
    var subDepartmentSelect = document.getElementById('reportSubDepartmentFilter');
    var usersList = document.getElementById('usersCheckboxList');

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
            item.style.display = '';
        } else {
            item.style.display = 'none';
        }
    });

    // Обновляем список ВСП в выпадающем списке
    updateReportSubDepartmentFilter(uniqueSubDepartments, selectedSubDepartment);
}

// Обновление списка ВСП в фильтре отчётов
function updateReportSubDepartmentFilter(uniqueSubDepartments, selectedValue) {
    var subDepartmentSelect = document.getElementById('reportSubDepartmentFilter');
    if (!subDepartmentSelect) return;

    var currentValue = selectedValue || subDepartmentSelect.value;

    // Очищаем список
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

    // Восстанавливаем выбранное значение
    var found = false;
    for (var i = 0; i < subDepartmentSelect.options.length; i++) {
        if (subDepartmentSelect.options[i].value === currentValue) {
            subDepartmentSelect.selectedIndex = i;
            found = true;
            break;
        }
    }

    if (!found) {
        subDepartmentSelect.selectedIndex = 0;
    }
}

// ==================== УПРАВЛЕНИЕ ЧЕКБОКСАМИ ====================

// Выбрать все чекбоксы указанного класса
function selectAllCheckboxes(checkboxClass) {
    var checkboxes = document.querySelectorAll('.' + checkboxClass);
    checkboxes.forEach(function(cb) {
        // Проверяем, что элемент видим (не скрыт фильтром)
        var item = cb.closest('.checkbox-item');
        if (item && item.style.display !== 'none') {
            cb.checked = true;
        }
    });

    // Обновляем счётчик
    var countId = getCountId(checkboxClass);
    if (countId) {
        updateSelectedCount(checkboxClass, countId);
    }
}

// Снять выбор со всех чекбоксов указанного класса
function deselectAllCheckboxes(checkboxClass) {
    var checkboxes = document.querySelectorAll('.' + checkboxClass);
    checkboxes.forEach(function(cb) {
        cb.checked = false;
    });

    // Обновляем счётчик
    var countId = getCountId(checkboxClass);
    if (countId) {
        updateSelectedCount(checkboxClass, countId);
    }
}

// Обновление счётчика выбранных элементов
function updateSelectedCount(checkboxClass, countId) {
    var checkboxes = document.querySelectorAll('.' + checkboxClass + ':checked');
    var countSpan = document.getElementById(countId);

    if (countSpan) {
        countSpan.textContent = 'Выбрано: ' + checkboxes.length;
    }
}

// Получение ID счётчика по классу чекбокса
function getCountId(checkboxClass) {
    switch(checkboxClass) {
        case 'docCheckbox': return 'docsSelectedCount';
        case 'userCheckbox': return 'usersSelectedCount';
        case 'deptCheckbox': return 'deptsSelectedCount';
        case 'subDeptCheckbox': return 'subDeptsSelectedCount';
        default: return null;
    }
}

// ==================== ФИЛЬТРАЦИЯ СПИСКОВ ====================

// Фильтрация списка чекбоксов по поисковому запросу
function filterCheckboxes(inputId, listId) {
    var input = document.getElementById(inputId);
    var list = document.getElementById(listId);

    if (!input || !list) return;

    var filter = input.value.toLowerCase();
    var items = list.querySelectorAll('.checkbox-item');

    items.forEach(function(item) {
        var label = item.querySelector('.checkbox-label');
        if (label) {
            var text = label.textContent.toLowerCase();
            if (text.indexOf(filter) > -1) {
                item.style.display = '';
            } else {
                item.style.display = 'none';
            }
        }
    });
}

// ==================== ИНИЦИАЛИЗАЦИЯ ====================

document.addEventListener('DOMContentLoaded', function() {
    // Инициализация счётчиков при загрузке страницы
    updateSelectedCount('docCheckbox', 'docsSelectedCount');
    updateSelectedCount('userCheckbox', 'usersSelectedCount');
    updateSelectedCount('deptCheckbox', 'deptsSelectedCount');
    updateSelectedCount('subDeptCheckbox', 'subDeptsSelectedCount');

    // Инициализация фильтра пользователей
    if (document.getElementById('reportDepartmentFilter')) {
        filterUsersByDepartmentAndSubDepartment();
    }

    // Добавление обработчиков для чекбоксов
    document.querySelectorAll('.docCheckbox').forEach(function(cb) {
        cb.addEventListener('change', function() {
            updateSelectedCount('docCheckbox', 'docsSelectedCount');
        });
    });

    document.querySelectorAll('.userCheckbox').forEach(function(cb) {
        cb.addEventListener('change', function() {
            updateSelectedCount('userCheckbox', 'usersSelectedCount');
        });
    });

    document.querySelectorAll('.deptCheckbox').forEach(function(cb) {
        cb.addEventListener('change', function() {
            updateSelectedCount('deptCheckbox', 'deptsSelectedCount');
        });
    });

    document.querySelectorAll('.subDeptCheckbox').forEach(function(cb) {
        cb.addEventListener('change', function() {
            updateSelectedCount('subDeptCheckbox', 'subDeptsSelectedCount');
        });
    });
});