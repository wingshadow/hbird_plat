package com.hbird.generator.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.hbird.generator.config.GenConfig;
import com.hbird.generator.domain.GenTable;
import com.hbird.generator.domain.GenTableColumn;
import org.apache.velocity.VelocityContext;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.*;

/**
 * Velocity 模板变量工具类
 * 主要改进：
 * 1. import 路径全部修正为标准 com.hbird.xxx.yyy 格式
 * 2. packageName 支持多项目动态切换
 * 3. 权限前缀（work / iot）可按表配置
 * 4. 模板变量与实际项目规范对齐
 *
 * @author zhb
 */
public class VelocityUtils {

    private static final String PROJECT_PATH = "main/java";
    private static final String MYBATIS_PATH = "main/resources/mapper";

    /**
     * 构建模板上下文
     */
    public static VelocityContext prepareContext(GenTable genTable, GenConfig genConfig) {
        String moduleName   = genTable.getModuleName();
        String businessName = genTable.getBusinessName();
        String packageName  = resolvePackageName(genTable, genConfig);
        String functionName = genTable.getFunctionName();
        String tplCategory  = genTable.getTplCategory();

        // 权限前缀：优先用表级设置，其次用全局配置
        String permPrefix = StringUtils.hasText(genTable.getPermPrefix())
                ? genTable.getPermPrefix()
                : genConfig.getDefaultPermPrefix();

        VelocityContext ctx = new VelocityContext();
        ctx.put("tplCategory",       tplCategory);
        ctx.put("tableName",         genTable.getTableName());
        ctx.put("functionName",      StringUtils.hasText(functionName) ? functionName : "【请填写功能名称】");
        ctx.put("ClassName",         genTable.getClassName());
        ctx.put("className",         uncapitalize(genTable.getClassName()));
        ctx.put("moduleName",        moduleName);
        ctx.put("BusinessName",      capitalize(businessName));
        ctx.put("businessName",      businessName);
        ctx.put("packageName",       packageName);
        ctx.put("basePackage",       getPackagePrefix(packageName));
        ctx.put("author",            genTable.getFunctionAuthor());
        ctx.put("datetime",          LocalDate.now().toString());
        ctx.put("pkColumn",          genTable.getPkColumn());
        ctx.put("importList",        getImportList(genTable));
        ctx.put("permissionPrefix",  permPrefix + ":" + businessName);
        ctx.put("columns",           genTable.getColumns());
        ctx.put("table",             genTable);
        ctx.put("dicts",             getDicts(genTable));
        ctx.put("basePackage", genConfig.getBasePackage());

        setMenuVelocityContext(ctx, genTable);
        if ("tree".equals(tplCategory)) {
            setTreeVelocityContext(ctx, genTable);
        }
        if ("sub".equals(tplCategory)) {
            setSubVelocityContext(ctx, genTable);
        }
        return ctx;
    }

    // ─── 模板列表 ──────────────────────────────────────────

    /**
     * 获取需要渲染的模板列表
     */
    public static List<String> getTemplateList(String tplCategory) {
        List<String> templates = new ArrayList<>();
        templates.add("vm/java/domain.java.vm");
        templates.add("vm/java/mapper.java.vm");
        templates.add("vm/java/service.java.vm");
        templates.add("vm/java/serviceImpl.java.vm");
        templates.add("vm/java/controller.java.vm");
        templates.add("vm/xml/mapper.xml.vm");
        templates.add("vm/sql/sql.vm");
        if ("sub".equals(tplCategory)) {
            templates.add("vm/java/sub-domain.java.vm");
        }
        return templates;
    }

    // ─── 文件名映射 ────────────────────────────────────────

    /**
     * 根据模板名计算输出文件路径
     */
    public static String getFileName(String template, GenTable genTable) {
        String packageName  = genTable.getPackageName();
        String moduleName   = genTable.getModuleName();
        String className    = genTable.getClassName();
        String businessName = genTable.getBusinessName();

        String javaPath    = PROJECT_PATH + "/" + packageName.replace(".", "/");
        String mybatisPath = MYBATIS_PATH + "/" + moduleName;

        if (template.contains("domain.java.vm")) {
            return String.format("%s/domain/%s.java", javaPath, className);
        }
        if (template.contains("sub-domain.java.vm") && "sub".equals(genTable.getTplCategory())) {
            return String.format("%s/domain/%s.java", javaPath, genTable.getSubTable().getClassName());
        }
        if (template.contains("mapper.java.vm")) {
            return String.format("%s/mapper/%sMapper.java", javaPath, className);
        }
        if (template.contains("service.java.vm")) {
            return String.format("%s/service/I%sService.java", javaPath, className);
        }
        if (template.contains("serviceImpl.java.vm")) {
            return String.format("%s/service/impl/%sServiceImpl.java", javaPath, className);
        }
        if (template.contains("controller.java.vm")) {
            return String.format("%s/controller/%sController.java", javaPath, className);
        }
        if (template.contains("mapper.xml.vm")) {
            return String.format("%s/%sMapper.xml", mybatisPath, className);
        }
        if (template.contains("sql.vm")) {
            return businessName + "Menu.sql";
        }
        return "";
    }

