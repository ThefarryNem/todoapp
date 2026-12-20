<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c"   uri="jakarta.tags.core" %>
<%@ taglib prefix="fn"  uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ page import="todoapp.web.note.PriorityMapper" %>
<%@ page import="todoapp.web.note.StatusMapper" %>
<fmt:setBundle basename="MessagesBundle"/>
<c:set var="isConflict" value="${not empty currentNote}"/>
<!DOCTYPE html>
<html lang="${pageContext.request.locale.language}">
<head>
    <meta charset="UTF-8">
    <title><fmt:message key="note.edit.title"/> #<c:out value="${noteNumber}"/></title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<h1><fmt:message key="note.edit.title"/> #<c:out value="${noteNumber}"/></h1>

<c:if test="${not empty errors}">
    <ul role="alert">
        <c:forEach var="error" items="${errors}">
            <li><c:out value="${error}"/></li>
        </c:forEach>
    </ul>
</c:if>

<div class="${isConflict ? 'conflict-grid' : ''}">
    <form method="post"
          action="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/notes/${noteNumber}/edit"
          class="${isConflict ? 'conflict-left' : ''}">
        <input type="hidden" name="expectedLastUpdatedAt" value="${fn:escapeXml(form.expectedLastUpdatedAt)}">
        <div>
            <label for="title"><fmt:message key="note.field.title"/></label>
            <input type="text" id="title" name="title"
                   value="${fn:escapeXml(form.title)}" required maxlength="200">
        </div>
        <div>
            <label for="body"><fmt:message key="note.field.body"/></label>
            <textarea id="body" name="body" rows="8" required>${fn:escapeXml(form.body)}</textarea>
        </div>
        <div>
            <label for="description"><fmt:message key="note.field.description"/></label>
            <input type="text" id="description" name="description"
                   value="${fn:escapeXml(form.description)}">
        </div>
		<div>
            <label for="deadline"><fmt:message key="note.field.deadline"/></label>
            <input type="datetime-local" id="deadline" name="deadline"
				value="${fn:escapeXml(form.deadline)}"
				data-iso="${fn:escapeXml(form.deadlineIso)}">
			<input type="hidden" id="timeZone" name="timeZone">
		</div>
        <div>
            <label for="priority"><fmt:message key="note.field.priority"/></label>
            <select id="priority" name="priority">
                <c:forEach var="p" items="${priorities}">
                    <option value="${p}" ${form.priority == p ? 'selected' : ''}>
                        <fmt:message key="${PriorityMapper.toBundleKeyValue(p)}"/>
                    </option>
                </c:forEach>
            </select>
        </div>
        <div>
            <label for="status"><fmt:message key="note.field.status"/></label>
            <select id="status" name="status">
                <c:forEach var="s" items="${statuses}">
                    <option value="${s}" ${form.status == s ? 'selected' : ''}>
                        <fmt:message key="${StatusMapper.toBundleKeyValue(s)}"/>
                    </option>
                </c:forEach>
            </select>
        </div>
        <button type="submit"><fmt:message key="note.edit.save"/></button>
    </form>

    <c:if test="${isConflict}">
        <div class="conflict-right">
            <h2><fmt:message key="note.edit.currentVersion"/></h2>
            <p><strong><fmt:message key="note.field.title"/>:</strong>
                <c:out value="${currentNote.title}"/></p>
            <p><strong><fmt:message key="note.field.priority"/>:</strong>
                <fmt:message key="${PriorityMapper.toBundleKeyValue(currentNote.priority)}"/></p>
            <p><strong><fmt:message key="note.field.status"/>:</strong>
                <fmt:message key="${StatusMapper.toBundleKeyValue(currentNote.status)}"/></p>
            <c:if test="${not empty currentNote.description}">
                <p><strong><fmt:message key="note.field.description"/>:</strong>
                    <c:out value="${currentNote.description}"/></p>
            </c:if>
            <c:if test="${not empty currentNoteDeadlineIso}">
                <p><strong><fmt:message key="note.field.deadline"/>:</strong>
                    <c:out value="${currentNoteDeadlineIso}"/></p>
            </c:if>
            <h3><fmt:message key="note.field.body"/></h3>
            <pre><c:out value="${currentNote.body}"/></pre>
        </div>
    </c:if>
</div>

<p>
    <c:choose>
        <c:when test="${isConflict}">
            <a href="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/notes/${noteNumber}">
                <fmt:message key="note.edit.discard"/>
            </a>
        </c:when>
        <c:otherwise>
            <a href="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/notes/${noteNumber}">
                <fmt:message key="note.edit.cancel"/>
            </a>
        </c:otherwise>
    </c:choose>
</p>
<script src="${pageContext.request.contextPath}/js/local-datetime.js"></script>
</body>
</html>
