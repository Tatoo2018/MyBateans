/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.sample.mapper.mapperpackage;


import org.apache.ibatis.annotations.Param;
import com.sample.dbmodel.Log;
import java.util.List;
import java.util.Map;

/**
 *
 * @author th
 */
public interface LogMapper {
    
    Integer insert(Log log);
    
    Map<String, Object> getMaxId();

    int checkTableExists();
    
    List<Map<String, Object>> findById(@Param("id") Integer id, @Param("sortColumn") String sortColumn);
    
}
