package com.hbird.common.utils.oss;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import com.hbird.common.config.alioss.OssFactory;
import com.hbird.common.config.alioss.AliFactory;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 文件上传（JDK8/JDK17 兼容优化版）
 */
public class OssClient {

    private static final String DATE_PATH = "yyyy/MM/dd/";

    /** 线程安全 Factory Map */
    private static final Map<String, OssFactory> FACTORY_CACHE = new ConcurrentHashMap<>();

    /** 获取 OssFactory（线程安全 + 防重复构建） */
    private static OssFactory getOssFactory(OssProperties properties) {
        String key = SecureUtil.md5(
                properties.getOssId() + "_" +
                        properties.getOssKey() + "_" +
                        properties.getType().toUpperCase()
        );

        return FACTORY_CACHE.computeIfAbsent(key, k -> {
            if ("ALI".equalsIgnoreCase(properties.getType())) {
                return new AliFactory(properties);
            }
            return null;
        });
    }

    /** 构建随机文件名（含 bizType 路径 + 日期路径） */
    private static String generatePath(String bizType, String suffix) {
        String prefix = StrUtil.blankToDefault(bizType, "");
        String datePath = DateUtil.format(DateUtil.date(), DATE_PATH);
        return prefix + datePath + UUID.randomUUID() + "." + suffix;
    }

    /* ----------------------- MultipartFile 上传 ------------------------ */

    public static String uploadMultipartFile(MultipartFile file, OssProperties properties) {
        return uploadMultipartFile(null, file, properties);
    }

    public static String uploadMultipartFile(String filePath, MultipartFile file, OssProperties properties) {
        try {
            String suffix = FileUtil.getSuffix(file.getOriginalFilename());
            String contentType = ContentTypeUtil.getContentType(suffix);

            try (InputStream in = file.getInputStream()) {
                return uploadStream(contentType, filePath, in, properties);
            }

        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /* ----------------------- File 上传 ------------------------ */

    public static String uploadFile(File file, OssProperties properties) {
        String suffix = FileUtil.getSuffix(file);
        String contentType = ContentTypeUtil.getContentType(suffix);
        String fileName = generatePath(null, suffix);
        return uploadBytes(contentType, fileName, FileUtil.readBytes(file), properties);
    }

    public static String uploadFile(String bizType, File file, OssProperties properties) {
        String suffix = FileUtil.getSuffix(file);
        String contentType = ContentTypeUtil.getContentType(suffix);
        String fileName = generatePath(bizType, suffix);
        return uploadBytes(contentType, fileName, FileUtil.readBytes(file), properties);
    }

    /* ----------------------- 流上传 ------------------------ */

    public static String uploadStream(String contentType, String fileName, InputStream in, OssProperties properties) {
        return uploadBytes(contentType, fileName, IoUtil.readBytes(in), properties);
    }

    /* ----------------------- Base64 上传 ------------------------ */
    public static String uploadBase64(String base64, OssProperties properties) {
        return uploadBase64(null, base64, properties);
    }

    public static String uploadBase64(String bizType, String base64, OssProperties properties) {
        if (StrUtil.isBlank(base64)) {
            return null;
        }

        String suffix = ContentTypeUtil.getBase64FileSuffix(base64);
        String contentType = ContentTypeUtil.getContentType(suffix);
        String fileName = generatePath(bizType, suffix);

        // 去掉 data:image/png;base64, 前缀
        String realBase64 = base64.contains(",") ? base64.substring(base64.indexOf(",") + 1) : base64;

        byte[] bytes = Base64.decode(realBase64);
        return uploadBytes(contentType, fileName, bytes, properties);
    }

    /* ----------------------- 核心上传调用 ------------------------ */
    private static String uploadBytes(String contentType, String fileName, byte[] bytes, OssProperties properties) {
        OssFactory factory = getOssFactory(properties);
        if (factory == null) {
            return null;
        }

        boolean ok = factory.uploadFile(properties.getBucket(), contentType, fileName, bytes);
        return ok ? factory.url(properties, fileName) : null;
    }
}
