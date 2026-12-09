package com.sample.service.util;

import com.sample.dbmodel.Log;
import com.sample.mapper.mapperpackage.LogMapper;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.util.Date;
import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;

public class BaseServlet extends HttpServlet {

    private SqlSessionFactory factory;

    @Override
    public void init() throws ServletException {

        try {

            InputStream is = Resources.getResourceAsStream("mybatis-config.xml");

            factory = new SqlSessionFactoryBuilder().build(is);

        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");

        try {

            try (SqlSession session = factory.openSession()) {
                insertLog(session, req, "doGet");

                executeGet(req, resp, session);

                session.commit();
            }
        } catch (PersistenceException e) {

            req.setAttribute("errorMessage", e.getMessage());
            RequestDispatcher rd = req.getRequestDispatcher("/error.jsp");
            rd.forward(req, resp);

        }

    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");

        try (SqlSession session = factory.openSession()) {
            insertLog(session, req, "doPost");

            executePost(req, resp, session);

            session.commit();
        }

    }

    protected void executePost(HttpServletRequest req, HttpServletResponse resp, SqlSession session)
            throws ServletException, IOException {

    }

    protected void executeGet(HttpServletRequest req, HttpServletResponse resp, SqlSession session) throws ServletException, IOException {

    }

    private static void insertLog(SqlSession session, HttpServletRequest req, String method) {
        String uri = req.getRequestURI();
        String query = req.getQueryString();
        String pathWithQuery = (query != null) ? uri + "?" + query : uri;

        String message = "called " + method + " : " + pathWithQuery;

        LogMapper logMapper = session.getMapper(LogMapper.class);
        Log log = new Log();
        Integer id = logMapper.getMaxId();
        if (id == null) {
            id = 0;
        }
        id++;
        log.setId(id);
        log.setDescription(message);

        logMapper.insert(log);
    }
}