    // ─── 私有辅助 ──────────────────────────────────────────

    /**
     * 解析包路径：优先用表上设置的 project，其次用 genTable.packageName，最后用全局配置
     */
    private static String resolvePackageName(GenTable genTable, GenConfig genConfig) {
        if (StringUtils.hasText(genTable.getPackageName())) {
            return genTable.getPackageName();
        }
        return genConfig.getPackageName(genTable.getProject());
    }

    private static void setMenuVelocityContext(VelocityContext ctx, GenTable genTable) {
        String options = genTable.getOptions();
        if (!StringUtils.hasText(options)) {
            ctx.put("parentMenuId", "3");
            return;
        }
        JSONObject obj = JSON.parseObject(options);
        String parentMenuId = obj.containsKey("parentMenuId") ? obj.getString("parentMenuId") : "3";
        ctx.put("parentMenuId", parentMenuId);
    }

    private static void setTreeVelocityContext(VelocityContext ctx, GenTable genTable) {
        JSONObject obj = JSON.parseObject(genTable.getOptions());
        ctx.put("treeCode",       toCamelCase(obj.getString("treeCode")));
        ctx.put("treeParentCode", toCamelCase(obj.getString("treeParentCode")));
        ctx.put("treeName",       toCamelCase(obj.getString("treeName")));
        ctx.put("expandColumn",   getExpandColumn(genTable));
        if (obj.containsKey("treeParentCode")) {
            ctx.put("tree_parent_code", obj.getString("treeParentCode"));
        }
        if (obj.containsKey("treeName")) {
            ctx.put("tree_name",        obj.getString("treeName"));
        }
    }

    private static void setSubVelocityContext(VelocityContext ctx, GenTable genTable) {
        GenTable subTable   = genTable.getSubTable();
        String subClassName = subTable.getClassName();
        String subFkName    = genTable.getSubTableFkName();
        String subFkCamel   = toCamelCase(subFkName);

        ctx.put("subTable",            subTable);
        ctx.put("subTableName",        genTable.getSubTableName());
        ctx.put("subTableFkName",      subFkName);
        ctx.put("subTableFkClassName", capitalize(subFkCamel));
        ctx.put("subTableFkclassName", subFkCamel);
        ctx.put("subClassName",        subClassName);
        ctx.put("subclassName",        uncapitalize(subClassName));
        ctx.put("subImportList",       getImportList(subTable));
    }

    /**
     * 收集需要 import 的类型
     */
    public static Set<String> getImportList(GenTable genTable) {
        Set<String> imports = new LinkedHashSet<>();
        if (genTable.getSubTable() != null) {
            imports.add("java.util.List");
        }
        for (GenTableColumn col : genTable.getColumns()) {

            if ("Date".equals(col.getJavaType())) {
                imports.add("java.util.Date");
            } else if ("BigDecimal".equals(col.getJavaType())) {
                imports.add("java.math.BigDecimal");
            }
        }
        return imports;
    }

    private static String getDicts(GenTable genTable) {
        Set<String> dicts = new LinkedHashSet<>();
        collectDicts(dicts, genTable.getColumns());
        if (genTable.getSubTable() != null) {
            collectDicts(dicts, genTable.getSubTable().getColumns());
        }
        return String.join(", ", dicts);
    }

    private static void collectDicts(Set<String> dicts, List<GenTableColumn> columns) {
        for (GenTableColumn col : columns) {
            if ( StringUtils.hasText(col.getDictType())
                    && ("select".equals(col.getHtmlType()) || "radio".equals(col.getHtmlType()) || "checkbox".equals(col.getHtmlType()))) {
                dicts.add("'" + col.getDictType() + "'");
            }
        }
    }

    private static int getExpandColumn(GenTable genTable) {
        JSONObject obj      = JSON.parseObject(genTable.getOptions());
        String treeName     = obj.getString("treeName");
        int num = 0;
        for (GenTableColumn col : genTable.getColumns()) {
            if (col.isList()) {
                num++;
                if (col.getColumnName().equals(treeName)) break;
            }
        }
        return num;
    }

    public static String getPackagePrefix(String packageName) {
        int idx = packageName.lastIndexOf(".");
        return idx > 0 ? packageName.substring(0, idx) : packageName;
    }

    private static String capitalize(String str) {
        if (!StringUtils.hasText(str)) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }

    private static String uncapitalize(String str) {
        if (!StringUtils.hasText(str)) return str;
        return str.substring(0, 1).toLowerCase() + str.substring(1);
    }

    private static String toCamelCase(String str) {
        if (!StringUtils.hasText(str)) return "";
        StringBuilder sb = new StringBuilder();
        boolean nextUp = false;
        for (char c : str.toCharArray()) {
            if (c == '_') { nextUp = true; }
            else if (nextUp) { sb.append(Character.toUpperCase(c)); nextUp = false; }
            else { sb.append(c); }
        }
        return sb.toString();
    }
}
