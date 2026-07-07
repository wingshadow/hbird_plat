package com.hbird.framework.base;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Assert;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hbird.common.mybatis.BaseMapperX;
import com.hbird.common.utils.StreamUtils;
import lombok.var;
import org.apache.commons.collections4.ListUtils;
import org.springframework.lang.Nullable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.io.Serializable;
import java.lang.reflect.Field;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @program: bee_dev_plat
 * @description:
 * @author: zhb
 * @create: 2025-09-25 10:26
 */
public class BaseServiceImpl<M extends BaseMapperX<T>, T> extends ServiceImpl<M, T> implements BaseService<T> {

    @Override
    public boolean existById(Serializable id) {
        return Objects.nonNull(getById(id));
    }

    @Override
    public <R> boolean existByColumn(SFunction<T, R> column, @Nullable R value) {
        Assert.notNull(column, "column 不可为空");
        if (value == null) {
            return lambdaQuery().isNull(column).exists();
        }
        return lambdaQuery().eq(column, value).exists();
    }

    @Override
    public <R> List<R> listColumnValue(SFunction<T, R> column) {
        Assert.notNull(column, "column 不可为空");
        return lambdaQuery().select(column).list()
                .stream()
                .map(column)
                .collect(java.util.stream.Collectors.toList());
    }

    @Override
    public <R> List<R> listUniqueColumnValue(SFunction<T, R> column) {
        Assert.notNull(column, "column 不可为空");
        return lambdaQuery().select(column).list()
                .stream()
                .map(column)
                .distinct()
                .collect(java.util.stream.Collectors.toList());
    }

    @Override
    public <R> List<T> listByColumnValues(SFunction<T, R> column, Collection<R> values) {
        Assert.notNull(column, "column 不可为空");
        if (values == null || values.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        return lambdaQuery().in(column, values).list();
    }

    @Override
    public <R> boolean updateByField(SFunction<T, R> fieldFunc, Object value, T updateObj) {
        Assert.notNull(fieldFunc, "fieldFunc 不可为空");
        Assert.notNull(updateObj, "updateObj 不可为空");
        LambdaUpdateWrapper<T> wrapper = Wrappers.lambdaUpdate();
        wrapper.eq(fieldFunc, value);
        return update(updateObj, wrapper);
    }

    @Override
    public boolean updateByWrapper(T updateObj, Wrapper<T> updateWrapper) {
        Assert.notNull(updateObj, "updateObj 不可为空");
        Assert.notNull(updateWrapper, "updateWrapper 不可为空");
        return update(updateObj, updateWrapper);
    }

    @Override
    public <R> boolean removeByColumnValue(SFunction<T, R> column, @Nullable R value) {
        Assert.notNull(column, "column 不可为空");
        LambdaUpdateWrapper<T> wrapper = Wrappers.lambdaUpdate();
        if (value == null) {
            wrapper.isNull(column);
        } else {
            wrapper.eq(column, value);
        }
        return remove(wrapper);
    }
}