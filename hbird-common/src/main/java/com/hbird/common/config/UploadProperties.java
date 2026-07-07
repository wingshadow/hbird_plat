package com.hbird.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @program: gas_watch_plat
 * @description:
 * @author: zhb
 * @create: 2025-12-03 08:51
 */
@Component
@ConfigurationProperties(prefix = "upload")
@Data
public class UploadProperties {

    private long maxSize;
    private List<String> imageExt;
    private List<String> fileExt;

    /**
     * 判断是否为图片扩展名
     */
    public boolean isImage(String ext) {
        return imageExt.contains(ext.toLowerCase());
    }

    /**
     * 判断是否为普通文件扩展名
     */
    public boolean isFile(String ext) {
        return fileExt.contains(ext.toLowerCase());
    }

    /**
     * 判断是否允许（图片 or 文件）
     */
    public boolean isAllowed(String ext) {
        String lower = ext.toLowerCase();
        return isImage(lower) || isFile(lower);
    }

    /**
     * 业务校验：不允许时直接抛异常
     */
    public void checkExt(String ext) {
        if (!isAllowed(ext)) {
            throw new RuntimeException(
                    "不支持的文件格式，图片：" +
                            String.join(",", imageExt) +
                            "；文件：" + String.join(",", fileExt)
            );
        }
    }

    /**
     * 校验文件大小
     */
    public void checkSize(long size) {
        if (size > maxSize) {
            throw new RuntimeException("文件大小不能超过 " + (maxSize / 1024 / 1024) + "MB");
        }
    }
}

