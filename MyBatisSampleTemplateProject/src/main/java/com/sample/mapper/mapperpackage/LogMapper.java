/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.sample.mapper.mapperpackage;


import org.apache.ibatis.annotations.Param;
import com.sample.dbmodel.Log;
import com.sample.dbmodel.Todo;
import java.util.List;

/**
 *
 * @author th
 */
public interface LogMapper {
    
    Integer insert(Log log);

    Integer delete(@Param("id") Integer id);
    
    Integer getMaxId();

    int checkTableExists();
    
    List<Log> findById(@Param("id") Integer id);
    
}
