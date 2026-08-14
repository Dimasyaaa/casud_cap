/**
 * Универсальная система фильтров и сортировки для таблиц
 * Все действия через один треугольник
 * Устойчив к отсутствующим элементам в HTML
 */

var currentFilterColumn = '';
var currentFilterName = '';
var activeFilters = {};
var currentSort = { column: null, direction: null };

/**
 * Безопасное получение элемента
 */
function getEl(id) {
    return document.getElementById(id);
}

/**
 * Безопасная установка display
 */
function setDisplay(id, value) {
    var el = getEl(id);
    if (el) el.style.display = value;
}

/**
 * Показать меню колонки (сортировка + фильтр)
 */
function showColumnMenu(column, name) {
    currentFilterColumn = column;
    currentFilterName = name;

    var menu = getEl('filterMenu');
    var overlay = getEl('filterOverlay');
    var columnName = getEl('filterColumnName');
    var header = document.querySelector('th[data-column="' + column + '"]');

    if (!header || !menu) return;

    if (columnName) columnName.textContent = name;

    // Определяем тип фильтра
    var filterType = header.getAttribute('data-filter');

    // Скрываем все типы фильтров
    setDisplay('textFilterContent', 'none');
    setDisplay('selectFilterContent', 'none');

    var filterSection = getEl('filterSection');
    if (filterType === 'none') {
        if (filterSection) filterSection.style.display = 'none';
    } else {
        if (filterSection) filterSection.style.display = 'block';

        if (filterType === 'text') {
            setDisplay('textFilterContent', 'block');
            var input = getEl('textFilterInput');
            if (input) {
                input.value = activeFilters[column] || '';
                setTimeout(function() { input.focus(); }, 100);
            }
        } else if (filterType === 'select') {
            setDisplay('selectFilterContent', 'block');

            // Генерируем чекбоксы для текущей колонки
            generateSelectFilterOptions(column, name);
        }
    }

    // Позиционируем меню
    var rect = header.getBoundingClientRect();
    menu.style.position = 'fixed';
    menu.style.top = (rect.bottom + 5) + 'px';
    menu.style.left = Math.max(10, rect.left) + 'px';
    menu.style.display = 'block';
    if (overlay) overlay.style.display = 'block';
}

function hideFilterMenu() {
    setDisplay('filterMenu', 'none');
    setDisplay('filterOverlay', 'none');
}

// ==================== ГЕНЕРАЦИЯ ЧЕКБОКСОВ ДЛЯ SELECT ФИЛЬТРА ====================

function generateSelectFilterOptions(column, name) {
    var container = getEl('selectFilterOptions');
    if (!container) return;

    var options = [];
    var activeValues = activeFilters[column] || [];

    // Определяем список опций в зависимости от колонки
    if (column === 'department') {
        options = ['ЦАП'];
    } else if (column === 'subDepartment') {
        options = [
            'Отдел развития и эксплуатац произ систем',
            'Служба ремонта средств автоматизации',
            'Отдел экспл ПО автом-ых систем упр ТП',
            'Служба метрологии',
            'Дежурная служба промышленной автоматизац',
            'Служба эксплуатации',
            'Отдел технич средств производ систем',
            'Служба роботиз производ комплексов',
            'Участок монтажно-наладочных работ',
            'Отдел экспл ТС автом-ных систем упр ТП',
            'Отдел обеспечения производства',
            'Не указано'
        ];
    } else if (column === 'role') {
        options = ['Редактор', 'Пользователь'];
    } else {
        // Для других колонок - собираем уникальные значения из таблицы
        var rows = document.querySelectorAll('#usersTable tbody tr');
        var uniqueValues = new Set();
        var dataAttr = column.replace(/([A-Z])/g, '-$1').toLowerCase();
        rows.forEach(function(row) {
            var val = row.getAttribute('data-' + dataAttr);
            if (val && val.trim()) {
                uniqueValues.add(val.trim());
            }
        });
        options = Array.from(uniqueValues).sort();
    }

    // Строим HTML с чекбоксами
    var html = '';
    options.forEach(function(option) {
        var checked = activeValues.indexOf(option) !== -1 ? 'checked' : '';
        html += '<label class="filter-checkbox-item">';
        html += '  <input type="checkbox" value="' + option + '" class="selectFilterOption" ' + checked + '>';
        html += '  <span>' + option + '</span>';
        html += '</label>';
    });

    container.innerHTML = html;
}

// ==================== СОРТИРОВКА ====================

function applySort(direction) {
    if (direction === 'none') {
        currentSort = { column: null, direction: null };
    } else {
        currentSort = { column: currentFilterColumn, direction: direction };
    }

    applyAllFilters();
    updateIndicators();
    hideFilterMenu();
}

// ==================== ФИЛЬТРЫ ====================

