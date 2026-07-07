package com.hbird.generator.service;


import com.hbird.generator.domain.GenTableColumn;

import java.util.List;

/**
 * 代码生成字段 Service接口
 *
 * @author zhb
 */
public interface IGenTableColumnService {

    List<GenTableColumn> selectGenTableColumnListByTableId(Long tableId);

    int insertGenTableColumn(GenTableColumn genTableColumn);

    int updateGenTableColumn(GenTableColumn genTableColumn);

    int deleteGenTableColumnByIds(Long[] ids);
}
