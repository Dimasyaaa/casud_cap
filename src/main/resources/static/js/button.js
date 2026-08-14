document.querySelectorAll('a[href^="#"]').forEach(anchor => {
    anchor.addEventListener('click', function (e) {
        const href = this.getAttribute('href');
        const target = document.querySelector(href);
        if (target) {
            e.preventDefault();
            const offset = target.offsetTop - 20;
            window.scrollTo({ top: offset, behavior: 'smooth' });
        }
    });
});