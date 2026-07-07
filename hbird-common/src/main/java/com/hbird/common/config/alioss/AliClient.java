package com.hbird.common.config.alioss;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.StrUtil;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.*;
import com.hbird.common.utils.oss.ContentTypeUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
public class AliClient {

    /** ----------------------  OSS 客户端缓存（复用） ---------------------- */
    private static final ConcurrentHashMap<String, OSS> CLIENT_CACHE = new ConcurrentHashMap<>();

    /** 获取并复用 OSS client */
    private static OSS getClient(String endpoint, String accessId, String accessKey) {
        return CLIENT_CACHE.computeIfAbsent(
                endpoint + accessId,
                k -> new OSSClientBuilder().build(endpoint, accessId, accessKey)
        );
    }


    /** ----------------------------- 上传 File ----------------------------- */
    public static boolean uploadFile(
            File file, String key,
            String endpoint, String accessId, String accessKey, String bucket,
            boolean deleteLocal) {

        key = normalizeKey(key);

        try {
            OSS client = getClient(endpoint, accessId, accessKey);

            PutObjectRequest req = new PutObjectRequest(bucket, key, file);

            // 设置 ContentType
            String ext = FileUtil.getSuffix(file);
            String contentType = ContentTypeUtil.getContentType("." + ext);
            if (StrUtil.isNotBlank(contentType)) {
                ObjectMetadata meta = new ObjectMetadata();
                meta.setContentType(contentType);
                req.setMetadata(meta);
            }

            client.putObject(req);

            if (deleteLocal) {
                FileUtil.del(file);
            }

            log.info("OSS 文件上传成功：{}", key);
            return true;

        } catch (Exception e) {
            log.error("OSS 上传 File 失败：key={}", key, e);
            return false;
        }
    }


    /** ----------------------------- 上传字节数组 ----------------------------- */
    public static boolean uploadBytes(
            String contentType, String key, byte[] bytes,
            String endpoint, String accessId, String accessKey, String bucket) {

        key = normalizeKey(key);

        try (ByteArrayInputStream in = new ByteArrayInputStream(bytes)) {

            OSS client = getClient(endpoint, accessId, accessKey);

            ObjectMetadata meta = new ObjectMetadata();
            meta.setContentLength(bytes.length);
            meta.setContentType(contentType);

            client.putObject(bucket, key, in, meta);

            log.info("OSS 字节上传成功：{}", key);
            return true;

        } catch (Exception e) {
            log.error("OSS 上传字节失败：key={}", key, e);
            return false;
        }
    }


    /** ----------------------------- 下载文件 ----------------------------- */
    public static File download(
            File targetFile, String key,
            String endpoint, String accessId, String accessKey, String bucket) {

        key = normalizeKey(key);

        try {
            OSS client = getClient(endpoint, accessId, accessKey);

            client.getObject(new GetObjectRequest(bucket, key), targetFile);

            log.info("OSS 下载成功：{}", key);
            return targetFile;

        } catch (Exception e) {
            log.error("OSS 下载失败：key={}", key, e);
            return null;
        }
    }


    /** ----------------------------- 获取字节 ----------------------------- */
    public static byte[] getBytes(
            String key, String endpoint, String accessId, String accessKey, String bucket) {

        key = normalizeKey(key);

        try {
            OSS client = getClient(endpoint, accessId, accessKey);

            try (OSSObject ossObject = client.getObject(bucket, key);
                 InputStream input = ossObject.getObjectContent()) {

                return IoUtil.readBytes(input);
            }

        } catch (Exception e) {
            log.error("OSS 获取字节失败：key={}", key, e);
            return new byte[0];
        }
    }


    /** ----------------------------- 删除文件 ----------------------------- */
    public static boolean delete(
            String key, String endpoint, String accessId, String accessKey, String bucket) {

        key = normalizeKey(key);

        try {
            OSS client = getClient(endpoint, accessId, accessKey);

            client.deleteObject(bucket, key);

            log.info("OSS 删除成功：{}", key);
            return true;

        } catch (Exception e) {
            log.error("OSS 删除失败：key={}", key, e);
            return false;
        }
    }


    /** ----------------------------- 工具方法 ----------------------------- */

    /** key 规范化（去掉开头的 "/"） */
    private static String normalizeKey(String key) {
        if (key == null) return "";
        return key.replace("\\", "/").replaceAll("^/+", "");
    }
}
