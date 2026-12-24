<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>My Orders — Online Bookstore</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
    <script src="<c:url value='/assets/js/theme.js'/>"></script>
</head>
<body>
<div class="container">
    <jsp:include page="/WEB-INF/views/fragments/header.jsp"/>

    <c:if test="${not empty sessionScope.message}">
        <div class="alert alert-success"><c:out value="${sessionScope.message}"/></div>
        <c:remove var="message" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-error"><c:out value="${sessionScope.error}"/></div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <h2>My Orders</h2>
    <c:choose>
        <c:when test="${empty orders}">
            <div class="empty-cart">You have not placed any orders yet.</div>
            <div class="cart-actions">
                <a href="<c:url value='/books'/>" class="btn btn-secondary">Browse Books</a>
            </div>
        </c:when>
        <c:otherwise>
            <c:forEach var="order" items="${orders}">
                <div class="order-card">
                    <div class="order-head">
                        <h3>Order #<c:out value="${order.id}"/></h3>
                        <span class="stock-badge in-stock"><c:out value="${order.status}"/></span>
                        <span><c:out value="${order.createdAt}"/></span>
                        <span class="order-total">$<fmt:formatNumber value="${order.totalAmount}" pattern="0.00"/></span>
                    </div>
                    <table class="order-table">
                        <thead>
                        <tr>
                            <th>Title</th>
                            <th>Quantity</th>
                            <th>Unit Price</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="item" items="${order.items}">
                            <tr>
                                <td><c:out value="${item.bookTitle}"/></td>
                                <td><c:out value="${item.quantity}"/></td>
                                <td>$<fmt:formatNumber value="${item.unitPrice}" pattern="0.00"/></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:forEach>
        </c:otherwise>
    </c:choose>

    <jsp:include page="/WEB-INF/views/fragments/footer.jsp"/>
</div>
</body>
</html>
