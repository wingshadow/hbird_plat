package com.hbird;

import cn.hutool.extra.spring.EnableSpringUtil;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * 启动程序
 *
 * @author ruoyi
 */
@EnableAsync
@EnableSpringUtil
@SpringBootApplication(scanBasePackages = "com.hbird")
public class HbirdApplication {
    public static void main(String[] args) {
        SpringApplication.run(HbirdApplication.class, args);
    }
}
