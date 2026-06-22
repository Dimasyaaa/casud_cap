/**
 * скрипты для управления пользователями
 * удаление пользователей и отображение сообщений
 */

function deleteUser(button) {
    var id = button.getAttribute('data-id');
    var name = button.getAttribute('data-name');

    if (confirm('Вы уверены, что хотите удалить пользователя "' + name + '"?')) {
        fetch('/api/admin/users/' + id, {
            method: 'DELETE',
            headers: {
                'Content-Type': 'application/json'
            }
        })
        .then(function(response) {
            if (response.status === 204) {
                showMessage('Пользователь успешно удален', 'success');
                setTimeout(function() {
                    window.location.reload();
                }, 1500);
            } else if (response.status === 404) {
                showMessage('Пользователь не найден', 'error');
            } else if (response.status === 400) {
                showMessage('Нельзя удалить главного администратора', 'error');
            } else {
                showMessage('Ошибка при удалении пользователя', 'error');
            }
        })
        .catch(function(error) {
            showMessage('Ошибка сети: ' + error, 'error');
        });
    }
}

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