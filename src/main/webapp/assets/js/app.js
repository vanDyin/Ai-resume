const resumeFile = document.getElementById("resume-file");
const fileName = document.getElementById("file-name");
const vacancyText = document.getElementById("vacancy-text");
const charCount = document.getElementById("char-count");
const uploadButton = document.getElementById("upload-button");
const analyzeButton = document.getElementById("analyze-button");
const analysisContent = document.getElementById("analysis-content");
const adaptationPanel = document.getElementById("adaptation-panel");
const adaptedResume = document.getElementById("adapted-resume");
const adaptationMessage = document.getElementById("adaptation-message");
const unverifiedPanel = document.getElementById("unverified-panel");
const unverifiedTerms = document.getElementById("unverified-terms");
const factsConfirmed = document.getElementById("facts-confirmed");
const approveButton = document.getElementById("approve-button");
const interviewButton = document.getElementById("interview-button");
const interviewResult = document.getElementById("interview-result");
let currentAnalysisId = 0;
let adaptationReady = false;
let versionSaved = false;
let analyzedVacancy = "";

adaptedResume.addEventListener("input", () => {
    factsConfirmed.checked = false;
    approveButton.disabled = true;
});

factsConfirmed.addEventListener("change", () => {
    approveButton.disabled = !adaptationReady || !factsConfirmed.checked || versionSaved;
});

resumeFile.addEventListener("change", () => {
    const hasFile = resumeFile.files.length > 0;
    fileName.textContent = hasFile ? resumeFile.files[0].name : "Выберите файл резюме";
    uploadButton.disabled = !hasFile;
});

vacancyText.addEventListener("input", () => {
    const count = vacancyText.value.length;
    charCount.textContent = `${count} ${count === 1 ? "символ" : "символов"}`;
    if (analyzedVacancy && vacancyText.value.trim() !== analyzedVacancy) {
        analyzedVacancy = "";
        currentAnalysisId = 0;
        showMessage("Текст вакансии изменился. Выполните анализ ещё раз.", "error");
        adaptationPanel.hidden = true;
        adaptationReady = false;
        factsConfirmed.checked = false;
        approveButton.disabled = true;
    }
});

analyzeButton.addEventListener("click", async () => {
    const text = vacancyText.value.trim();
    if (!text) {
        showMessage("Вставьте текст вакансии.", "error");
        vacancyText.focus();
        return;
    }

    analyzeButton.disabled = true;
    analyzeButton.firstChild.textContent = "Анализируем… ";
    showMessage("Локальная модель сопоставляет требования с резюме…", "loading");
    try {
        const response = await fetch(`${window.APP_CONTEXT}/api/analyze`, {
            method: "POST",
            headers: { "Content-Type": "application/json; charset=UTF-8" },
            body: JSON.stringify({ vacancyText: text })
        });
        const data = await response.json();
        if (!response.ok) throw new Error(data.error || "Не удалось проанализировать вакансию.");
        if (vacancyText.value.trim() !== text) {
            showMessage("Текст вакансии изменился. Выполните анализ ещё раз.", "error");
            return;
        }
        analyzedVacancy = text;
        renderAnalysis(data);
    } catch (error) {
        showMessage(error.message || "Не удалось связаться с сервером.", "error");
    } finally {
        analyzeButton.disabled = false;
        analyzeButton.firstChild.textContent = "Анализировать вакансию ";
    }
});

approveButton.addEventListener("click", async () => {
    approveButton.disabled = true;
    adaptationMessage.textContent = "Сохраняем отдельную подтверждённую версию…";
    try {
        const response = await fetch(`${window.APP_CONTEXT}/api/approve`, {
            method: "POST",
            headers: { "Content-Type": "application/json; charset=UTF-8" },
            body: JSON.stringify({ analysisId: currentAnalysisId, content: adaptedResume.value, factsConfirmed: factsConfirmed.checked })
        });
        const data = await response.json();
        if (!response.ok) throw new Error(data.error || "Не удалось сохранить версию.");
        adaptationMessage.textContent = `Сохранена отдельная версия №${data.versionNumber}. Базовое резюме не изменено.`;
        versionSaved = true;
        factsConfirmed.disabled = true;
    } catch (error) {
        adaptationMessage.textContent = error.message || "Не удалось связаться с сервером.";
        approveButton.disabled = !adaptationReady || !factsConfirmed.checked || versionSaved;
    }
});

