<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Register — Online Bookstore</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
    <script src="<c:url value='/assets/js/theme.js'/>"></script>
</head>
<body>
<div class="container">
    <jsp:include page="/WEB-INF/views/fragments/header.jsp"/>

    <div class="auth-card">
        <h2>Create your account</h2>
        <c:if test="${not empty error}">
            <div class="alert alert-error"><c:out value="${error}"/></div>
        </c:if>
        <form method="post" action="<c:url value='/register'/>">
            <div class="form-field">
                <label for="name">Name</label>
                <input type="text" id="name" name="name" required>
            </div>
            <div class="form-field">
                <label for="email">Email</label>
                <input type="email" id="email" name="email" required>
            </div>
            <div class="form-field">
                <label for="password">Password</label>
                <input type="password" id="password" name="password" required minlength="8">
            </div>
            <button type="submit" class="btn">Register</button>
        </form>
        <p>Already registered? <a href="<c:url value='/login'/>">Login</a></p>
    </div>

    <jsp:include page="/WEB-INF/views/fragments/footer.jsp"/>
</div>
</body>
</html>
