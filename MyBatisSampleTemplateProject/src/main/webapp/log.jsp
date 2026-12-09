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

        <c:if test="${isExistDbServer == 'false'}">
            <div class="messagebox">
                <div class="messageboxmessage">Can't connect Database Server</div>
                <div class="messageboxsql">     
                    Connection failed.<br>
                    The database server may be offline,<br>
                    or the connection settings might be incorrect.<br>
                    Please verify your configuration in <strong>/src/main/resources/mybatis-config.xml</strong> <br>
                    or ensure the DB server is running.

                    <div style="margin:20px 0 0 0;font-weight: bold;">DB server on NetBeans</div>
                    <img src='images/image2.png' style="width:400px;display:block;margin:0 0 20px;border:1px solid gray;"/>

                    <div style="font-weight:bold;">Configuration of MyBatis on [/src/main/resources/mybatis-config.xml] </div>
                    <img src='images/image1.png' style="width:400px;display:block;border:1px solid gray;"/>
                </div>
            </div>
        </c:if>

        <c:if test="${isExistTable == 'false'}">
            <div class="messagebox">
                <div class="messageboxmessage">
                    TODOS TABLE OR LOG TABLE doesn't exist.<br>
                    Please create this table on database.
                </div>
                <div class="messageboxsql">     
                    CREATE TABLE todo (<br>
                    id INT PRIMARY KEY NOT NULL,<br>
                    title VARCHAR(255),<br>
                    description VARCHAR(1000),<br>
                    due_date DATE,<br>
                    is_completed SMALLINT DEFAULT 0 NOT NULL,<br>
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP<br>
                    );<br><br>
                    CREATE TABLE LOG (<br>
                    ID INTEGER NOT NULL,<br>
                    DESCRIPTION VARCHAR(255),<br>
                    CREATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP,<br>
                    CONSTRAINT PK_LOG PRIMARY KEY (ID)<br>
                    );
                </div>
            </div>
        </c:if>
            </div>
    </body>
</html>