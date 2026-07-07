package com.hbird.framework.handler;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.http.HttpStatus;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.hbird.common.core.domain.BaseEntity;
import com.hbird.common.core.domain.model.LoginUser;
import com.hbird.common.exception.ServiceException;
import com.hbird.common.utils.SecurityUtils;
import com.hbird.common.utils.StringUtils;
import org.apache.ibatis.reflection.MetaObject;

import java.util.Date;

import static com.hbird.framework.datasource.DynamicDataSourceContextHolder.log;

/**
 * @program: gas_watch_plat
 * @description:
 * @author: zhb
 * @create: 2025-08-18 14:05
 */
public class FillMetaObjectHandler implements MetaObjectHandler {
    @Override
    public void insertFill(MetaObject metaObject) {
        String userName = getLoginUsername();
        // 插入时填充
        this.strictInsertFill(metaObject, "createTime", Date.class, new Date());
        this.strictInsertFill(metaObject, "updateTime", Date.class, new Date());

        // 如果你有登录用户，可以从 SecurityUtils / Sa-Token 获取
        this.strictInsertFill(metaObject, "createBy", String.class,
                StringUtils.isNotBlank(userName) ? userName : "system");
        this.strictInsertFill(metaObject, "updateBy", String.class,
                StringUtils.isNotBlank(userName) ? userName : "system");
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        String userName = getLoginUsername();
        // 更新时填充
        this.strictUpdateFill(metaObject, "updateTime", Date.class, new Date());
        this.strictUpdateFill(metaObject, "updateBy", String.class,
                StringUtils.isNotBlank(userName) ? userName : "system");
    }

    /**
     * 获取登录用户名
     */
    private String getLoginUsername() {
        LoginUser loginUser;
        try {
            loginUser = SecurityUtils.getLoginUser();
        } catch (Exception e) {
            log.warn("自动注入警告 => 用户未登录");
            return null;
        }
        return ObjectUtil.isNotNull(loginUser) ? loginUser.getUsername() : "system";
    }
}