interviewButton.addEventListener("click", async () => {
    interviewButton.disabled = true;
    interviewResult.textContent = "Локальная модель готовит вопросы…";
    try {
        const response = await fetch(`${window.APP_CONTEXT}/api/interview`, {
            method: "POST",
            headers: { "Content-Type": "application/json; charset=UTF-8" },
            body: JSON.stringify({ analysisId: currentAnalysisId, vacancyText: vacancyText.value.trim() })
        });
        const data = await response.json();
        if (!response.ok) throw new Error(data.error || "Не удалось подготовить вопросы.");
        currentAnalysisId = data.analysisId;
        renderInterview(data.questions);
    } catch (error) {
        interviewResult.textContent = error.message || "Не удалось связаться с сервером.";
    } finally {
        interviewButton.disabled = false;
    }
});

function showMessage(message, type) {
    analysisContent.replaceChildren();
    const paragraph = document.createElement("p");
    paragraph.className = `analysis-${type}`;
    paragraph.textContent = message;
    analysisContent.append(paragraph);
}

function renderAnalysis(data) {
    currentAnalysisId = data.id;
    analysisContent.replaceChildren();
    const title = document.createElement("h2");
    title.textContent = `Совпадение: ${data.matchPercent}%`;
    const summary = document.createElement("p");
    summary.textContent = data.summary;
    const list = document.createElement("ul");
    list.className = "requirement-list";
    const hint = document.createElement("p");
    hint.textContent = "Снимите отметки с требований, которыми вы не владеете. Нажимая кнопку адаптации, вы подтверждаете оставленные отметки.";
    const selectAll = document.createElement("button");
    selectAll.className = "secondary-button";
    selectAll.type = "button";
    selectAll.textContent = "Выбрать все";
    selectAll.addEventListener("click", () => {
        const changed = Boolean(list.querySelector('input[type="checkbox"]:not(:checked)'));
        list.querySelectorAll('input[type="checkbox"]').forEach((checkbox) => { checkbox.checked = true; });
        if (changed) invalidateAdaptation();
    });

    data.requirements.forEach((requirement) => {
        const item = document.createElement("li");
        item.className = requirement.confirmed ? "requirement found" : "requirement missing";
        const label = document.createElement("strong");
        label.textContent = requirement.text;
        const checkboxLabel = document.createElement("label");
        const checkbox = document.createElement("input");
        checkbox.type = "checkbox";
        checkbox.checked = true;
        checkbox.value = requirement.text;
        checkbox.setAttribute("aria-label", `Подтверждаю: ${requirement.text}`);
        checkbox.addEventListener("change", invalidateAdaptation);
        checkboxLabel.append(checkbox, document.createTextNode(" Знаю / соответствует мне"));
        const status = document.createElement("span");
        status.textContent = requirement.confirmed ? "Буквально найдено в резюме" : "Не найдено дословно — проверьте";
        item.append(label, status, checkboxLabel);
        if (requirement.evidence) {
            const evidence = document.createElement("small");
            evidence.textContent = `Фрагмент резюме: «${requirement.evidence}»`;
            item.append(evidence);
        }
        list.append(item);
    });

    const adaptButton = document.createElement("button");
    adaptButton.className = "secondary-button";
    adaptButton.type = "button";
    adaptButton.textContent = "Предложить адаптацию резюме";
    adaptButton.addEventListener("click", requestAdaptation);
    analysisContent.append(title, summary);
    if (data.mentionedTerms && data.mentionedTerms.length) {
        const mentioned = document.createElement("p");
        mentioned.textContent = `Также в вакансии и резюме упоминаются: ${data.mentionedTerms.join(", ")}. Эти названия не подтверждают уровень или опыт и не меняют процент.`;
        analysisContent.append(mentioned);
    }
    analysisContent.append(hint, selectAll, list, adaptButton);
    adaptationPanel.hidden = true;
    adaptedResume.readOnly = true;
    adaptationReady = false;
    versionSaved = false;
    factsConfirmed.checked = false;
    factsConfirmed.disabled = true;
    unverifiedPanel.hidden = true;
    approveButton.disabled = true;
}

