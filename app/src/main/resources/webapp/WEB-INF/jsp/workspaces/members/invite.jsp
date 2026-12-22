<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c"   uri="jakarta.tags.core" %>
<%@ taglib prefix="fn"  uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ page import="todoapp.web.workspace.member.RoleMapper" %>

<fmt:setBundle basename="MessagesBundle"/>

<!DOCTYPE html>
<html lang="${pageContext.request.locale.language}">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><fmt:message key="workspace.invite.title"/></title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/workspaces/members/invite.css">
</head>
<body>
<main class="invite-page">
    <header class="invite-page__header">
        <h1><fmt:message key="workspace.invite.title"/></h1>
        <p class="invite-page__workspace">
            <c:out value="${workspace.workspaceName.value()}"/>
        </p>
    </header>

    <c:if test="${not empty errors}">
        <ul class="form-errors" role="alert">
            <c:forEach var="error" items="${errors}">
                <li><c:out value="${error}"/></li>
            </c:forEach>
        </ul>
    </c:if>

    <section class="card invite-card">
        <form class="invite-form" method="post"
              action="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/members/invite">

            <div class="field">
                <label for="email">
                    <fmt:message key="workspace.invite.emailLabel"/>
                </label>
                <input type="email" id="email" name="email"
                       value="${fn:escapeXml(param.email)}"
                       autocomplete="email" required>
            </div>

            <div class="field">
                <label for="memberRole">
                    <fmt:message key="workspace.invite.roleLabel"/>
                </label>
                <select id="memberRole" name="memberRole">
                    <c:forEach var="r" items="${roles}">
                        <option value="${r}"
                                <c:if test="${param.memberRole eq r.name()}">selected</c:if>>
                            <fmt:message key="${RoleMapper.toBundleKeyValue(r)}"/>
                        </option>
                    </c:forEach>
                </select>
            </div>

            <div class="invite-form__actions">
                <button class="button" type="submit">
                    <fmt:message key="workspace.invite.submit"/>
                </button>

                <a class="button button--secondary"
                   href="${pageContext.request.contextPath}/workspaces/${workspace.ownerId}/${workspace.workspaceName.value()}/members">
                    <fmt:message key="workspace.invite.cancel"/>
                </a>
            </div>
        </form>
    </section>
</main>
</body>
</html>
