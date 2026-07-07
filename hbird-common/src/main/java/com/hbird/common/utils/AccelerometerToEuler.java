package com.hbird.common.utils;

/**
 * @program: gas_watch_plat
 * @description:
 * @author: zhb
 * @create: 2025-08-27 17:20
 */
public class AccelerometerToEuler {
    /**
     * 根据加速度计算欧拉角（Roll, Pitch, Yaw）
     *
     * @param ax X 轴加速度
     * @param ay Y 轴加速度
     * @param az Z 轴加速度
     * @return double[]{roll, pitch, yaw} 单位：度
     */
    public static double[] calculateEulerAngles(double ax, double ay, double az) {
        // Roll (绕 X 轴)
        double roll = Math.atan2(ax, Math.sqrt(ay * ay + az * az)) * 180 / Math.PI;
        // Pitch (绕 Y 轴)
        double pitch = Math.atan2(ay, Math.sqrt(ax * ax + az * az)) * 180 / Math.PI;
        // Yaw (绕 Z 轴，仅参考)
        double yaw = Math.atan2(az, Math.sqrt(ax * ax + ay * ay)) * 180 / Math.PI;

        return new double[]{roll, pitch, yaw};
    }

    public static void main(String[] args) {
        // 示例加速度
        double ax = -0.97501790523529056;
        double ay = 0.064611196517944336;
        double az = 0.23968729376792908;

        double bx = 0.057461999356746672;
        double by = 1.0062986612319946;
        double bz = 0.061085395514965056;

        double[] angles = calculateEulerAngles(ax, ay, az);
        System.out.printf("关 Roll: %.2f°, Pitch: %.2f°, Yaw: %.2f°%n",
                angles[0], angles[1], angles[2]);

        double[] angles2 = calculateEulerAngles(bx, by, bz);
        System.out.printf("开 Roll: %.2f°, Pitch: %.2f°, Yaw: %.2f°%n",
                angles2[0], angles2[1], angles2[2]);
    }
}
