<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c"   uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<fmt:setBundle basename="MessagesBundle"/>
<!DOCTYPE html>
<html lang="${pageContext.request.locale.language}">
<head>
    <meta charset="UTF-8">
    <title><fmt:message key="workspace.title"/></title>
</head>
<body>
    <h1><fmt:message key="workspace.title"/></h1>

    <p>
        <a href="${pageContext.request.contextPath}/workspaces/new">
            <fmt:message key="workspace.create.link"/>
        </a>
    </p>

    <c:choose>
        <c:when test="${empty workspaces}">
            <p><fmt:message key="workspace.empty"/></p>
        </c:when>
        <c:otherwise>
            <ul>
                <c:forEach var="ws" items="${workspaces}">
                    <li>
                        <a href="${pageContext.request.contextPath}/workspaces/${ws.ownerId()}/${fn:escapeXml(ws.workspaceName.value())}/notes">
                            <c:out value="${ws.workspaceName.value()}"/>
                        </a>
                    </li>
                </c:forEach>
            </ul>
        </c:otherwise>
    </c:choose>
</body>
</html>
