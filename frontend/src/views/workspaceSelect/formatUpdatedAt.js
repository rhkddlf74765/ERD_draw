/**
 * 작업 공간 목록의 "Updated" 시각을 영어 표기로 만든다. 예: "Dec 6, 2026, 1:39 PM".
 * 화면이 영어이므로 브라우저 언어와 관계없이 en-US 형식을 쓰고, 시간대는 브라우저 것을 따른다.
 *
 * @param {string|number|Date|null|undefined} value 서버가 준 수정 시각
 * @returns {string} 표시할 문자열. 값이 없으면 "-", 날짜로 읽을 수 없으면 받은 값을 그대로 돌려준다
 */
export function formatUpdatedAt(value) {
  if (!value) {
    return '-';
  }

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return String(value);
  }

  return new Intl.DateTimeFormat('en-US', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(date);
}
