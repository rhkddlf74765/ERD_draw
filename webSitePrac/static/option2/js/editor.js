export function initEditor({
                               rootEl,
                               onSubmitLine,    // (ctx) => Promise
                               onDeleteLine,    // (ctx) => Promise
                           }) {
    rootEl.innerHTML = "";

    // 첫 줄(0) 생성
    addLine({
        rootEl,
        lineNum: 0,
        placeholder: "Entity 또는 Relation 입력 (Tab으로 속성 입력)",
        autofocus: true,
    });

    function addLine({ rootEl, lineNum, placeholder, autofocus }) {
        const item = document.createElement("div");
        item.className = "line-item";
        item.id = `item-${lineNum}`;

        item.innerHTML = `
      <div class="line-wrapper">
        <div class="line-number">${lineNum}</div>
        <input type="text"
               class="input-field"
               id="input-${lineNum}"
               ${placeholder ? `placeholder="${escapeAttr(placeholder)}"` : ""}
        />
        <button class="delete-line-btn" title="삭제" aria-label="delete">×</button>
      </div>
      <div id="res-${lineNum}" class="response-msg"></div>
    `;

        rootEl.appendChild(item);

        const inputEl = item.querySelector(`#input-${lineNum}`);
        const delBtn = item.querySelector(".delete-line-btn");

        inputEl.addEventListener("keydown", (ev) => handleKeyDown(ev, lineNum));
        delBtn.addEventListener("click", () => handleDelete(lineNum));

        if (autofocus) inputEl.focus();
    }

    function handleKeyDown(event, lineNum) {
        const inputEl = document.getElementById(`input-${lineNum}`);
        if (!inputEl) return;

        if (event.key === "Tab") {
            event.preventDefault();
            const isIndented = inputEl.classList.contains("indent-1");

            if (event.shiftKey) {
                if (isIndented) inputEl.classList.remove("indent-1");
            } else {
                if (!isIndented) inputEl.classList.add("indent-1");
            }
            return;
        }

        if (event.key === "Enter") {
            event.preventDefault();
            const content = inputEl.value.trim();
            if (!content) return;

            onSubmitLine?.({
                lineNum,
                content,
                inputEl,
                setLineResult: (ok, msg) => setLineResult(lineNum, ok, msg),
                proceed: () => proceedToNextLine(lineNum),
            });
        }
    }

    function handleDelete(lineNum) {
        const inputEl = document.getElementById(`input-${lineNum}`);
        if (!inputEl) return;

        onDeleteLine?.({
            lineNum,
            inputEl,
            setLineResult: (ok, msg) => setLineResult(lineNum, ok, msg),
            clearLine: () => clearLine(lineNum),
        });
    }

    function proceedToNextLine(currentLine) {
        const nextLine = currentLine + 1;

        const nextInput = document.getElementById(`input-${nextLine}`);
        if (nextInput) {
            nextInput.focus();
            return;
        }

        addLine({
            rootEl,
            lineNum: nextLine,
            placeholder: "",
            autofocus: true,
        });
    }

    function clearLine(lineNum) {
        const inputEl = document.getElementById(`input-${lineNum}`);
        if (inputEl) inputEl.value = "";
    }

    function setLineResult(lineNum, ok, message) {
        const resView = document.getElementById(`res-${lineNum}`);
        if (!resView) return;

        resView.style.display = "block";
        resView.className = "response-msg";
        resView.textContent = message ?? "";

        if (ok === true) resView.className = "response-msg status-success";
        if (ok === false) resView.className = "response-msg status-error";
    }

    function escapeAttr(s) {
        return String(s ?? "")
            .replaceAll("&", "&amp;")
            .replaceAll('"', "&quot;")
            .replaceAll("<", "&lt;")
            .replaceAll(">", "&gt;");
    }
}
