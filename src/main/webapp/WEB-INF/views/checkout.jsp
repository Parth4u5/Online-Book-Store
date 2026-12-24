<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Checkout — Online Bookstore</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
    <script src="<c:url value='/assets/js/theme.js'/>"></script>
</head>
<body>
<div class="container">
    <jsp:include page="/WEB-INF/views/fragments/header.jsp"/>

    <c:if test="${not empty sessionScope.error}">
        <div class="alert alert-error"><c:out value="${sessionScope.error}"/></div>
        <c:remove var="error" scope="session"/>
    </c:if>

    <h2>Checkout</h2>
    <c:choose>
        <c:when test="${empty cart.items}">
            <div class="empty-cart">Your cart is empty. Nothing to check out.</div>
            <div class="cart-actions">
                <a href="<c:url value='/books'/>" class="btn btn-secondary">Back to Store</a>
            </div>
        </c:when>
        <c:otherwise>
            <table class="cart-table">
                <thead>
                <tr>
                    <th>Title</th>
                    <th>Quantity</th>
                    <th>Unit Price</th>
                    <th>Subtotal</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="item" items="${cart.items}">
                    <tr>
                        <td><c:out value="${item.bookTitle}"/></td>
                        <td><c:out value="${item.quantity}"/></td>
                        <td>$<fmt:formatNumber value="${item.unitPrice}" pattern="0.00"/></td>
                        <td>$<fmt:formatNumber value="${item.subtotal}" pattern="0.00"/></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>

            <div class="cart-summary">
                <div class="cart-total">Total: $<fmt:formatNumber value="${cart.totalAmount}" pattern="0.00"/></div>
            </div>

            <div class="cart-actions">
                <a href="<c:url value='/cart'/>" class="btn btn-secondary">Back to Cart</a>
                <form method="post" action="<c:url value='/checkout'/>" class="inline-form">
                    <button type="submit" class="btn">Place Order</button>
                </form>
            </div>
        </c:otherwise>
    </c:choose>

    <jsp:include page="/WEB-INF/views/fragments/footer.jsp"/>
</div>
</body>
</html>
