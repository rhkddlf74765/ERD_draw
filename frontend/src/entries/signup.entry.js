import { fetchCurrentSession, signup } from '../services/authApi.js';

const existingSession = await fetchCurrentSession();
if (existingSession) {
  window.location.href = '/workspace/select';
}

const form = document.getElementById('signup-form');
const message = document.getElementById('signup-message');

form?.addEventListener('submit', async (event) => {
  event.preventDefault();
  setMessage('Creating your account.', false);

  try {
    const session = await signup({
      name: readInputValue('signup-name'),
      email: readInputValue('signup-email'),
      password: readInputValue('signup-password', false),
    });

    setMessage(`${session.name} account has been created. Redirecting to login.`, false);
    window.setTimeout(() => {
      window.location.href = '/login';
    }, 400);
  } catch (error) {
    setMessage(error.message || 'Sign up failed.', true);
  }
});

function readInputValue(id, trim = true) {
  const value = document.getElementById(id)?.value ?? '';
  return trim ? value.trim() : value;
}

function setMessage(text, isError) {
  if (!message) {
    return;
  }

  message.textContent = text;
  message.className = `auth-message visible${isError ? ' error' : ''}`;
}
