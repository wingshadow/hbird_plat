package com.hbird.generator.controller;

import cn.hutool.core.convert.Convert;
import com.hbird.common.annotation.Log;
import com.hbird.common.core.controller.BaseController;
import com.hbird.common.core.domain.AjaxResult;
import com.hbird.common.core.page.TableDataInfo;
import com.hbird.common.enums.BusinessType;
import com.hbird.common.utils.SecurityUtils;
import com.hbird.generator.config.GenConfig;
import com.hbird.generator.domain.GenTable;
import com.hbird.generator.domain.GenTableColumn;
import com.hbird.generator.service.IGenTableColumnService;
import com.hbird.generator.service.IGenTableService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.io.IOUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.hbird.common.utils.PageUtils.startPage;

/**
 * 代码生成 Controller
 *
 * @author zhb
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/tool/gen")
public class GenController extends BaseController {

    private final IGenTableService genTableService;
    private final IGenTableColumnService genTableColumnService;
    private final GenConfig genConfig;

    // ─── 查询 ──────────────────────────────────────────────

    /** 查询已导入的表列表 */
    @PreAuthorize("@ss.hasPermi('tool:gen:list')")
    @GetMapping("/list")
    public TableDataInfo genList(GenTable genTable) {
        startPage();
        List<GenTable> list = genTableService.selectGenTableList(genTable);
        return getDataTable(list);
    }

    /** 获取表详情（含字段列表） */
    @PreAuthorize("@ss.hasPermi('tool:gen:query')")
    @GetMapping("/{tableId}")
    public AjaxResult getInfo(@PathVariable Long tableId) {
        GenTable table = genTableService.selectGenTableById(tableId);
        List<GenTable> tables = genTableService.selectGenTableAll();
        List<GenTableColumn> columns = genTableColumnService.selectGenTableColumnListByTableId(tableId);
        Map<String, Object> map = new HashMap<>(4);
        map.put("info",   table);
        map.put("rows",   columns);
        map.put("tables", tables);
        return success(map);
    }

    /** 查询数据库中未导入的表列表 */
    @PreAuthorize("@ss.hasPermi('tool:gen:list')")
    @GetMapping("/db/list")
    public TableDataInfo dataList(GenTable genTable) {
        startPage();
        List<GenTable> list = genTableService.selectDbTableList(genTable);
        return getDataTable(list);
    }

    /** 查询表字段列表 */
    @PreAuthorize("@ss.hasPermi('tool:gen:list')")
    @GetMapping("/column/{tableId}")
    public TableDataInfo columnList(Long tableId) {
        TableDataInfo dataInfo = new TableDataInfo();
        List<GenTableColumn> list = genTableColumnService.selectGenTableColumnListByTableId(tableId);
        dataInfo.setRows(list);
        dataInfo.setTotal(list.size());
        return dataInfo;
    }

    /** 获取当前多项目包路径配置（方便前端展示选项） */
    @PreAuthorize("@ss.hasPermi('tool:gen:query')")
    @GetMapping("/projects")
    public AjaxResult projects() {
        return success(genConfig.getProjects());
    }

    // ─── 导入 / 创建 ───────────────────────────────────────

    /**
     * 导入数据库表结构
     * 支持 project 参数切换包路径，permPrefix 参数覆盖权限前缀
     */
    @PreAuthorize("@ss.hasPermi('tool:gen:import')")
    @Log(title = "代码生成", businessType = BusinessType.IMPORT)
    @PostMapping("/importTable")
    public AjaxResult importTableSave(
            String tables,
            @RequestParam(required = false) String project,
            @RequestParam(required = false) String permPrefix) {
        String[] tableNames = Convert.toStrArray(tables);
        List<GenTable> tableList = genTableService.selectDbTableListByNames(tableNames);
        // 将 project / permPrefix 透传到每张表
        if (StringUtils.hasText(project) || StringUtils.hasText(permPrefix)) {
            tableList.forEach(t -> {
                if (StringUtils.hasText(project)) {
                    t.setProject(project);
                }
                if (StringUtils.hasText(permPrefix)) {
                    t.setPermPrefix(permPrefix);
                }
            });
        }
        genTableService.importGenTable(tableList, SecurityUtils.getUsername());
        return success();
    }

    /** 通过 SQL 直接建表并导入 */
    @PreAuthorize("@ss.hasRole('admin')")
    @Log(title = "创建表", businessType = BusinessType.OTHER)
    @PostMapping("/createTable")
    public AjaxResult createTableSave(String sql) {
        try {
            // SqlCreateTableUtils 直接复用原有实现
            List<String> tableNames = com.hbird.generator.util.SqlCreateTableUtils
                    .executeSqlAndGetTableNames(sql, genTableService);
            List<GenTable> tableList = genTableService.selectDbTableListByNames(
                    tableNames.toArray(new String[0]));
            genTableService.importGenTable(tableList, SecurityUtils.getUsername());
            return success();
        } catch (Exception e) {
            logger.error(e.getMessage(), e);
            return AjaxResult.error("创建表结构异常：" + e.getMessage());
        }
    }

    // ─── 修改 / 删除 ───────────────────────────────────────

    @PreAuthorize("@ss.hasPermi('tool:gen:edit')")
    @Log(title = "代码生成", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult editSave(@Validated @RequestBody GenTable genTable) {
        genTableService.validateEdit(genTable);
        genTableService.updateGenTable(genTable);
        return success();
    }

    @PreAuthorize("@ss.hasPermi('tool:gen:remove')")
    @Log(title = "代码生成", businessType = BusinessType.DELETE)
    @DeleteMapping("/{tableIds}")
    public AjaxResult remove(@PathVariable Long[] tableIds) {
        genTableService.deleteGenTableByIds(tableIds);
        return success();
    }

    // ─── 生成 / 预览 ───────────────────────────────────────

    @PreAuthorize("@ss.hasPermi('tool:gen:preview')")
    @GetMapping("/preview/{tableId}")
    public AjaxResult preview(@PathVariable Long tableId) throws IOException {
        Map<String, String> dataMap = genTableService.previewCode(tableId);
        return success(dataMap);
    }

    /** 下载 zip（单表） */
    @PreAuthorize("@ss.hasPermi('tool:gen:code')")
    @Log(title = "代码生成", businessType = BusinessType.GENCODE)
    @GetMapping("/download/{tableName}")
    public void download(HttpServletResponse response,
                         @PathVariable String tableName) throws IOException {
        byte[] data = genTableService.downloadCode(tableName);
        writeZip(response, data, tableName + ".zip");
    }

    /** 批量下载 zip */
    @PreAuthorize("@ss.hasPermi('tool:gen:code')")
    @Log(title = "代码生成", businessType = BusinessType.GENCODE)
    @GetMapping("/batchGenCode")
    public void batchGenCode(HttpServletResponse response, String tables) throws IOException {
        String[] tableNames = Convert.toStrArray(tables);
        byte[] data = genTableService.downloadCode(tableNames);
        writeZip(response, data, "codes.zip");
    }

    /** 生成到本地路径 */
    @PreAuthorize("@ss.hasPermi('tool:gen:code')")
    @Log(title = "代码生成", businessType = BusinessType.GENCODE)
    @GetMapping("/genCode/{tableName}")
    public AjaxResult genCode(@PathVariable String tableName) {
        if (!genConfig.isAllowOverwrite()) {
            return AjaxResult.error("系统配置不允许覆盖本地文件");
        }
        genTableService.generatorCode(tableName);
        return success();
    }

    /** 同步数据库字段 */
    @PreAuthorize("@ss.hasPermi('tool:gen:edit')")
    @Log(title = "代码生成", businessType = BusinessType.UPDATE)
    @GetMapping("/synchDb/{tableName}")
    public AjaxResult synchDb(@PathVariable String tableName) {
        genTableService.synchDb(tableName);
        return success();
    }

    // ─── 私有 ──────────────────────────────────────────────

    private void writeZip(HttpServletResponse response, byte[] data, String filename) throws IOException {
        response.reset();
        response.addHeader("Access-Control-Allow-Origin", "*");
        response.addHeader("Access-Control-Expose-Headers", "Content-Disposition");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        response.addHeader("Content-Length", String.valueOf(data.length));
        response.setContentType("application/octet-stream; charset=UTF-8");
        IOUtils.write(data, response.getOutputStream());
    }
}
