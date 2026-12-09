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

            <section class="db-requirement">
                <h2>Database Connection Required</h2>
                <p>
                    This application requires an <strong>Apache Derby (JavaDB)</strong> Network Server to be running
                    and reachable with the configured database connection.
                </p>

                <h3>Connection Requirements (Current Configuration)</h3>
                <dl>
                    <dt>Driver</dt>
                    <dd><code>org.apache.derby.jdbc.ClientDriver</code></dd>

                    <dt>JDBC URL</dt>
                    <dd><code>jdbc:derby://localhost:1527/sample</code></dd>

                    <dt>Host / Port</dt>
                    <dd><code>localhost</code> (Port: <code>1527</code>)</dd>

                    <dt>Database Name</dt>
                    <dd><code>sample</code></dd>

                    <dt>Username / Password</dt>
                    <dd><code>app</code> / <code>app</code></dd>
                </dl>

                <h3>Setup and Troubleshooting Notes</h3>
                <ul>
                    <li>Start the Apache Derby Network Server on port <code>1527</code> if it is not already running.</li>
                    <li>Ensure the <code>sample</code> database exists and required tables (such as <code>LOG</code>) are initialized.</li>
                    <li>Verify that the credentials (<code>app</code> / <code>app</code>) match your local Derby configuration.</li>
                </ul>
                <div class="messagebox">
                    <div class="messageboxmessage">
                        This system needs two tables.
                    </div>
                    <div class="messageboxsql">     
                        CREATE TABLE TODO (<br>
                        ID INTEGER NOT NULL,<br>
                        TITLE VARCHAR(255),<br>
                        DESCRIPTION VARCHAR(1000),<br>
                        DUE_DATE DATE,<br>
                        IS_COMPLETED SMALLINT DEFAULT 0 NOT NULL,<br><br>
                        CREATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        CONSTRAINT PK_TODO PRIMARY KEY (ID)<br>
                        );<br>
                        <br>
                        CREATE TABLE LOG (<br>
                        ID INTEGER NOT NULL,<br>
                        DESCRIPTION VARCHAR(255),<br>
                        CREATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP,<br>
                        CONSTRAINT PK_LOG PRIMARY KEY (ID)<br>
                        );<br>
                        <br>
                        Please verify your configuration in <strong>/src/main/resources/mybatis-config.xml</strong> <br>
                        or ensure the DB server is running.<br>

                        <div style="margin:20px 0 0 0;font-weight: bold;">DB server on NetBeans</div>
                        <img src='images/image2.png' style="width:400px;display:block;margin:0 0 20px;border:1px solid gray;"/>

                        <div style="font-weight:bold;">Configuration of MyBatis on [/src/main/resources/mybatis-config.xml] </div>
                        <img src='images/image1.png' style="width:400px;display:block;border:1px solid gray;"/>
                    </div>
                </div>
            </section>


        </c:if>

    </body>
</html>