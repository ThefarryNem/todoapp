<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c"   uri="jakarta.tags.core" %>
<%@ taglib prefix="fn"  uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setBundle basename="MessagesBundle"/>
<!DOCTYPE html>
<html lang="${pageContext.request.locale.language}">
<head>
    <meta charset="UTF-8">
    <title><fmt:message key="auth.login.title"/></title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/auth.css">
</head>
<body class="page auth-page">
    <main class="card auth-card">
        <h1><fmt:message key="auth.login.title"/></h1>

        <c:if test="${not empty errors}">
            <ul class="form-errors" role="alert">
                <c:forEach var="error" items="${errors}">
                    <li><c:out value="${error}"/></li>
                </c:forEach>
            </ul>
        </c:if>

        <form class="auth-form" method="post"
              action="${pageContext.request.contextPath}/auth/login">
            <div class="field">
                <label for="email"><fmt:message key="auth.emailLabel"/></label>
                <input type="email" id="email" name="email"
                       value="${fn:escapeXml(param.email)}"
                       required autocomplete="email">
            </div>
            <div class="field">
                <label for="password"><fmt:message key="auth.passwordLabel"/></label>
                <input type="password" id="password" name="password"
                       required autocomplete="current-password">
            </div>
            <button class="button" type="submit"><fmt:message key="auth.login.submit"/></button>
        </form>

        <p class="auth-footer">
            <fmt:message key="auth.login.noAccount"/>
            <a href="${pageContext.request.contextPath}/auth/register">
                <fmt:message key="auth.login.registerLink"/>
            </a>
        </p>
    </main>
</body>
</html>
