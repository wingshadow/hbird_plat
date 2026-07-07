package com.hbird.framework.config;

import com.hbird.common.utils.oss.OssProperties;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * @program: examv2-adminx
 * @description:
 * @author: zhb
 * @create: 2024-01-25 15:55
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Component
@ConfigurationProperties(prefix = "oss")
public class LocalOssProperties extends OssProperties {

}
