<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c"   uri="jakarta.tags.core" %>
<%@ taglib prefix="fn"  uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ page import="todoapp.web.note.PriorityMapper" %>
<%@ page import="todoapp.web.note.StatusMapper" %>
<fmt:setBundle basename="MessagesBundle"/>
<fmt:message key="note.detail.delete.confirm" var="deleteConfirm"/>
<!DOCTYPE html>
<html lang="${pageContext.request.locale.language}">
<head>
    <meta charset="UTF-8">
    <title><c:out value="${note.title}"/></title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
	<link rel="stylesheet" href="${pageContext.request.contextPath}/css/workspaces/notes/detail.css">
	<script src="${pageContext.request.contextPath}/js/local-datetime.js" defer></script>
	<script src="${pageContext.request.contextPath}/js/remove-confirmation.js" defer></script>
</head>
<body class="page note-detail-page">
<div class="layout note-detail">
    <aside class="sidebar">
		<div class="note-heading">
			<h2><fmt:message key="note.detail.metadata"/></h2>
			<p class="note-heading__meta">
				<fmt:message key="note.detail.note"/><c:out value="${note.noteNumber}"/>
			</p>
		</div>
		<section>
			<h3><fmt:message key="note.col.createdAt"/></h3>
			<p><c:out value="${authorLabel}"/></p>
			<time class="local-time" datetime="<c:out value='${createdAtIso}'/>">
				<c:out value="${createdAtIso}"/>
			</time>
		</section>

		<section>
			<h3><fmt:message key="note.col.lastUpdatedAt"/></h3>
			<p><c:out value="${lastEditorLabel}"/></p>
			<time class="local-time" datetime="<c:out value='${lastUpdatedAtIso}'/>">
				<c:out value="${lastUpdatedAtIso}"/>
			</time>
		</section>
		<p>
            <a href="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/notes">
                <fmt:message key="note.detail.back"/>
            </a>
        </p>
    </aside>

	<main class="card note-detail__main">
        <h1><c:out value="${note.title}"/></h1>

        <p><strong><fmt:message key="note.field.priority"/>:</strong>
            <fmt:message key="${PriorityMapper.toBundleKeyValue(note.priority)}"/></p>
        <p><strong><fmt:message key="note.field.status"/>:</strong>
            <fmt:message key="${StatusMapper.toBundleKeyValue(note.status)}"/></p>

        <c:if test="${not empty note.description}">
            <p><strong><fmt:message key="note.field.description"/>:</strong>
                <c:out value="${note.description}"/></p>
        </c:if>

		<c:if test="${not empty deadlineIso}">
			<p>
				<strong><fmt:message key="note.field.deadline"/>:</strong>
				<time class="local-time" datetime="<c:out value='${deadlineIso}'/>">
						<c:out value="${deadlineIso}"/>
				</time>
			</p>
		</c:if>

        <h2><fmt:message key="note.field.body"/></h2>
        <pre><c:out value="${note.body}"/></pre>

		<c:if test="${canEdit}">
			<div class="note-detail__actions">
				<a class="button"
				href="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/notes/${note.noteNumber}/edit">
					<fmt:message key="note.detail.edit"/>
				</a>

				<form method="post"
					action="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/notes/${note.noteNumber}/delete"
					data-confirm="${fn:escapeXml(deleteConfirm)}">
					<button class="button button--danger" type="submit">
						<fmt:message key="note.detail.delete"/>
					</button>
				</form>
			</div>
		</c:if>
    </main>
</div>
</body>
</html>
