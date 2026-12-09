package com.sample.service;

import com.sample.dbmodel.Log;
import com.sample.dbmodel.Todo;
import com.sample.mapper.java.TodoMapper;
import com.sample.mapper.mapperpackage.LogMapper;
import com.sample.service.util.BaseServlet;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import jakarta.servlet.annotation.WebServlet;
import java.io.IOException;
import java.util.List;
import org.apache.ibatis.exceptions.PersistenceException;

import org.apache.ibatis.session.*;

@WebServlet("/log")
public class LogIndexServlet extends BaseServlet {

    @Override
    protected void executeGet(HttpServletRequest req, HttpServletResponse resp, SqlSession session)
            throws ServletException, IOException {

        String idstr = req.getParameter("id");
        if(idstr!=null){
            idstr = idstr.trim();
            if(idstr.isEmpty()){
                idstr = null;
            }
        }
        Integer id = null;
        if(idstr!=null){
              id = Integer.parseInt(idstr);
        }
      

        LogMapper mapper = session.getMapper(LogMapper.class);

        int count = 0;
        try {
            
            count = mapper.checkTableExists();
            
        } catch (PersistenceException e) {
            
            //Database connection failed. Please verify that the DB server is running and the configuration is correct.
            req.setAttribute("isExistDbServer", "false");
            RequestDispatcher rd = req.getRequestDispatcher("/log.jsp");
            rd.forward(req, resp);
            return;
        }

        if (count == 0) {
            
            //It looks like the required table is missing. Please ensure the table is created in your database.
            req.setAttribute("isExistTable", "false");
        
        } else {

            List<Log> list = mapper.findById(id);
            req.setAttribute("logs", list);

        }
        RequestDispatcher rd = req.getRequestDispatcher("/log.jsp");
        rd.forward(req, resp);
    }


}
