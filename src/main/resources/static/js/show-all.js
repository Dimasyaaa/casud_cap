function toggleShowAll() {
    const checkbox = document.getElementById('showAllCheckbox');
    const url = new URL(window.location.href);
    if (checkbox.checked) {
        url.searchParams.set('showAll', 'true');
    } else {
        url.searchParams.delete('showAll');
    }
    window.location.href = url.toString();
}