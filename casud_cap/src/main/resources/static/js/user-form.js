/**
 * скрипты для формы создания/редактирования пользователя
 */

document.addEventListener('DOMContentLoaded', function() {
    var userForm = document.getElementById('userForm');
    if (userForm) {
        userForm.addEventListener('submit', function(e) {
            e.preventDefault();

            var form = this;
            var url = form.action;
            var formData = new FormData(form);
            var methodInput = document.querySelector('input[name="_method"]');

            var userData = {
                username: formData.get('username'),
                fullName: formData.get('fullName'),
                email: formData.get('email'),
                role: formData.get('role'),
                department: formData.get('department')
            };

            // добавляем пароль, только если он был введён
            var password = formData.get('password');
            if (password && password.trim() !== '') {
                userData.password = password;
            }

            var method = 'POST';

            // для put запроса (редактирование)
            if (methodInput && methodInput.value === 'put') {
                method = 'PUT';
            }

            fetch(url, {
                method: method,
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify(userData)
            }).then(function(response) {
                if (response.ok) {
                    window.location.href = '/admin/users';
                } else {
                    alert('Ошибка при сохранении пользователя');
                }
            }).catch(function(error) {
                alert('Ошибка сети: ' + error);
            });
        });
    }
});