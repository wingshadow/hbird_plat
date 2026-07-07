package com.hbird.generator.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 代码生成业务表字段
 *
 * @author zhb
 */
@Data
@TableName("gen_table_column")
public class GenTableColumn {

    /** 编号 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long columnId;

    /** 归属表编号 */
    private Long tableId;

    /** 列名称 */
    private String columnName;

    /** 列描述 */
    private String columnComment;

    /** 列类型 */
    private String columnType;

    /** JAVA类型 */
    private String javaType;

    /** JAVA字段名 */
    private String javaField;

    /** 是否主键（1是） */
    private String isPk;

    /** 是否自增（1是） */
    private String isIncrement;

    /** 是否必填（1是） */
    private String isRequired;

    /** 是否为插入字段（1是） */
    private String isInsert;

    /** 是否编辑字段（1是） */
    private String isEdit;

    /** 是否列表字段（1是） */
    private String isList;

    /** 是否查询字段（1是） */
    private String isQuery;

    /** 查询方式（EQ等于、NE不等于、GT大于、LT小于、LIKE模糊、BETWEEN范围） */
    private String queryType;

    /** 显示类型（input文本框、textarea文本域、select下拉框、checkbox复选框、radio单选框、datetime日期控件） */
    private String htmlType;

    /** 字典类型 */
    private String dictType;

    /** 排序 */
    private Integer sort;

    /** 创建者 */
    private String createBy;

    // ─── 便捷判断方法 ──────────────────────────────────────

    public boolean isPk() {
        return "1".equals(isPk);
    }

    public boolean isIncrement() {
        return "1".equals(isIncrement);
    }

    public boolean isRequired() {
        return "1".equals(isRequired);
    }

    public boolean isInsert() {
        return "1".equals(isInsert);
    }

    public boolean isEdit() {
        return "1".equals(isEdit);
    }

    public boolean isList() {
        return "1".equals(isList);
    }

    public boolean isQuery() {
        return "1".equals(isQuery);
    }



    /** 主键首字母大写 */
    public String getCapJavaField() {
        if (javaField == null || javaField.isEmpty()) return "";
        return javaField.substring(0, 1).toUpperCase() + javaField.substring(1);
    }
}
