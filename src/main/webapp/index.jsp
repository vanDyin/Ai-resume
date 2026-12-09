<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Резюме — AI-помощник</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css?v=8">
</head>
<body>
<main class="page">
    <header class="topbar">
        <a class="brand" href="${pageContext.request.contextPath}/resume">резюме<span>+</span></a>
        <span class="local-badge">● Локальная обработка</span>
    </header>

    <section class="intro">
        <p class="eyebrow">AI-ПОМОЩНИК ДЛЯ ПОИСКА РАБОТЫ</p>
        <h1>Покажите свой опыт<br>с нужной стороны</h1>
        <p class="lead">Сопоставьте резюме с вакансией и подготовьте версию, которую вы сами проверите.</p>
    </section>

    <section class="workspace" aria-label="Подготовка резюме">
        <div class="panel">
            <div class="panel-heading">
                <span class="step">01</span>
                <div><h2>Ваше резюме</h2><p>Загрузите файл, чтобы начать работу</p></div>
            </div>
            <form id="resume-form" class="resume-form" method="post" action="${pageContext.request.contextPath}/resume" enctype="multipart/form-data">
                <label class="upload" for="resume-file">
                    <span class="upload-icon">↑</span>
                    <strong id="file-name">Выберите файл резюме</strong>
                    <span>PDF, DOCX или TXT · до 10 МБ</span>
                    <input id="resume-file" name="resume-file" type="file" accept=".pdf,.docx,.txt,application/pdf">
                </label>
                <button id="upload-button" class="secondary-button" type="submit" disabled>Загрузить и сохранить</button>
            </form>
            <p class="privacy">Файл обрабатывается локально и не отправляется в облако.</p>
            <c:if test="${not empty message}"><p class="message success"><c:out value="${message}"/></p></c:if>
            <c:if test="${not empty error}"><p class="message error"><c:out value="${error}"/></p></c:if>
            <c:if test="${not empty resume}">
                <div class="saved-resume">
                    <strong>Сохранено: <c:out value="${resume.fileName}"/></strong>
                    <details><summary>Посмотреть извлечённый текст</summary><pre><c:out value="${resume.content}"/></pre></details>
                </div>
            </c:if>
        </div>

        <div class="panel">
            <div class="panel-heading">
                <span class="step">02</span>
                <div><h2>Текст вакансии</h2><p>Необязательно, но поможет точнее адаптировать резюме</p></div>
            </div>
            <textarea id="vacancy-text" rows="7" placeholder="Вставьте описание вакансии сюда"></textarea>
            <div class="field-footer"><span>Без вакансии доступны вопросы по резюме; для адаптации нужен анализ вакансии.</span><span id="char-count">0 символов</span></div>
        </div>
    </section>

    <button id="analyze-button" class="primary-button" type="button" data-has-resume="${not empty resume}" ${empty resume ? 'disabled' : ''}>Анализировать вакансию <span>→</span></button>

    <section id="analysis-result" class="result-placeholder" aria-live="polite">
        <div class="result-mark">✳</div>
        <div id="analysis-content"><h2>Здесь появится результат анализа</h2>
            <p>Укажите вакансию и проверьте, какие требования подтверждаются фактами из вашего резюме.</p>
        </div>
    </section>
    <section id="adaptation-panel" class="adaptation-panel" hidden>
        <h2>Проверьте адаптацию</h2>
        <p>Это предложение локальной модели. Сверьте каждый факт с исходным резюме.</p>
        <div class="comparison">
            <label>Исходное резюме<textarea id="original-resume" rows="12" readonly><c:out value="${resume.content}"/></textarea></label>
            <label>Предложенный вариант<textarea id="adapted-resume" rows="12" readonly></textarea></label>
        </div>
        <div id="unverified-panel" class="unverified-panel" hidden>
            <strong>Выбранные требования, не подтверждённые исходным резюме:</strong>
            <ul id="unverified-terms"></ul>
            <p>Проверьте, как эти требования отражены в черновике. Также проверьте остальные правки: список не охватывает все возможные ошибки модели.</p>
        </div>
        <p id="adaptation-message" aria-live="polite"></p>
        <label class="fact-confirmation"><input id="facts-confirmed" type="checkbox" disabled> Я проверил итоговый текст и подтверждаю, что оставленные в нём сведения соответствуют действительности.</label>
        <button id="approve-button" class="primary-button" type="button" disabled>Подтвердить и сохранить отдельную версию</button>
    </section>
    <c:if test="${not empty versions}">
        <section class="panel saved-versions">
            <h2>Сохранённые версии резюме</h2>
            <p>Подтверждённые версии текущего базового резюме.</p>
            <c:forEach items="${versions}" var="version">
                <details>
                    <summary>Версия №<c:out value="${version.versionNumber}"/> · <c:out value="${version.approvedAt}"/></summary>
                    <pre><c:out value="${version.content}"/></pre>
                </details>
            </c:forEach>
        </section>
    </c:if>
    <c:if test="${not empty savedAnalysis}">
        <section class="panel saved-analysis">
            <h2>Последний сохранённый анализ</h2>
            <p><c:out value="${savedAnalysis.createdAt}"/> · Совпадение с исходным резюме: <c:out value="${savedAnalysis.matchPercent}"/>%</p>
            <p><c:out value="${savedAnalysis.summary}"/></p>
            <details><summary>Посмотреть вакансию</summary><pre><c:out value="${savedAnalysis.vacancyText}"/></pre></details>
            <details><summary>Посмотреть требования</summary>
                <p>Показаны сохранённые результаты. Новые анализы учитывают только буквальные совпадения полных требований.</p>
                <ul>
                    <c:forEach items="${savedAnalysis.requirements}" var="requirement">
                        <li><c:out value="${requirement.text}"/> — ${requirement.confirmed ? 'указано в резюме' : 'не подтверждено по резюме'}
                            <c:if test="${not empty requirement.evidence}">: <c:out value="${requirement.evidence}"/></c:if>
                        </li>
                    </c:forEach>
                </ul>
            </details>
        </section>
    </c:if>
    <c:if test="${not empty savedQuestions}">
        <section class="panel saved-questions">
            <h2>Последние сохранённые вопросы</h2>
            <c:choose>
                <c:when test="${not empty savedQuestions.vacancyText}">
                    <details><summary>Вакансия, связанная с записью вопросов</summary><pre><c:out value="${savedQuestions.vacancyText}"/></pre></details>
                </c:when>
                <c:otherwise><p>Запись вопросов не связана с сохранённой вакансией.</p></c:otherwise>
            </c:choose>
            <ol><c:forEach items="${savedQuestions.questions}" var="question"><li><c:out value="${question}"/></li></c:forEach></ol>
        </section>
    </c:if>
    <section class="interview-panel">
        <h2>Подготовка к собеседованию</h2>
        <p>Получите пять возможных вопросов по резюме и вакансии.</p>
        <button id="interview-button" class="secondary-button" type="button" ${empty resume ? 'disabled' : ''}>Составить 5 вопросов</button>
        <div id="interview-result" aria-live="polite"></div>
    </section>
    <footer>Вы выбираете требования и проверяете итоговый текст. Подтверждайте только достоверные сведения.</footer>
</main>
<script>window.APP_CONTEXT = "${pageContext.request.contextPath}";</script>
<script src="${pageContext.request.contextPath}/assets/js/app.js?v=11"></script>
</body>
</html>
