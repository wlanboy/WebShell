document.addEventListener('DOMContentLoaded', function () {
  const params = new URLSearchParams(window.location.search);
  for (const name of ['error', 'locked', 'logout']) {
    if (params.has(name)) {
      document.getElementById(name + '-box').hidden = false;
    }
  }
  sendCsrfTokenWith(document.getElementById('login-form'));
});
