package com.hbird.generator.mapper;

import com.hbird.common.mybatis.BaseMapperX;
import com.hbird.generator.domain.GenTableColumn;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 代码生成字段 Mapper
 *
 * @author zhb
 */
@Mapper
public interface GenTableColumnMapper extends BaseMapperX<GenTableColumn> {

    /** 从数据库读取表字段 */
    List<GenTableColumn> selectDbTableColumnsByName(String tableName);

    /** 根据表ID查询字段列表 */
    List<GenTableColumn> selectGenTableColumnListByTableId(Long tableId);

    /** 新增字段 */
    int insertGenTableColumn(GenTableColumn genTableColumn);

    /** 修改字段 */
    int updateGenTableColumn(GenTableColumn genTableColumn);

    /** 批量删除字段（按列对象） */
    int deleteGenTableColumns(@Param("columns") List<GenTableColumn> genTableColumns);

    /** 批量删除字段（按表ID） */
    int deleteGenTableColumnByIds(@Param("ids") Long[] ids);
}
