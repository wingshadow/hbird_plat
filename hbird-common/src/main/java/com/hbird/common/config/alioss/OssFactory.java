package com.hbird.common.config.alioss;


import com.hbird.common.utils.oss.OssProperties;

/**
 * @program: springboot-drools-hawk-example
 * @description:
 * @author: zhb
 * @create: 2024-01-12 10:15
 */
public interface OssFactory {
    /**
     * 字节数组上传
     *
     * @param bucketName  存储空间
     * @param contentType 文件类型 ContentTypeUtil
     * @param fileName    文件路径 /yyyy/MM/dd/biz/fileName.jpg
     * @param fileBytes   字节数组
     * @return true:上传成功  false:上传失败
     */
    boolean uploadFile(String bucketName, String contentType, String fileName, byte[] fileBytes);

    /**
     * 获得访问url
     *
     * @param properties 配置
     * @param fileName   文件路径 /yyyy/MM/dd/biz/fileName.jpg
     * @return https://cos-beijing.com/yyyy/MM/dd/biz/fileName.jpg
     */
    String url(OssProperties properties, String fileName);
}
