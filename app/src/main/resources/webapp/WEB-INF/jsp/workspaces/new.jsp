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
</head>
<body>
    <h1><fmt:message key="workspace.create.title"/></h1>

    <c:if test="${not empty errors}">
        <ul role="alert">
            <c:forEach var="error" items="${errors}">
                <li><c:out value="${error}"/></li>
            </c:forEach>
        </ul>
    </c:if>

    <form method="post" action="${pageContext.request.contextPath}/workspaces/new">
        <div>
            <label for="workspaceName"><fmt:message key="workspace.create.nameLabel"/></label>
            <input type="text" id="workspaceName" name="workspaceName"
                   value="${fn:escapeXml(param.workspaceName)}"
                   required maxlength="100">
        </div>
        <button type="submit"><fmt:message key="workspace.create.submit"/></button>
        <a href="${pageContext.request.contextPath}/workspaces">
            <fmt:message key="workspace.create.cancel"/>
        </a>
    </form>
</body>
</html>