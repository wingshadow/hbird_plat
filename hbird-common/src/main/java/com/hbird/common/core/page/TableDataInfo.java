package com.hbird.common.core.page;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.http.HttpStatus;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hbird.common.mybatis.utils.DefUtil;
import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 表格分页数据对象
 *
 * @author ruoyi
 */
@Data
public class TableDataInfo<T> implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 总记录数
     */
    private long total;

    /**
     * 列表数据
     */
    private List<T> rows;

    /**
     * 消息状态码
     */
    private int code;

    /**
     * 消息内容
     */
    private String msg;

    /**
     * 表格数据对象
     */
    public TableDataInfo() {
    }

    /**
     * 分页
     *
     * @param list  列表数据
     * @param total 总记录数
     */
    public TableDataInfo(List<T> list, long total) {
        this.rows = list;
        this.total = total;
    }

    public static <T> TableDataInfo<T> build(IPage<T> page) {
        TableDataInfo<T> rspData = new TableDataInfo<>();
        rspData.setCode(HttpStatus.HTTP_OK);
        rspData.setMsg("查询成功");
        rspData.setRows(page.getRecords());
        rspData.setTotal(page.getTotal());
        return rspData;
    }

    public static <T> TableDataInfo<T> build(List<T> list) {
        TableDataInfo<T> rspData = new TableDataInfo<>();
        rspData.setCode(HttpStatus.HTTP_OK);
        rspData.setMsg("查询成功");
        rspData.setRows(list);
        rspData.setTotal(list.size());
        return rspData;
    }

    public static <T> TableDataInfo<T> build() {
        TableDataInfo<T> rspData = new TableDataInfo<>();
        rspData.setCode(HttpStatus.HTTP_OK);
        rspData.setMsg("查询成功");
        return rspData;
    }

    public static <R, T> TableDataInfo<R> build(TableDataInfo<T> tableDataInfo, Class<R> type) {
        return build(tableDataInfo, t -> BeanUtil.toBean(t, type));
    }

    public static <R, T> TableDataInfo<R> build(IPage<T> page, Class<R> type) {
        TableDataInfo tableDataInfo = build(page);
        return build(tableDataInfo, t -> BeanUtil.toBean(t, type));
    }

    public static <R, T> TableDataInfo<R> build(TableDataInfo<T> tableDataInfo, Function<T, R> function) {
        TableDataInfo<R> rspData = new TableDataInfo<>();
        rspData.setCode(tableDataInfo.getCode());
        rspData.setMsg(tableDataInfo.getMsg());
        rspData.setRows(DefUtil.def(tableDataInfo.getRows()).stream().map(function).collect(Collectors.toList()));
        rspData.setTotal(tableDataInfo.getTotal());
        return rspData;
    }

    public static <R, T> TableDataInfo<R> build(IPage<T> page, Function<T, R> function) {
        IPage<R> result = new Page<>();
        result.setPages(page.getPages());
        result.setSize(page.getSize());
        result.setCurrent(page.getCurrent());
        result.setTotal(page.getTotal());
        result.setRecords(page.getRecords().stream().map(function).collect(Collectors.toList()));
        return TableDataInfo.build(result);
    }
}
