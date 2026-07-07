package com.hbird.generator.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.hbird.common.exception.ServiceException;
import com.hbird.common.utils.StringUtils;
import com.hbird.generator.config.GenConfig;
import com.hbird.generator.domain.GenTable;
import com.hbird.generator.domain.GenTableColumn;
import com.hbird.generator.mapper.GenTableColumnMapper;
import com.hbird.generator.mapper.GenTableMapper;
import com.hbird.generator.service.IGenTableService;
import com.hbird.generator.util.GenUtils;
import com.hbird.generator.util.VelocityInitializer;
import com.hbird.generator.util.VelocityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.apache.velocity.Template;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.Velocity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 代码生成 Service实现
 *
 * @author zhb
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GenTableServiceImpl implements IGenTableService {

    private final GenTableMapper      genTableMapper;
    private final GenTableColumnMapper genTableColumnMapper;
    private final GenConfig            genConfig;

    // ─── 查询 ──────────────────────────────────────────────

    @Override
    public GenTable selectGenTableById(Long id) {
        GenTable genTable = genTableMapper.selectGenTableById(id);
        fillColumns(genTable);
        setTableFromOptions(genTable);
        return genTable;
    }

    @Override
    public List<GenTable> selectGenTableList(GenTable genTable) {
        return genTableMapper.selectGenTableList(genTable);
    }

    @Override
    public List<GenTable> selectDbTableList(GenTable genTable) {
        return genTableMapper.selectDbTableList(genTable);
    }

    @Override
    public List<GenTable> selectDbTableListByNames(String[] tableNames) {
        return genTableMapper.selectDbTableListByNames(tableNames);
    }

    @Override
    public List<GenTable> selectGenTableAll() {
        return genTableMapper.selectGenTableAll();
    }

    // ─── 修改 / 删除 ───────────────────────────────────────

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateGenTable(GenTable genTable) {
        String options = JSON.toJSONString(genTable.getParams());
        genTable.setOptions(options);
        int row = genTableMapper.updateGenTable(genTable);
        if (row > 0) {
            for (GenTableColumn column : genTable.getColumns()) {
                genTableColumnMapper.updateGenTableColumn(column);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteGenTableByIds(Long[] tableIds) {
        genTableMapper.deleteGenTableByIds(tableIds);
        genTableColumnMapper.deleteGenTableColumnByIds(tableIds);
    }

    @Override
    public boolean createTable(String sql) {
        return genTableMapper.createTable(sql) == 0;
    }

    // ─── 导入 ──────────────────────────────────────────────

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void importGenTable(List<GenTable> tableList, String operName) {
        try {
            for (GenTable table : tableList) {
                GenUtils.initTable(table, operName, genConfig);
                int row = genTableMapper.insert(table);
                if (row > 0) {
                    List<GenTableColumn> columns = genTableColumnMapper.selectDbTableColumnsByName(table.getTableName());
                    for (GenTableColumn column : columns) {
                        GenUtils.initColumnField(column, table);
                        genTableColumnMapper.insert(column);
                    }
                }
            }
        } catch (Exception e) {
            throw new ServiceException("导入失败：" + e.getMessage());
        }
    }

    // ─── 预览 ──────────────────────────────────────────────

    @Override
    public Map<String, String> previewCode(Long tableId) {
        Map<String, String> dataMap = new LinkedHashMap<>();
        GenTable table = genTableMapper.selectGenTableById(tableId);
        fillColumns(table);
        setSubTable(table);
        setPkColumn(table);
        VelocityInitializer.initVelocity();

        VelocityContext context = VelocityUtils.prepareContext(table, genConfig);
        List<String> templates = VelocityUtils.getTemplateList(table.getTplCategory());
        for (String template : templates) {
            StringWriter sw = new StringWriter();
            Template tpl = Velocity.getTemplate(template, "UTF-8");
            tpl.merge(context, sw);
            dataMap.put(template, sw.toString());
        }
        return dataMap;
    }

    // ─── 下载（zip） ───────────────────────────────────────

    @Override
    public byte[] downloadCode(String tableName) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ZipOutputStream zip = new ZipOutputStream(out);
        generatorCode(tableName, zip);
        IOUtils.closeQuietly(zip);
        return out.toByteArray();
    }

    @Override
    public byte[] downloadCode(String[] tableNames) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ZipOutputStream zip = new ZipOutputStream(out);
        for (String tableName : tableNames) {
            generatorCode(tableName, zip);
        }
        IOUtils.closeQuietly(zip);
        return out.toByteArray();
    }

    // ─── 生成到本地 ────────────────────────────────────────

    @Override
    public void generatorCode(String tableName) {
        GenTable table = genTableMapper.selectGenTableByName(tableName);
        fillColumns(table);
        setSubTable(table);
        setPkColumn(table);
        VelocityInitializer.initVelocity();

        VelocityContext context = VelocityUtils.prepareContext(table, genConfig);
        List<String> templates = VelocityUtils.getTemplateList(table.getTplCategory());
        for (String template : templates) {
            if (template.contains("sql.vm")) {
                continue; // sql 不写入本地
            }
            StringWriter sw = new StringWriter();
            Template tpl = Velocity.getTemplate(template, "UTF-8");
            tpl.merge(context, sw);
            try {
                String path = getGenPath(table, template);
                FileUtils.writeStringToFile(new File(path), sw.toString(), "UTF-8");
            } catch (IOException e) {
                throw new ServiceException("渲染模板失败，表名：" + table.getTableName());
            }
        }
    }

    // ─── 同步字段 ──────────────────────────────────────────

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void synchDb(String tableName) {
        GenTable table = genTableMapper.selectGenTableByName(tableName);
        fillColumns(table);
        List<GenTableColumn> tableColumns  = table.getColumns();
        Map<String, GenTableColumn> colMap = tableColumns.stream()
                .collect(Collectors.toMap(GenTableColumn::getColumnName, Function.identity()));

        List<GenTableColumn> dbColumns = genTableColumnMapper.selectDbTableColumnsByName(tableName);
        if (StringUtils.isEmpty(dbColumns)) {
            throw new ServiceException("同步失败，原表结构不存在");
        }
        List<String> dbColumnNames = dbColumns.stream()
                .map(GenTableColumn::getColumnName).collect(Collectors.toList());

        dbColumns.forEach(col -> {
            GenUtils.initColumnField(col, table);
            if (colMap.containsKey(col.getColumnName())) {
                GenTableColumn prev = colMap.get(col.getColumnName());
                col.setColumnId(prev.getColumnId());
                if (col.isList()) {
                    col.setDictType(prev.getDictType());
                    col.setQueryType(prev.getQueryType());
                }
                if (StringUtils.isNotEmpty(prev.getIsRequired()) && !col.isPk()
                        && (col.isInsert() || col.isEdit())) {
                    col.setIsRequired(prev.getIsRequired());
                    col.setHtmlType(prev.getHtmlType());
                }
                genTableColumnMapper.updateGenTableColumn(col);
            } else {
                genTableColumnMapper.insertGenTableColumn(col);
            }
        });

        // 删除数据库中已不存在的字段
        List<GenTableColumn> delCols = tableColumns.stream()
                .filter(c -> !dbColumnNames.contains(c.getColumnName()))
                .collect(Collectors.toList());
        if (!delCols.isEmpty()) {
            genTableColumnMapper.deleteGenTableColumns(delCols);
        }
    }

    // ─── 校验 ──────────────────────────────────────────────

    @Override
    public void validateEdit(GenTable genTable) {
        if ("tree".equals(genTable.getTplCategory())) {
            JSONObject obj = JSON.parseObject(JSON.toJSONString(genTable.getParams()));
            if (StringUtils.isEmpty(obj.getString("treeCode"))) {
                throw new ServiceException("树编码字段不能为空");
            }
            if (StringUtils.isEmpty(obj.getString("treeParentCode"))) {
                throw new ServiceException("树父编码字段不能为空");
            }
            if (StringUtils.isEmpty(obj.getString("treeName"))) {
                throw new ServiceException("树名称字段不能为空");
            }
        } else if ("sub".equals(genTable.getTplCategory())) {
            if (StringUtils.isEmpty(genTable.getSubTableName())) {
                throw new ServiceException("关联子表的表名不能为空");
            }
            if (StringUtils.isEmpty(genTable.getSubTableFkName())) {
                throw new ServiceException("子表关联的外键名不能为空");
            }
        }
    }

    // ─── 私有辅助 ──────────────────────────────────────────

    private void generatorCode(String tableName, ZipOutputStream zip) {
        GenTable table = genTableMapper.selectGenTableByName(tableName);
        fillColumns(table);
        setSubTable(table);
        setPkColumn(table);
        VelocityInitializer.initVelocity();

        VelocityContext context = VelocityUtils.prepareContext(table, genConfig);
        List<String> templates = VelocityUtils.getTemplateList(table.getTplCategory());
        for (String template : templates) {
            StringWriter sw = new StringWriter();
            Template tpl = Velocity.getTemplate(template, "UTF-8");
            tpl.merge(context, sw);
            try {
                zip.putNextEntry(new ZipEntry(VelocityUtils.getFileName(template, table)));
                IOUtils.write(sw.toString(), zip, "UTF-8");
                IOUtils.closeQuietly(sw);
                zip.flush();
                zip.closeEntry();
            } catch (IOException e) {
                log.error("渲染模板失败，表名：{}", table.getTableName(), e);
            }
        }
    }

    private void setPkColumn(GenTable table) {
        for (GenTableColumn col : table.getColumns()) {
            if (col.isPk()) { table.setPkColumn(col); break; }
        }
        if (table.getPkColumn() == null && !table.getColumns().isEmpty()) {
            table.setPkColumn(table.getColumns().get(0));
        }
        if ("sub".equals(table.getTplCategory()) && table.getSubTable() != null) {
            for (GenTableColumn col : table.getSubTable().getColumns()) {
                if (col.isPk()) { table.getSubTable().setPkColumn(col); break; }
            }
            if (table.getSubTable().getPkColumn() == null && !table.getSubTable().getColumns().isEmpty()) {
                table.getSubTable().setPkColumn(table.getSubTable().getColumns().get(0));
            }
        }
    }

    private void setSubTable(GenTable table) {
        if (StringUtils.isNotEmpty(table.getSubTableName())) {
            table.setSubTable(genTableMapper.selectGenTableByName(table.getSubTableName()));
        }
    }

    /**
     * 填充表的列信息
     * selectGenTableByName / selectGenTableById 只查主表，不含列信息
     * 所有需要 columns 的场景（代码生成、预览、同步）必须先调此方法
     */
    private void fillColumns(GenTable table) {
        if (table == null) {
            return;
        }
        List<GenTableColumn> columns = genTableColumnMapper
                .selectGenTableColumnListByTableId(table.getTableId());
        table.setColumns(columns);
    }

    private void setTableFromOptions(GenTable table) {
        if (StringUtils.isEmpty(table.getOptions())) {
            return;
        }
        JSONObject obj = JSON.parseObject(table.getOptions());
        if (obj == null) {
            return;
        }
        table.setSubTableName(obj.getString("subTableName"));
        table.setSubTableFkName(obj.getString("subTableFkName"));
    }

    private static String getGenPath(GenTable table, String template) {
        String genPath = table.getGenPath();
        if ("/".equals(genPath)) {
            return System.getProperty("user.dir") + File.separator + "src"
                    + File.separator + VelocityUtils.getFileName(template, table);
        }
        return genPath + File.separator + VelocityUtils.getFileName(template, table);
    }
}