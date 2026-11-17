import { fetchCurrentSession } from '../services/authApi.js';

const actions = document.getElementById('landing-actions');
const loginLink = document.getElementById('landing-login-link');
const signupLink = document.getElementById('landing-signup-link');
const session = await fetchCurrentSession();

if (session && actions && loginLink && signupLink) {
  loginLink.textContent = 'Select workspace';
  loginLink.setAttribute('href', '/workspace/select');
  signupLink.remove();
}
