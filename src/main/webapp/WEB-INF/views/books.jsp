<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>My Online Bookstore</title>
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

    <form method="get" action="<c:url value='/books'/>" class="search-bar">
        <input type="search" name="q" placeholder="Search by title or author..." value="${fn:escapeXml(q)}">
        <select name="category">
            <option value="">All categories</option>
            <c:forEach var="cat" items="${categories}">
                <option value="${fn:escapeXml(cat)}" ${cat == selectedCategory ? 'selected' : ''}><c:out value="${cat}"/></option>
            </c:forEach>
        </select>
        <button type="submit" class="btn">Search</button>
    </form>

    <c:choose>
        <c:when test="${empty books}">
            <div class="empty-cart">No books found. Try a different search.</div>
        </c:when>
        <c:otherwise>
            <div class="book-grid">
                <c:forEach var="book" items="${books}">
                    <div class="book-card">
                        <div>
                            <h3><c:out value="${book.title}"/></h3>
                            <p class="book-author">by <c:out value="${book.author}"/></p>
                            <p class="book-category"><c:out value="${book.category}"/></p>
                            <p class="price">$<fmt:formatNumber value="${book.price}" pattern="0.00"/></p>
                            <c:choose>
                                <c:when test="${book.stock > 0}">
                                    <span class="stock-badge in-stock">In stock (<c:out value="${book.stock}"/>)</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="stock-badge out-of-stock">Out of stock</span>
                                </c:otherwise>
                            </c:choose>
                        </div>
                        <form method="post" action="<c:url value='/cart'/>">
                            <input type="hidden" name="action" value="add">
                            <input type="hidden" name="bookId" value="${book.id}">
                            <input type="hidden" name="quantity" value="1">
                            <button type="submit" class="btn" ${book.stock == 0 ? 'disabled' : ''}>Add to Cart</button>
                        </form>
                    </div>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>

    <c:if test="${totalPages > 1}">
        <nav class="pagination">
            <c:if test="${currentPage > 1}">
                <c:url var="prevUrl" value="/books">
                    <c:param name="q" value="${q}"/>
                    <c:param name="category" value="${selectedCategory}"/>
                    <c:param name="page" value="${currentPage - 1}"/>
                </c:url>
                <a href="${prevUrl}">Previous</a>
            </c:if>
            <c:forEach var="p" begin="1" end="${totalPages}">
                <c:url var="pageUrl" value="/books">
                    <c:param name="q" value="${q}"/>
                    <c:param name="category" value="${selectedCategory}"/>
                    <c:param name="page" value="${p}"/>
                </c:url>
                <a href="${pageUrl}" class="${p == currentPage ? 'active' : ''}"><c:out value="${p}"/></a>
            </c:forEach>
            <c:if test="${currentPage < totalPages}">
                <c:url var="nextUrl" value="/books">
                    <c:param name="q" value="${q}"/>
                    <c:param name="category" value="${selectedCategory}"/>
                    <c:param name="page" value="${currentPage + 1}"/>
                </c:url>
                <a href="${nextUrl}">Next</a>
            </c:if>
        </nav>
    </c:if>

    <jsp:include page="/WEB-INF/views/fragments/footer.jsp"/>
</div>
</body>
</html>
