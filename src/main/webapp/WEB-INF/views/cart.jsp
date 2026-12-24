<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Your Shopping Cart</title>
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

    <c:choose>
        <c:when test="${empty cart.items}">
            <div class="empty-cart">Your cart is empty.</div>
            <div class="cart-actions">
                <a href="<c:url value='/books'/>" class="btn btn-secondary">Back to Store</a>
            </div>
        </c:when>
        <c:otherwise>
            <table class="cart-table">
                <thead>
                <tr>
                    <th>Title</th>
                    <th>Author</th>
                    <th>Price</th>
                    <th>Quantity</th>
                    <th>Subtotal</th>
                    <th>Action</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="item" items="${cart.items}">
                    <tr>
                        <td><c:out value="${item.bookTitle}"/></td>
                        <td><c:out value="${item.bookAuthor}"/></td>
                        <td>$<fmt:formatNumber value="${item.unitPrice}" pattern="0.00"/></td>
                        <td>
                            <form method="post" action="<c:url value='/cart'/>" class="inline-form">
                                <input type="hidden" name="action" value="update">
                                <input type="hidden" name="bookId" value="${item.bookId}">
                                <input type="number" name="quantity" class="qty-input" min="0" value="${item.quantity}">
                                <button type="submit" class="btn btn-secondary">Update</button>
                            </form>
                        </td>
                        <td>$<fmt:formatNumber value="${item.subtotal}" pattern="0.00"/></td>
                        <td>
                            <form method="post" action="<c:url value='/cart'/>" class="inline-form">
                                <input type="hidden" name="action" value="remove">
                                <input type="hidden" name="bookId" value="${item.bookId}">
                                <button type="submit" class="btn btn-secondary">Remove</button>
                            </form>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>

            <div class="cart-summary">
                <div class="cart-total">Total: $<fmt:formatNumber value="${cart.totalAmount}" pattern="0.00"/></div>
            </div>

            <div class="cart-actions">
                <a href="<c:url value='/books'/>" class="btn btn-secondary">Continue Shopping</a>
                <form method="post" action="<c:url value='/cart'/>" class="inline-form">
                    <input type="hidden" name="action" value="clear">
                    <button type="submit" class="btn btn-secondary">Clear Cart</button>
                </form>
                <a href="<c:url value='/checkout'/>" class="btn">Checkout</a>
            </div>
        </c:otherwise>
    </c:choose>

    <jsp:include page="/WEB-INF/views/fragments/footer.jsp"/>
</div>
</body>
</html>
