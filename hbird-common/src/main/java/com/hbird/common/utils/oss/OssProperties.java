package com.hbird.common.utils.oss;

import lombok.Data;

/**
 * @program: springboot-drools-hawk-example
 * @description:
 * @author: zhb
 * @create: 2024-01-12 10:17
 */
@Data
public class OssProperties {
    /**
     * 文件服务类型  COS MINIO ALI
     */
    private String type;
    /**
     * minio accesskey
     * cos SecretId
     * ali accessId
     */
    private String ossId;

    /**
     * minio secretKey
     * cos SecretKey
     * ali accesskey
     */
    private String ossKey;
    /**
     * 存储空间
     */
    private String bucket;
    /**
     * 地域
     */
    private String region;
    /**
     * 域名
     */
    private String endpoint;
}
