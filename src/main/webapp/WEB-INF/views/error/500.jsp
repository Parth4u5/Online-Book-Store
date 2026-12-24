<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Something went wrong — Online Bookstore</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
    <script src="<c:url value='/assets/js/theme.js'/>"></script>
</head>
<body>
<div class="container">
    <jsp:include page="/WEB-INF/views/fragments/header.jsp"/>
    <div class="empty-cart">
        <h2>500 — Something went wrong</h2>
        <p>An unexpected error occurred. Please try again later.</p>
        <p><a href="<c:url value='/books'/>" class="btn">Back to Bookstore</a></p>
    </div>
    <jsp:include page="/WEB-INF/views/fragments/footer.jsp"/>
</div>
</body>
</html>
