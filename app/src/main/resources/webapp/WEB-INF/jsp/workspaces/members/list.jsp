<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c"   uri="jakarta.tags.core" %>
<%@ taglib prefix="fn"  uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ page import="todoapp.web.workspace.member.RoleMapper" %>

<fmt:setBundle basename="MessagesBundle"/>
<fmt:message key="workspace.members.remove.confirm" var="removeConfirm"/>

<!DOCTYPE html>
<html lang="${pageContext.request.locale.language}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><fmt:message key="workspace.members.title"/></title>
	<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
	<link rel="stylesheet" href="${pageContext.request.contextPath}/css/workspaces/members/list.css">
</head>
<body>
<main class="members-page">
    <header class="members-page__header">
        <h1>
            <fmt:message key="workspace.members.title"/>
            <span class="members-page__workspace">
                <c:out value="${workspace.workspaceName.value()}"/>
            </span>
        </h1>

        <c:if test="${canAddMember}">
            <form method="get"
                  action="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/members/invite">
                <button class="button" type="submit">
                    <fmt:message key="workspace.members.addMember"/>
                </button>
            </form>
        </c:if>
    </header>

	<c:if test="${not empty errors}">
		<ul class="form-errors" role="alert">
			<c:forEach var="error" items="${errors}">
				<li><c:out value="${error}"/></li>
			</c:forEach>
		</ul>
	</c:if>

    <div class="members-table-wrap">
        <table class="members-table">
            <thead>
            <tr>
                <th scope="col"><fmt:message key="workspace.members.col.email"/></th>
                <th scope="col"><fmt:message key="workspace.members.col.role"/></th>
                <th scope="col"><fmt:message key="workspace.members.col.joinedAt"/></th>
                <c:if test="${canManageMembers}">
                    <th scope="col"><fmt:message key="workspace.members.col.changeRole"/></th>
                    <th scope="col"><fmt:message key="workspace.members.col.remove"/></th>
                </c:if>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="member" items="${members}">
                <tr>
                    <td><c:out value="${member.email}"/></td>
                    <td><fmt:message key="${RoleMapper.toBundleKeyValue(member.role)}"/></td>
                    <td>
                        <time class="local-time"
                              datetime="${fn:escapeXml(member.joinedAtIso)}">
                            <c:out value="${member.joinedAtIso}"/>
                        </time>
                    </td>

                    <c:if test="${canManageMembers}">
                        <c:choose>
                            <c:when test="${not empty member.assignableRoles}">
                                <td>
                                    <form class="members-table__form"
                                          method="post"
                                          action="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/members">
                                        <input type="hidden" name="action" value="changeRole">
                                        <input type="hidden" name="targetUserId" value="${member.userId}">

                                        <select name="memberRole">
                                            <c:forEach var="r" items="${member.assignableRoles}">
                                                <option value="${r}"
                                                        <c:if test="${member.role eq r}">selected</c:if>>
                                                    <fmt:message key="${RoleMapper.toBundleKeyValue(r)}"/>
                                                </option>
                                            </c:forEach>
                                        </select>

                                        <button class="button button--secondary" type="submit">
                                            <fmt:message key="workspace.members.updateRole"/>
                                        </button>
                                    </form>
                                </td>
                                <td>
                                    <form class="members-table__form"
                                          method="post"
                                          action="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/members"
                                          data-confirm="${fn:escapeXml(removeConfirm)}">
                                        <input type="hidden" name="action" value="remove">
                                        <input type="hidden" name="targetUserId" value="${member.userId}">

                                        <button class="button button--danger" type="submit">
                                            <fmt:message key="workspace.members.remove"/>
                                        </button>
                                    </form>
                                </td>
                            </c:when>
                            <c:otherwise>
                                <td class="members-table__muted">
                                    <fmt:message key="workspace.members.notApplicable"/>
                                </td>
                                <td class="members-table__muted">
                                    <fmt:message key="workspace.members.notApplicable"/>
                                </td>
                            </c:otherwise>
                        </c:choose>
                    </c:if>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>

    <footer class="members-page__footer">
        <form method="get"
              action="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/notes">
            <button class="button button--secondary" type="submit">
                <fmt:message key="workspace.members.back"/>
            </button>
        </form>
    </footer>
</main>

<script src="${pageContext.request.contextPath}/js/local-datetime.js"></script>
<script src="${pageContext.request.contextPath}/js/remove-confirmation.js"></script>
</body>
</html>
