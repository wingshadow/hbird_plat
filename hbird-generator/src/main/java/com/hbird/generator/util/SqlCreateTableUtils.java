package com.hbird.generator.util;

import com.hbird.generator.service.IGenTableService;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
/**
 * @program: gas_watch_plat
 * @description:
 * @author: zhb
 * @create: 2025-08-15 15:52
 */
public class SqlCreateTableUtils {

    // 匹配 CREATE TABLE 表名
    private static final Pattern CREATE_TABLE_NAME_PATTERN =
            Pattern.compile("(?i)CREATE\\s+TABLE\\s+`?([a-zA-Z0-9_]+)`?");

    /**
     * 匹配完整 CREATE TABLE 语句（含跨行）
     */
    private static final Pattern CREATE_TABLE_SQL_PATTERN =
            Pattern.compile("(?i)(CREATE\\s+TABLE\\s+`?[a-zA-Z0-9_]+`?[^;]*;)", Pattern.DOTALL);

    public static List<String> executeSqlAndGetTableNames(String sql, IGenTableService genTableService) {
        List<String> tableNames = new ArrayList<>();

        // 找到所有 CREATE TABLE 语句
        Matcher sqlMatcher = CREATE_TABLE_SQL_PATTERN.matcher(sql);
        while (sqlMatcher.find()) {
            String createTableSql = sqlMatcher.group(1).trim();

            // 提取表名
            Matcher nameMatcher = CREATE_TABLE_NAME_PATTERN.matcher(createTableSql);
            if (nameMatcher.find()) {
                String tableName = nameMatcher.group(1);

                // 调用建表逻辑
                if (genTableService.createTable(createTableSql)) {
                    tableNames.add(tableName);
                }
            }
        }

        return tableNames;
    }

    /**
     * 模拟建表执行逻辑（真实项目中用 JDBC 或 MyBatis 执行）
     */
    private static class genTableService {
        static boolean createTable(String sql) {
            System.out.println("执行SQL:\n" + sql + "\n");
            return true; // 模拟成功
        }
    }
}

