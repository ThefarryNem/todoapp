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
	<link rel="stylesheet" href="${pageContext.request.contextPath}/css/workspaces/notes/edit.css">
	<script src="${pageContext.request.contextPath}/js/local-datetime.js" defer></script>
	<script src="${pageContext.request.contextPath}/js/auto-grow.js" defer></script>
</head>
<body class="page note-edit-page">
<h1 class="note-edit__title">
    <fmt:message key="note.edit.title"/> #<c:out value="${noteNumber}"/>
</h1>

<c:if test="${not empty errors}">
    <ul class="form-errors" role="alert">
        <c:forEach var="error" items="${errors}">
            <li><c:out value="${error}"/></li>
        </c:forEach>
    </ul>
</c:if>

<div class="note-edit__layout ${isConflict ? 'conflict-grid' : ''}">
    <form id="note-edit-form" method="post"
          action="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/notes/${noteNumber}/edit"
          class="card note-edit__form ${isConflict ? 'conflict-left' : ''}">
        <input type="hidden" name="expectedLastUpdatedAt" value="${fn:escapeXml(form.expectedLastUpdatedAt)}">
        <div class="field">
            <label for="title"><fmt:message key="note.field.title"/></label>
            <textarea id="title" name="title" rows="1" required maxlength="200"
                class="auto-grow">${fn:escapeXml(form.title)}</textarea>
        </div>
        <div class="field">
            <label for="body"><fmt:message key="note.field.body"/></label>
            <textarea id="body" name="body" rows="8" required>${fn:escapeXml(form.body)}</textarea>
        </div>
        <div class="field">
            <label for="description"><fmt:message key="note.field.description"/></label>
            <textarea id="description" name="description" rows="1"
                class="auto-grow">${fn:escapeXml(form.description)}</textarea>
        </div>
        <div class="field">
            <label for="deadline"><fmt:message key="note.field.deadline"/></label>
            <input type="datetime-local" id="deadline" name="deadline"
                value="${fn:escapeXml(form.deadline)}"
                data-iso="${fn:escapeXml(form.deadlineIso)}">
            <input type="hidden" id="timeZone" name="timeZone">
        </div>
        <div class="field">
            <label for="priority"><fmt:message key="note.field.priority"/></label>
            <select id="priority" name="priority">
                <c:forEach var="p" items="${priorities}">
                    <option value="${p}" ${form.priority == p ? 'selected' : ''}>
                        <fmt:message key="${PriorityMapper.toBundleKeyValue(p)}"/>
                    </option>
                </c:forEach>
            </select>
        </div>
        <div class="field">
            <label for="status"><fmt:message key="note.field.status"/></label>
            <select id="status" name="status">
                <c:forEach var="s" items="${statuses}">
                    <option value="${s}" ${form.status == s ? 'selected' : ''}>
                        <fmt:message key="${StatusMapper.toBundleKeyValue(s)}"/>
                    </option>
                </c:forEach>
            </select>
        </div>
        <button class="button" type="submit"><fmt:message key="note.edit.save"/></button>
    </form>

	<c:if test="${isConflict}">
		<div class="card conflict-right note-edit__current">
			<h2 class="note-edit__current-title">
				<fmt:message key="note.edit.currentVersion"/>
			</h2>

			<div class="note-edit__value"><!-- row 1: title -->
				<strong><fmt:message key="note.field.title"/>:</strong>
				<c:out value="${currentNote.title}"/>
			</div>
			<div class="note-edit__value"><!-- row 2: body -->
				<strong><fmt:message key="note.field.body"/>:</strong>
				<pre><c:out value="${currentNote.body}"/></pre>
			</div>
			<div class="note-edit__value"><!-- row 3: description -->
				<strong><fmt:message key="note.field.description"/>:</strong>
				<c:out value="${currentNote.description}"/>
			</div>
			<div class="note-edit__value"><!-- row 4: deadline -->
				<strong><fmt:message key="note.field.deadline"/>:</strong>
				<c:out value="${currentNoteDeadlineIso}"/>
			</div>
			<div class="note-edit__value"><!-- row 5: priority -->
				<strong><fmt:message key="note.field.priority"/>:</strong>
				<fmt:message key="${PriorityMapper.toBundleKeyValue(currentNote.priority)}"/>
			</div>
			<div class="note-edit__value"><!-- row 6: status -->
				<strong><fmt:message key="note.field.status"/>:</strong>
				<fmt:message key="${StatusMapper.toBundleKeyValue(currentNote.status)}"/>
			</div>
			<div class="note-edit__spacer" aria-hidden="true"><!-- row 7: aligns with Save --></div>
		</div>
	</c:if>
</div>

<p class="note-edit__footer">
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
</body>
</html>
