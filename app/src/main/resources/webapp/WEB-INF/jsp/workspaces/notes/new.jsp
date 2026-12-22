<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c"   uri="jakarta.tags.core" %>
<%@ taglib prefix="fn"  uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ page import="todoapp.web.note.PriorityMapper" %>
<%@ page import="todoapp.web.note.StatusMapper" %>
<fmt:setBundle basename="MessagesBundle"/>
<!DOCTYPE html>
<html lang="${pageContext.request.locale.language}">
<head>
    <meta charset="UTF-8">
    <title><fmt:message key="note.new.title"/> -- ${workspace.workspaceName.value()}</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/workspaces/notes/new.css">
	<script src="${pageContext.request.contextPath}/js/local-datetime.js" defer></script>
</head>
<body class="page note-form-page">
    <main class="card note-form">
        <h1><fmt:message key="note.new.title"/></h1>

        <c:if test="${not empty errors}">
            <ul class="form-errors" role="alert">
                <c:forEach var="error" items="${errors}">
                    <li><c:out value="${error}"/></li>
                </c:forEach>
            </ul>
        </c:if>

        <form method="post" class="note-form__fields">
            <div class="field">
                <label for="title"><fmt:message key="note.field.title"/></label>
                <input type="text" id="title" name="title"
                       value="${fn:escapeXml(param.title)}" required maxlength="200">
            </div>

            <div class="field">
                <label for="body"><fmt:message key="note.field.body"/></label>
                <textarea id="body" name="body" rows="8" required>${fn:escapeXml(param.body)}</textarea>
            </div>

            <div class="field">
                <label for="description"><fmt:message key="note.new.field.description"/></label>
                <input type="text" id="description" name="description"
                       value="${fn:escapeXml(param.description)}">
            </div>

            <div class="field">
                <label for="deadline"><fmt:message key="note.field.deadline"/></label>
                <input type="datetime-local" id="deadline" name="deadline"
                       value="${fn:escapeXml(param.deadline)}">
                <input type="hidden" id="timeZone" name="timeZone">
            </div>

            <div class="field">
                <label for="priority"><fmt:message key="note.field.priority"/></label>
                <select id="priority" name="priority">
                    <c:forEach var="p" items="${priorities}">
                        <option value="${p}" ${param.priority == p ? 'selected' : ''}>
                            <fmt:message key="${PriorityMapper.toBundleKeyValue(p)}"/>
                        </option>
                    </c:forEach>
                </select>
            </div>

            <div class="field">
                <label for="status"><fmt:message key="note.field.status"/></label>
                <select id="status" name="status">
                    <c:forEach var="s" items="${statuses}">
                        <option value="${s}" ${param.status == s ? 'selected' : ''}>
                            <fmt:message key="${StatusMapper.toBundleKeyValue(s)}"/>
                        </option>
                    </c:forEach>
                </select>
            </div>

            <div class="note-form__actions">
                <button class="button" type="submit">
                    <fmt:message key="note.new.submit"/>
                </button>
                <a class="note-form__cancel"
                   href="${pageContext.request.contextPath}/workspaces/${ownerId}/${fn:escapeXml(workspaceName)}/notes">
                    <fmt:message key="note.new.cancel"/>
                </a>
            </div>
        </form>
    </main>
</body>
</html>