function applyTextFilter() {
    var input = getEl('textFilterInput');
    if (!input) return;

    var value = input.value.trim();
    activeFilters[currentFilterColumn] = value;
    applyAllFilters();
    hideFilterMenu();
    updateIndicators();
}

function clearTextFilter() {
    var input = getEl('textFilterInput');
    if (input) input.value = '';

    delete activeFilters[currentFilterColumn];
    applyAllFilters();
    hideFilterMenu();
    updateIndicators();
}

function applySelectFilter() {
    var selected = [];
    document.querySelectorAll('.selectFilterOption:checked').forEach(function(opt) {
        selected.push(opt.value);
    });

    if (selected.length > 0) {
        activeFilters[currentFilterColumn] = selected;
    } else {
        delete activeFilters[currentFilterColumn];
    }

    applyAllFilters();
    hideFilterMenu();
    updateIndicators();
}

function clearSelectFilter() {
    document.querySelectorAll('.selectFilterOption').forEach(function(opt) {
        opt.checked = false;
    });
    delete activeFilters[currentFilterColumn];
    applyAllFilters();
    hideFilterMenu();
    updateIndicators();
}

// ==================== ПРИМЕНЕНИЕ ====================

function applyAllFilters() {
    var table = document.querySelector('table[id]');
    if (!table) return;

    var tbody = table.querySelector('tbody');
    if (!tbody) return;

    var rows = Array.from(tbody.querySelectorAll('tr'));
    var visibleRows = [];

    // Глобальный поиск
    var searchInput = document.querySelector('input[id^="search"]');
    var searchQuery = searchInput ? searchInput.value.toLowerCase() : '';

    rows.forEach(function(row) {
        var showRow = true;

        // Глобальный поиск
        if (searchQuery && row.textContent.toLowerCase().indexOf(searchQuery) === -1) {
            showRow = false;
        }

        // Применяем фильтры по колонкам
        for (var column in activeFilters) {
            if (!showRow) break;

            var dataAttr = column.replace(/([A-Z])/g, '-$1').toLowerCase();
            var value = row.getAttribute('data-' + dataAttr) || '';
            var filter = activeFilters[column];

            if (Array.isArray(filter)) {
                if (filter.length > 0 && filter.indexOf(value) === -1) {
                    showRow = false;
                }
            } else if (typeof filter === 'string') {
                if (filter && value.toLowerCase().indexOf(filter.toLowerCase()) === -1) {
                    showRow = false;
                }
            }
        }

        if (showRow) {
            visibleRows.push(row);
            row.classList.remove('hidden');
        } else {
            row.classList.add('hidden');
        }
    });

    // Сортировка
    if (currentSort.column && currentSort.direction) {
        var column = currentSort.column;
        var direction = currentSort.direction;
        var header = document.querySelector('th[data-column="' + column + '"]');
        var type = header ? header.getAttribute('data-type') : 'text';

        visibleRows.sort(function(a, b) {
            var dataAttr = column.replace(/([A-Z])/g, '-$1').toLowerCase();
            var valA = a.getAttribute('data-' + dataAttr) || '';
            var valB = b.getAttribute('data-' + dataAttr) || '';

            var result = 0;

            if (type === 'number') {
                result = parseFloat(valA) - parseFloat(valB);
            } else {
                result = valA.localeCompare(valB, 'ru', { sensitivity: 'base' });
            }

            return direction === 'asc' ? result : -result;
        });

        visibleRows.forEach(function(row) {
            tbody.appendChild(row);
        });
    }

    // Обновление счётчика
    var searchInfo = document.querySelector('.search-info');
    if (searchInfo) {
        var totalCount = rows.length;
        var visibleCount = visibleRows.length;
        var hasFilters = searchQuery || Object.keys(activeFilters).length > 0 || currentSort.column;

        if (hasFilters && visibleCount !== totalCount) {
            searchInfo.textContent = 'Найдено: ' + visibleCount + ' из ' + totalCount;
            searchInfo.classList.add('show');
        } else {
            searchInfo.classList.remove('show');
        }
    }
}

function updateIndicators() {
    document.querySelectorAll('th.sortable').forEach(function(th) {
        var column = th.getAttribute('data-column');
        var icon = th.querySelector('.filter-icon');

        th.classList.remove('sort-asc', 'sort-desc', 'filter-active');

        if (currentSort.column === column) {
            if (currentSort.direction === 'asc') {
                th.classList.add('sort-asc');
                if (icon) icon.textContent = '▲';
            } else if (currentSort.direction === 'desc') {
                th.classList.add('sort-desc');
                if (icon) icon.textContent = '▼';
            }
        } else if (activeFilters[column]) {
            th.classList.add('filter-active');
            if (icon) icon.textContent = '▼';
        } else {
            if (icon) icon.textContent = '▼';
        }
    });
}

function resetAllFilters() {
    activeFilters = {};
    currentSort = { column: null, direction: null };
    applyAllFilters();
    updateIndicators();
}