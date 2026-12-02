import { bindExampleButton } from '../views/tutorial/exampleButton.js';

// 튜토리얼 화면은 공개이므로 들어올 때 세션을 확인하지 않는다. 로그인은 예제 버튼을 누를 때만 확인한다
const message = document.getElementById('tutorial-example-message');

bindExampleButton(document.getElementById('tutorial-example-btn'), (text, isError) => {
  if (!message) {
    return;
  }

  message.textContent = text;
  message.className = `auth-message visible${isError ? ' error' : ''}`;
});
