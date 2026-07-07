package com.hbird.generator.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import javax.validation.Valid;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 代码生成业务表
 *
 * @author zhb
 */
@Data
@TableName("gen_table")
public class GenTable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long tableId;
    private String tableName;
    private String tableComment;
    private String subTableName;
    private String subTableFkName;
    private String className;
    private String tplCategory;
    private String tplWebType;
    private String packageName;
    private String moduleName;
    private String businessName;
    private String functionName;
    private String functionAuthor;
    private String genType;
    private String genPath;
    private String options;
    private String remark;
    private String createBy;

    @TableField(exist = false)
    private GenTableColumn pkColumn;
    @TableField(exist = false)
    private GenTable subTable;
    @Valid
    @TableField(exist = false)
    private List<GenTableColumn> columns;
    @TableField(exist = false)
    private String project;
    @TableField(exist = false)
    private String permPrefix;
    @TableField(exist = false)
    private String treeCode;
    @TableField(exist = false)
    private String treeParentCode;
    @TableField(exist = false)
    private String treeName;
    @TableField(exist = false)
    private Long parentMenuId;
    @TableField(exist = false)
    private String parentMenuName;
    @TableField(exist = false)
    private Map<String, Object> params;

    // ─── 超类字段列表（domain不生成这些字段）──────────────

    private static final List<String> SUPER_COLUMN_NAMES = Arrays.asList(
            "createBy", "creator",
            "createTime",
            "updateBy", "updater",
            "updateTime",
            "remark",
            "deleted", "delFlag",
            "submitTime",
            "tenantId"
    );

    // ─── 便捷判断方法 ──────────────────────────────────────

    public boolean isCrud()  { return "crud".equals(tplCategory); }
    public boolean isTree()  { return "tree".equals(tplCategory); }
    public boolean isSub()   { return "sub".equals(tplCategory);  }
    public boolean isCrud(String tpl) { return "crud".equals(tpl); }
    public boolean isTree(String tpl) { return "tree".equals(tpl); }
    public boolean isSub(String tpl)  { return "sub".equals(tpl);  }

    /**
     * 判断字段是否为超类公共字段（domain模板使用）
     * 这些字段在 BaseEntity 中已定义，不需要在子类中重复生成
     */
    public boolean isSuperColumn(String javaField) {
        return SUPER_COLUMN_NAMES.contains(javaField);
    }

    public static boolean isSuperColumn(String tplCategory, String javaField) {
        if ("tree".equals(tplCategory)) {
            return isSuperColumnStatic(javaField)
                    || "parentId".equals(javaField)
                    || "ancestors".equals(javaField)
                    || "orderNum".equals(javaField);
        }
        return isSuperColumnStatic(javaField);
    }

    public static boolean isSuperColumnStatic(String javaField) {
        return SUPER_COLUMN_NAMES.contains(javaField);
    }
}
