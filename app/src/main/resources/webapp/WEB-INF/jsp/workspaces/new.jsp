<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c"   uri="jakarta.tags.core" %>
<%@ taglib prefix="fn"  uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setBundle basename="MessagesBundle"/>
<!DOCTYPE html>
<html lang="${pageContext.request.locale.language}">
<head>
    <meta charset="UTF-8">
    <title><fmt:message key="workspace.create.title"/></title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/workspaces/new.css">
</head>
<body>
<main class="new-workspace-page">
    <header class="new-workspace__header">
        <h1><fmt:message key="workspace.create.title"/></h1>
    </header>

    <c:if test="${not empty errors}">
        <ul class="form-errors" role="alert">
            <c:forEach var="error" items="${errors}">
                <li><c:out value="${error}"/></li>
            </c:forEach>
        </ul>
    </c:if>

    <section class="card">
        <form class="new-workspace__form" method="post"
              action="${pageContext.request.contextPath}/workspaces/new">
            <div class="field">
                <label for="workspaceName">
                    <fmt:message key="workspace.create.nameLabel"/>
                </label>
                <input type="text" id="workspaceName" name="workspaceName"
                       value="${fn:escapeXml(param.workspaceName)}"
                       required maxlength="100">
            </div>

            <div class="new-workspace__actions">
                <button class="button" type="submit">
                    <fmt:message key="workspace.create.submit"/>
                </button>
                <a class="new-workspace__cancel"
                   href="${pageContext.request.contextPath}/workspaces">
                    <fmt:message key="workspace.create.cancel"/>
                </a>
            </div>
        </form>
    </section>
</main>
</body>
</html>
