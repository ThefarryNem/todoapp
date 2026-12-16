<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %> 
<%@ taglib prefix="c"  uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<fmt:setBundle basename="MessagesBundle"/>
<!DOCTYPE html>
<html lang="${pageContext.request.locale.language}">
<head>
    <meta charset="UTF-8">
    <title><fmt:message key="auth.register.title"/></title>
</head>
<body>
    <h1><fmt:message key="auth.register.title"/></h1>

    <c:if test="${not empty errors}">
        <ul role="alert">
            <c:forEach var="error" items="${errors}">
                <li><c:out value="${error}"/></li>
            </c:forEach>
        </ul>
    </c:if>

    <form method="post" action="${pageContext.request.contextPath}/auth/register">
        <div>
            <label for="email"><fmt:message key="auth.emailLabel"/></label>
            <input type="email" id="email" name="email"
                   value="${fn:escapeXml(param.email)}"
                   required autocomplete="email">
        </div>
        <div>
            <label for="password"><fmt:message key="auth.passwordLabel"/></label>
            <input type="password" id="password" name="password"
                   required
                   minlength="12"
                   pattern="(?=.*[A-Z])(?=.*[0-9]).{12,}"
                   title="At least 12 characters, including one uppercase letter and one digit"
                   autocomplete="new-password">
        </div>
        <button type="submit"><fmt:message key="auth.register.submit"/></button>
    </form>

	<p><fmt:message key="auth.login.noAccount"/>
	<a href="${pageContext.request.contextPath}/auth/login">Log in</a>
    </p>
</body>
</html>
