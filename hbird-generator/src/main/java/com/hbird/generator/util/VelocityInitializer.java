package com.hbird.generator.util;

import org.apache.velocity.app.Velocity;

import java.util.Properties;

/**
 * VelocityEngine 初始化工厂
 *
 * @author zhb
 */
public class VelocityInitializer {

    public static void initVelocity() {
        Properties p = new Properties();
        try {
            p.setProperty("resource.loader.file.class",
                    "org.apache.velocity.runtime.resource.loader.ClasspathResourceLoader");
            p.setProperty(Velocity.INPUT_ENCODING, "UTF-8");
            Velocity.init(p);
        } catch (Exception e) {
            throw new RuntimeException("Velocity 初始化失败", e);
        }
    }
}
