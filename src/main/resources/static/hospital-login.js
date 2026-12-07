const loginMessage = document.getElementById('loginMessage');
const loginButton = document.getElementById('loginButton');
const csrfTokenInput = document.getElementById('csrfToken');
const query = new URLSearchParams(window.location.search);

if (query.has('error')) {
    loginMessage.textContent = 'Sign-in failed. Check your username and password and try again.';
    loginMessage.classList.add('is-error');
} else if (query.has('logout')) {
    loginMessage.textContent = 'You have been signed out.';
}

fetch('/api/csrf')
    .then((response) => {
        if (!response.ok) throw new Error('Could not prepare a secure sign-in. Please refresh and try again.');
        return response.json();
    })
    .then((csrf) => {
        csrfTokenInput.value = csrf.token;
        loginButton.disabled = false;
    })
    .catch((error) => {
        loginMessage.textContent = error.message;
        loginMessage.classList.add('is-error');
    });
