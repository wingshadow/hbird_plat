package com.hbird.generator.util;

import com.hbird.generator.config.GenConfig;
import com.hbird.generator.domain.GenTable;
import com.hbird.generator.domain.GenTableColumn;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.List;

/**
 * 代码生成工具类
 *
 * @author zhb
 */
public class GenUtils {

    // 不参与编辑的字段
    private static final List<String> NOT_EDIT = Arrays.asList(
            "id", "create_by", "creator", "create_time",
            "update_by", "updater", "update_time",
            "del_flag", "deleted", "submit_time", "tenant_id");

    // 不参与列表显示的字段
    private static final List<String> NOT_LIST = Arrays.asList(
            "id", "create_by", "creator", "create_time",
            "update_by", "updater", "update_time",
            "del_flag", "deleted", "submit_time", "tenant_id", "remark");

    // 不参与查询的字段
    private static final List<String> NOT_QUERY = Arrays.asList(
            "id", "create_by", "creator", "create_time",
            "update_by", "updater", "update_time",
            "del_flag", "deleted", "submit_time", "tenant_id", "remark", "sort");

    public static void initTable(GenTable genTable, String operName, GenConfig config) {
        String tableName = genTable.getTableName();
        genTable.setClassName(convertClassName(tableName, config));
        genTable.setPackageName(config.getPackageName(genTable.getProject()));
        genTable.setModuleName(getModuleName(config.getPackageName(genTable.getProject())));
        genTable.setBusinessName(getBusinessName(tableName, config));
        genTable.setFunctionName(replaceText(genTable.getTableComment()));
        genTable.setFunctionAuthor(config.getAuthor());
        genTable.setCreateBy(operName);
        genTable.setTplCategory("crud");
    }

    public static void initColumnField(GenTableColumn column, GenTable table) {
        String columnName = column.getColumnName();
        String dataType   = getDbType(column.getColumnType());

        column.setTableId(table.getTableId());
        column.setCreateBy(table.getCreateBy());
        column.setJavaField(toCamelCase(columnName));
        column.setQueryType("EQ");

        if (isStringType(dataType)) {
            int len = getColumnLength(column.getColumnType());
            column.setJavaType("String");
            column.setHtmlType(len >= 500 || isTextType(dataType) ? "textarea" : "input");
        } else if (isTimeType(dataType)) {
            column.setJavaType("Date");
            column.setHtmlType("datetime");
        } else if (isNumberType(dataType)) {
            column.setHtmlType("input");
            String[] parts = getNumberPrecision(column.getColumnType());
            if (parts != null && parts.length == 2 && Integer.parseInt(parts[1].trim()) > 0) {
                column.setJavaType("BigDecimal");
            } else if (parts != null && parts.length == 1 && Integer.parseInt(parts[0].trim()) <= 10) {
                column.setJavaType("Integer");
            } else {
                column.setJavaType("Long");
            }
        } else {
            column.setJavaType("String");
            column.setHtmlType("input");
        }

        column.setIsInsert("1");

        if (!NOT_EDIT.contains(columnName) && !column.isPk()) {
            column.setIsEdit("1");
        }
        if (!NOT_LIST.contains(columnName) && !column.isPk()) {
            column.setIsList("1");
        }
        if (!NOT_QUERY.contains(columnName) && !column.isPk()) {
            column.setIsQuery("1");
        }
        if (columnName.endsWith("_name") || columnName.endsWith("_title")) {
            column.setQueryType("LIKE");
        }
        if ("NO".equalsIgnoreCase(column.getIsRequired()) && !column.isPk()) {
            column.setIsRequired("1");
        }
    }

    public static String convertClassName(String tableName, GenConfig config) {
        String name = tableName;
        if (config.isAutoRemovePre() && StringUtils.hasText(config.getTablePrefix())) {
            for (String prefix : config.getTablePrefix().split(",")) {
                prefix = prefix.trim();
                if (name.startsWith(prefix)) {
                    name = name.substring(prefix.length());
                    break;
                }
            }
        }
        return toPascalCase(name);
    }

    public static String getModuleName(String packageName) {
        int idx = packageName.lastIndexOf(".");
        return idx >= 0 ? packageName.substring(idx + 1) : packageName;
    }

    public static String getBusinessName(String tableName, GenConfig config) {
        String name = tableName;
        if (config.isAutoRemovePre() && StringUtils.hasText(config.getTablePrefix())) {
            for (String prefix : config.getTablePrefix().split(",")) {
                prefix = prefix.trim();
                if (name.startsWith(prefix)) {
                    name = name.substring(prefix.length());
                    break;
                }
            }
        }
        return name.replace("_", "-");
    }

    private static String replaceText(String text) {
        if (!StringUtils.hasText(text)) {
            return "";
        }
        return text.replaceAll("(?:表|对象)$", "");
    }

    public static String toPascalCase(String str) {
        if (!StringUtils.hasText(str)) {
            return str;
        }
        StringBuilder sb = new StringBuilder();
        boolean upper = true;
        for (char c : str.toCharArray()) {
            if (c == '_') { upper = true; }
            else if (upper) { sb.append(Character.toUpperCase(c)); upper = false; }
            else { sb.append(c); }
        }
        return sb.toString();
    }

    public static String toCamelCase(String str) {
        if (!StringUtils.hasText(str)) {
            return str;
        }
        String pascal = toPascalCase(str);
        return pascal.substring(0, 1).toLowerCase() + pascal.substring(1);
    }

    private static final List<String> STRING_TYPES  = Arrays.asList("char", "varchar", "nvarchar", "enum");
    private static final List<String> TEXT_TYPES    = Arrays.asList("tinytext", "text", "mediumtext", "longtext");
    private static final List<String> TIME_TYPES    = Arrays.asList("datetime", "time", "date", "timestamp");
    private static final List<String> NUMBER_TYPES  = Arrays.asList(
            "tinyint", "smallint", "mediumint", "int", "integer",
            "bigint", "float", "double", "decimal", "numeric");

    public static String getDbType(String columnType) {
        if (!StringUtils.hasText(columnType)) {
            return "";
        }
        int idx = columnType.indexOf("(");
        return idx > 0 ? columnType.substring(0, idx).toLowerCase() : columnType.toLowerCase();
    }

    public static boolean isStringType(String type) { return STRING_TYPES.contains(type); }
    public static boolean isTextType(String type)   { return TEXT_TYPES.contains(type);   }
    public static boolean isTimeType(String type)   { return TIME_TYPES.contains(type);   }
    public static boolean isNumberType(String type) { return NUMBER_TYPES.contains(type); }

    public static int getColumnLength(String columnType) {
        try {
            String inner = columnType.substring(columnType.indexOf("(") + 1, columnType.indexOf(")"));
            return Integer.parseInt(inner.split(",")[0].trim());
        } catch (Exception e) { return 0; }
    }

    public static String[] getNumberPrecision(String columnType) {
        try {
            String inner = columnType.substring(columnType.indexOf("(") + 1, columnType.indexOf(")"));
            return inner.split(",");
        } catch (Exception e) { return null; }
    }
}