async function requestAdaptation() {
    if (!analyzedVacancy || vacancyText.value.trim() !== analyzedVacancy) {
        showMessage("Сначала выполните анализ актуального текста вакансии.", "error");
        return;
    }
    const selectedRequirements = Array.from(analysisContent.querySelectorAll('.requirement-list input:checked'),
        (checkbox) => checkbox.value);
    const requestVacancy = analyzedVacancy;
    adaptationPanel.hidden = false;
    adaptedResume.value = "";
    adaptationReady = false;
    versionSaved = false;
    factsConfirmed.checked = false;
    factsConfirmed.disabled = true;
    unverifiedPanel.hidden = true;
    unverifiedTerms.replaceChildren();
    approveButton.disabled = true;
    adaptationMessage.textContent = "Локальная модель готовит вариант…";
    try {
        const response = await fetch(`${window.APP_CONTEXT}/api/adapt`, {
            method: "POST",
            headers: { "Content-Type": "application/json; charset=UTF-8" },
            body: JSON.stringify({ vacancyText: analyzedVacancy, selectedRequirements })
        });
        const data = await response.json();
        if (!response.ok) throw new Error(data.error || "Не удалось подготовить вариант резюме.");
        const currentSelection = Array.from(analysisContent.querySelectorAll('.requirement-list input:checked'),
            (checkbox) => checkbox.value);
        if (analyzedVacancy !== requestVacancy || JSON.stringify(currentSelection) !== JSON.stringify(selectedRequirements)) {
            adaptationMessage.textContent = "Выбор или вакансия изменились. Запросите адаптацию ещё раз.";
            return;
        }
        adaptedResume.value = data.adaptedText;
        adaptedResume.readOnly = false;
        adaptationReady = true;
        versionSaved = false;
        unverifiedTerms.replaceChildren();
        (data.unverifiedTerms || []).forEach((term) => {
            const item = document.createElement("li");
            item.textContent = term;
            unverifiedTerms.append(item);
        });
        unverifiedPanel.hidden = unverifiedTerms.children.length === 0;
        factsConfirmed.checked = false;
        factsConfirmed.disabled = false;
        approveButton.disabled = true;
        const reviewMessage = unverifiedTerms.children.length
            ? "Проверьте выбранные требования, не найденные в исходнике, и все правки. Список не является полной проверкой достоверности."
            : "Проверьте весь итоговый текст. Исходное резюме не изменено.";
        adaptationMessage.textContent = data.warning ? `${data.warning} ${reviewMessage}` : reviewMessage;
    } catch (error) {
        adaptationMessage.textContent = error.message || "Не удалось связаться с сервером.";
    }
}

function invalidateAdaptation() {
    adaptationReady = false;
    factsConfirmed.checked = false;
    factsConfirmed.disabled = true;
    approveButton.disabled = true;
    if (!adaptationPanel.hidden) adaptationMessage.textContent = "Выбор изменился. Запросите адаптацию ещё раз.";
}

function renderInterview(questions) {
    interviewResult.replaceChildren();
    const list = document.createElement("ol");
    list.className = "interview-questions";
    questions.forEach((question) => {
        const item = document.createElement("li");
        item.textContent = question;
        list.append(item);
    });
    interviewResult.append(list);
}
