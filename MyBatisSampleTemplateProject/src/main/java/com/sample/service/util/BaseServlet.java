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
import java.util.HashMap;
import java.util.Map;
import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BaseServlet extends HttpServlet {

    /**
     *
     */
    private SqlSessionFactory factory;

    /**
     *
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(BaseServlet.class);

    @Override
    public void init() throws ServletException {

        LOGGER.info("called BaseServlet init");

        try (InputStream is = Resources.getResourceAsStream("mybatis-config.xml")) {

            factory = new SqlSessionFactoryBuilder().build(is);

        } catch (Exception e) {
            LOGGER.error("Failed to initialize MyBatis SqlSessionFactory", e);
            throw new ServletException(e);
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {

        LOGGER.info("called BaseServlet doGet " + buildPathWithQuery(req));

        req.setCharacterEncoding("UTF-8");

        try {

            try (SqlSession session = factory.openSession()) {
                insertLog(session, req, "doGet");

                executeGet(req, resp, session);

                session.commit();
            }
        } catch (PersistenceException e) {

            handlePersistenceException(req, resp, e);

        }

    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {

        LOGGER.info("called BaseServlet doPost " + buildPathWithQuery(req));

        req.setCharacterEncoding("UTF-8");

        try {

            try (SqlSession session = factory.openSession()) {
                insertLog(session, req, "doPost");

                executePost(req, resp, session);

                session.commit();

            }

        } catch (PersistenceException e) {

            handlePersistenceException(req, resp, e);

        }

    }

    /**
     *
     * @param req
     * @param resp
     * @param session
     * @throws ServletException
     * @throws IOException
     */
    protected void executePost(HttpServletRequest req, HttpServletResponse resp, SqlSession session)
            throws ServletException, IOException {

    }

    /**
     *
     * @param req
     * @param resp
     * @param session
     * @throws ServletException
     * @throws IOException
     */
    protected void executeGet(HttpServletRequest req, HttpServletResponse resp, SqlSession session) throws ServletException, IOException {

    }

    /**
     *
     * @param req
     * @param resp
     * @param e
     * @throws ServletException
     * @throws IOException
     */
    private void handlePersistenceException(HttpServletRequest req, HttpServletResponse resp, PersistenceException e)
            throws ServletException, IOException {

        LOGGER.error("Database persistence error on {}", buildPathWithQuery(req), e);

        req.setAttribute("errorMessage", e.getMessage());
        RequestDispatcher rd = req.getRequestDispatcher("/error.jsp");
        rd.forward(req, resp);
    }

    /**
     *
     * @param req
     * @return
     */
    private static String buildPathWithQuery(HttpServletRequest req) {
        String uri = req.getRequestURI();
        String query = req.getQueryString();
        return (query != null) ? uri + "?" + query : uri;
    }

    /**
     *
     * @param session
     * @param req
     * @param method
     */
    private static void insertLog(SqlSession session, HttpServletRequest req, String method) {

        LOGGER.info("called insertLog");

        String message = "called " + method + " : " + buildPathWithQuery(req);

        LogMapper logMapper = session.getMapper(LogMapper.class);
        Log log = new Log();
        Map<String, Object> result = logMapper.getMaxId();
        //
        Integer id = 0;
        if (result != null) {

            id = (Integer) result.get("MAX_ID");
            if (id == null) {
                id = 0;
            }
        }

        id++;
        log.setId(id);
        log.setDescription(message);

        Map<String, Object> param = new HashMap<>();
        param.put("id", id);
        param.put("description", message);
        
        session.insert("com.sample.mapper.mapperpackage.LogMapper.insert", param);
    }
}
