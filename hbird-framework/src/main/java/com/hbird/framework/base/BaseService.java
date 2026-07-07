package com.hbird.framework.base;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.service.IService;
import org.springframework.lang.Nullable;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

/**
 * @program: bee_dev_plat
 * @description:
 * @author: zhb
 * @create: 2025-09-25 10:25
 */
public interface BaseService<T> extends IService<T> {

    /**
     * 判断ID是否存在
     */
    boolean existById(Serializable id);

    /**
     * 根据指定字段和值判断是否存在
     */
    <R> boolean existByColumn(SFunction<T, R> column, @Nullable R value);

    /**
     * 查询指定字段的所有值（可能重复）
     */
    <R> List<R> listColumnValue(SFunction<T, R> column);

    /**
     * 查询指定字段的唯一值
     */
    <R> List<R> listUniqueColumnValue(SFunction<T, R> column);

    /**
     * 根据字段查询集合
     */
    <R> List<T> listByColumnValues(SFunction<T, R> column, Collection<R> values);

    /**
     * 根据字段更新
     */
    <R> boolean updateByField(SFunction<T, R> fieldFunc, Object value, T updateObj);

    /**
     * 多条件更新
     */
    boolean updateByWrapper(T updateObj, Wrapper<T> updateWrapper);

    /**
     * 删除指定字段匹配的记录
     */
    <R> boolean removeByColumnValue(SFunction<T, R> column, @Nullable R value);
}
