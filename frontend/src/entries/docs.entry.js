import { initDocsToc } from '../views/docs/docsToc.js';
import { showSignedInHeader } from '../views/siteHeader.js';

// 목차는 세션 확인을 기다리지 않고 바로 동작해야 한다
initDocsToc(document, window);
await showSignedInHeader();
