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
    <title><c:out value="${note.title}"/></title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<div class="layout">
    <aside class="sidebar">
        <h2><fmt:message key="note.detail.metadata"/></h2>
		<p><fmt:message key="note.detail.number"/><fmt:message key="note.col.number"/><c:out value="${note.noteNumber}"/></p>
        <dl>
            <dt><fmt:message key="note.detail.author"/></dt>
            <dd><c:out value="${authorLabel}"/></dd>
            <dt><fmt:message key="note.col.createdAt"/></dt>
            <dt><fmt:message key="note.col.createdAt"/></dt>
			<dd>
				<time class="local-time" datetime="<c:out value='${createdAtIso}'/>">
					<c:out value="${createdAtIso}"/>
				</time>
			</dd>
			<dd><c:out value="${lastEditorLabel}"/></dd>
            <dt><fmt:message key="note.col.lastUpdatedAt"/></dt>
			<dd>
				<time class="local-time" datetime="<c:out value='${lastUpdatedAtIso}'/>">
					<c:out value="${lastUpdatedAtIso}"/>
				</time>
			</dd>
        </dl>
        <p>
            <a href="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/notes">
                <fmt:message key="note.detail.back"/>
            </a>
        </p>
    </aside>

    <main>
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
					<c:out value="${deadlineIso}"/></p>
				</time>
			</p>
        </c:if>

        <h2><fmt:message key="note.field.body"/></h2>
        <pre><c:out value="${note.body}"/></pre>

        <c:if test="${canEdit}">
            <a href="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/notes/${note.noteNumber}/edit">
                <fmt:message key="note.detail.edit"/>
            </a>
            <form method="post"
                  action="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/notes/${note.noteNumber}/delete"
                  onsubmit="return confirm('<fmt:message key="note.detail.delete.confirm"/>');">
                <button type="submit"><fmt:message key="note.detail.delete"/></button>
            </form>
        </c:if>
    </main>
</div>
<script src="${pageContext.request.contextPath}/js/local-datetime.js"></script>
</body>
</html>
