// Spring Security sets the CSRF token as XSRF-TOKEN cookie (readable by JavaScript).
function csrfToken() {
  const match = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]*)/);
  return match ? decodeURIComponent(match[1]) : '';
}

// Plain form posts must send the token as _csrf field.
function sendCsrfTokenWith(form) {
  form.addEventListener('submit', function () {
    form.querySelector('input[name="_csrf"]').value = csrfToken();
  });
}
