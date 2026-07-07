package com.hbird.generator.mapper;

import com.hbird.common.mybatis.BaseMapperX;
import com.hbird.generator.domain.GenTable;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 代码生成表 Mapper
 *
 * @author zhb
 */
@Mapper
public interface GenTableMapper extends BaseMapperX<GenTable> {

    /** 查询生成表列表（已导入） */
    List<GenTable> selectGenTableList(GenTable genTable);

    /** 查询数据库表列表（未导入） */
    List<GenTable> selectDbTableList(GenTable genTable);

    /** 根据表名批量查询数据库表 */
    List<GenTable> selectDbTableListByNames(@Param("tableNames") String[] tableNames);

    /** 查询所有已导入表 */
    List<GenTable> selectGenTableAll();

    /** 根据ID查询 */
    GenTable selectGenTableById(Long id);

    /** 根据表名查询 */
    GenTable selectGenTableByName(String tableName);

    /** 新增 */
    int insertGenTable(GenTable genTable);

    /** 修改 */
    int updateGenTable(GenTable genTable);

    /** 批量删除 */
    int deleteGenTableByIds(@Param("ids") Long[] ids);

    /** 执行建表SQL */
    int createTable(String sql);
}
