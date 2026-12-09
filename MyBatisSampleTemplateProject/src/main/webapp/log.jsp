<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<html>
    <head>
        <link rel="stylesheet" type="text/css" href="${pageContext.request.contextPath}/css/style.css" /> 
    </head>

    <body>

        <div class="headermenu">
            <a href="${pageContext.request.contextPath}" class="headermenuitem">HOME</a>
            <a href="${pageContext.request.contextPath}/log" class="headermenuitem">ログ一覧</a>
        </div>


        <div class="main">
            <form action="${pageContext.request.contextPath}/log" method="GET">
                ID : <input type="text" class="search-text" name="id" value="<c:out value='${param.id}' />">
                <button type="submit" class="button">Search</button>     
            </form>


            <table border="1" class="table">
                <tr>
                    <th>ID</th>
                    <th>Description</th>
                    <th style="min-width: 150px;text-align: center;">CreatedAt</th>
                </tr>

                <c:choose>
                    <c:when test="${not empty logs}">
                        <c:forEach var="log" items="${logs}">
                            <tr>

                                <td><c:out value="${log.id}" /></td>
                                <td class="prewrapcell"><c:out value="${log.description}" /></td>

                                <td>
                                    <fmt:formatDate value="${log.createdAt}" pattern="yyyy/MM/dd HH:mm:ss" />
                                </td>
                            </tr>
                        </c:forEach>
                    </c:when>
                    <c:otherwise>
                        <tr><td colspan="7"><div style="text-align: center;font-size: 30px;padding: 30px 0;font-weight: bold;">No data found.</div></td></tr>
                    </c:otherwise>
                </c:choose>
            </table>

        </div>
    </body>
</html>