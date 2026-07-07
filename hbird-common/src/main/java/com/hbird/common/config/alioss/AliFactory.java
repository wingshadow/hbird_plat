package com.hbird.common.config.alioss;

import cn.hutool.core.util.StrUtil;
import com.hbird.common.utils.oss.OssProperties;


/**
 * @program: framework
 * @description:
 * @author: zhb
 * @create: 2024-01-15 14:04
 */
public class AliFactory implements OssFactory {

    private final String accessId;
    private final String secretKey;
    private final String endpoint;

    public AliFactory(OssProperties properties) {
        this.accessId = properties.getOssId();
        this.secretKey = properties.getOssKey();
        this.endpoint = properties.getEndpoint();
    }

    @Override
    public boolean uploadFile(String bucketName, String contentType, String fileName, byte[] fileBytes) {
        return AliClient.uploadBytes(contentType, fileName, fileBytes, endpoint, accessId, secretKey, bucketName);
    }

    @Override
    public String url(OssProperties properties, String fileName) {
        String domain = "https://" + properties.getBucket() + "." + properties.getEndpoint();
        return fileName.startsWith(StrUtil.SLASH) ? domain + fileName : domain + StrUtil.SLASH + fileName;
    }
}
