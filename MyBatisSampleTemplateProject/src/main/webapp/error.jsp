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
        
      

<c:if test="${not empty errorMessage}">
            <div class="errorMessage">
                <c:out value="${errorMessage}" />
            </div>
        </c:if>

    </body>
</html>