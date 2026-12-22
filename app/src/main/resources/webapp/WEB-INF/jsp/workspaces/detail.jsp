<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c"   uri="jakarta.tags.core" %>
<%@ taglib prefix="fn"  uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ page import="todoapp.web.note.PriorityMapper" %>
<%@ page import="todoapp.web.note.StatusMapper" %>
<%@ page import="todoapp.web.note.NoteSortFieldMapper" %>
<fmt:setBundle basename="MessagesBundle"/>
<!DOCTYPE html>
<html lang="${pageContext.request.locale.language}">
<head>
    <meta charset="UTF-8">
    <title><c:out value="${workspace.workspaceName.value()}"/></title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
	<link rel="stylesheet" href="${pageContext.request.contextPath}/css/workspace/detail.css">
    <script src="${pageContext.request.contextPath}/js/local-datetime.js" defer></script>
</head>
<body>
<div class="workspace-detail layout">
    <aside class="sidebar">
        <div>
            <h2><fmt:message key="workspace.detail.metadata"/></h2>
            <dl>
                <dt><fmt:message key="workspace.detail.owner"/></dt>
                <dd><c:out value="${ownerEmail}"/></dd>

                <dt><fmt:message key="workspace.detail.createdAt"/></dt>
                <dd>
                    <time class="local-time" datetime="${fn:escapeXml(workspace.createdAt)}">
                        <c:out value="${workspace.createdAt}"/>
                    </time>
                </dd>
            </dl>

            <div class="sidebar__actions">
                <a class="button button--secondary"
                   href="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/members">
                    <fmt:message key="workspace.detail.viewMembers"/>
                </a>
            </div>
        </div>

        <div class="sidebar__bottom">
            <a class="button button--secondary" href="${pageContext.request.contextPath}/workspaces">
                <fmt:message key="workspace.detail.goBackToWorkspaces"/>
            </a>
        </div>
    </aside>

	<main class="workspace-detail__main">
        <h1><c:out value="${workspace.workspaceName.value()}"/></h1>

        <div class="notes-header">
            <h2><fmt:message key="workspace.detail.notes"/></h2>

            <c:if test="${canEdit}">
                <form method="get"
                      action="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/notes/new">
                    <button class="button" type="submit">
                        <fmt:message key="workspace.detail.createNote"/>
                    </button>
                </form>
            </c:if>
        </div>
        <c:choose>
            <c:when test="${empty notes}">
                <p><fmt:message key="workspace.detail.noNotes"/></p>
            </c:when>
            <c:otherwise>
                <table class="notes">
                    <thead>
                    <tr>
                        <th><fmt:message key="note.col.number"/></th>
                        <th><fmt:message key="note.col.title"/></th>
                        <th><fmt:message key="note.col.description"/></th>
                        <th>
                            <a href="?sort=DEADLINE&dir=${(sortField eq 'DEADLINE' and sortDir eq 'ASCENDING') ? 'DESCENDING' : 'ASCENDING'}">
                                <fmt:message key="${NoteSortFieldMapper.toBundleKeyValue('DEADLINE')}"/>
                                <c:if test="${sortField eq 'DEADLINE'}">${sortDir eq 'ASCENDING' ? '↓' : '↑'}</c:if>
                            </a>
                        </th>
                        <th>
                            <a href="?sort=PRIORITY&dir=${(sortField eq 'PRIORITY' and sortDir eq 'ASCENDING') ? 'DESCENDING' : 'ASCENDING'}">
                                <fmt:message key="${NoteSortFieldMapper.toBundleKeyValue('PRIORITY')}"/>
                                <c:if test="${sortField eq 'PRIORITY'}">${sortDir eq 'ASCENDING' ? '↓' : '↑'}</c:if>
                            </a>
                        </th>
                        <th>
                            <a href="?sort=STATUS&dir=${(sortField eq 'STATUS' and sortDir eq 'ASCENDING') ? 'DESCENDING' : 'ASCENDING'}">
                                <fmt:message key="${NoteSortFieldMapper.toBundleKeyValue('STATUS')}"/>
                                <c:if test="${sortField eq 'STATUS'}">${sortDir eq 'ASCENDING' ? '↓' : '↑'}</c:if>
                            </a>
                        </th>
                        <th>
                            <a href="?sort=CREATED_AT&dir=${(sortField eq 'CREATED_AT' and sortDir eq 'ASCENDING') ? 'DESCENDING' : 'ASCENDING'}">
                                <fmt:message key="${NoteSortFieldMapper.toBundleKeyValue('CREATED_AT')}"/>
                                <c:if test="${sortField eq 'CREATED_AT'}">${sortDir eq 'ASCENDING' ? '↓' : '↑'}</c:if>
                            </a>
                        </th>
                        <th>
                            <a href="?sort=LAST_UPDATED_AT&dir=${(sortField eq 'LAST_UPDATED_AT' and sortDir eq 'ASCENDING') ? 'DESCENDING' : 'ASCENDING'}">
                                <fmt:message key="${NoteSortFieldMapper.toBundleKeyValue('LAST_UPDATED_AT')}"/>
                                <c:if test="${sortField eq 'LAST_UPDATED_AT'}">${sortDir eq 'ASCENDING' ? '↓' : '↑'}</c:if>
                            </a>
                        </th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="note" items="${notes}">
                        <tr>
                            <td><c:out value="${note.noteNumber}"/></td>
                            <td>
                                <a href="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/notes/${note.noteNumber}">
                                    <c:out value="${note.title}"/>
                                </a>
                            </td>
                            <td><c:out value="${note.description}"/></td>
                            <td>
                                <c:if test="${not empty note.deadline}">
                                    <time class="local-time" datetime="${fn:escapeXml(note.deadline)}">
                                        <c:out value="${note.deadline}"/>
                                    </time>
                                </c:if>
                            </td>
                            <td><fmt:message key="${PriorityMapper.toBundleKeyValue(note.priority)}"/></td>
                            <td><fmt:message key="${StatusMapper.toBundleKeyValue(note.status)}"/></td>
                            <td>
                                <time class="local-time" datetime="${fn:escapeXml(note.createdAt)}">
                                    <c:out value="${note.createdAt}"/>
                                </time>
                            </td>
                            <td>
                                <time class="local-time" datetime="${fn:escapeXml(note.lastUpdatedAt)}">
                                    <c:out value="${note.lastUpdatedAt}"/>
                                </time>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </c:otherwise>
        </c:choose>
    </main>
</div>
</body>
</html>
