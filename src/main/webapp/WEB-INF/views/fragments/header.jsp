<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<header class="header">
    <h1><a class="brand" href="<c:url value='/books'/>">The Mini Bookstore</a></h1>
    <div class="header-buttons">
        <a href="<c:url value='/books'/>" class="btn btn-secondary">Books</a>
        <a href="<c:url value='/cart'/>" class="btn">Your Cart<c:if test="${not empty cartCount and cartCount > 0}"><span class="cart-badge"><c:out value="${cartCount}"/></span></c:if></a>
        <c:choose>
            <c:when test="${not empty sessionScope.user}">
                <span class="user-name">Hi, <c:out value="${sessionScope.user.name}"/></span>
                <a href="<c:url value='/orders'/>" class="btn btn-secondary">My Orders</a>
                <form method="post" action="<c:url value='/logout'/>" class="inline-form">
                    <button type="submit" class="btn btn-secondary">Logout</button>
                </form>
            </c:when>
            <c:otherwise>
                <a href="<c:url value='/login'/>" class="btn btn-secondary">Login</a>
                <a href="<c:url value='/register'/>" class="btn btn-secondary">Register</a>
            </c:otherwise>
        </c:choose>
        <button id="theme-toggle" class="theme-toggle" type="button">Toggle Theme</button>
    </div>
</header>
