package com.hbird.generator.service;


import com.hbird.generator.domain.GenTable;

import java.util.List;
import java.util.Map;

/**
 * 代码生成 Service接口
 *
 * @author zhb
 */
public interface IGenTableService {

    List<GenTable> selectGenTableList(GenTable genTable);

    List<GenTable> selectDbTableList(GenTable genTable);

    List<GenTable> selectDbTableListByNames(String[] tableNames);

    List<GenTable> selectGenTableAll();

    GenTable selectGenTableById(Long id);

    void updateGenTable(GenTable genTable);

    void deleteGenTableByIds(Long[] tableIds);

    boolean createTable(String sql);

    void importGenTable(List<GenTable> tableList, String operName);

    /** 预览代码，返回 模板路径 -> 代码内容 */
    Map<String, String> previewCode(Long tableId);

    /** 生成代码并打包为zip字节流（单表） */
    byte[] downloadCode(String tableName);

    /** 生成代码并打包为zip字节流（多表） */
    byte[] downloadCode(String[] tableNames);

    /** 生成代码到本地路径 */
    void generatorCode(String tableName);

    /** 同步数据库字段变更 */
    void synchDb(String tableName);

    /** 校验编辑参数 */
    void validateEdit(GenTable genTable);
}
