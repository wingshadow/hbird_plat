package com.hbird.common.utils;

/**
 * @program: gas_watch_plat
 * @description: 计算阀门关闭状态
 * @author: zhb
 * @create: 2025-08-16 11:10
 */
public class NineAxisValveUtil {

    public static final int CLOSED = 1;
    public static final int OPEN = 0;
    public static final int HALF_OPEN = 2;
    public static final int ERROR = 3;

    public static final int ORIENTATION_HORIZONTAL = 0;
    public static final int ORIENTATION_VERTICAL = 1;
    public static final int ORIENTATION_UNKNOWN = -1;

    /** 弧度转角度，并规范到 [0,360) */
    private static double rad2deg(double rad) {
        double deg = Math.toDegrees(rad);
        if (deg < 0) {
            deg += 360.0;
        }
        return deg;
    }

    /** 计算 Roll、Pitch、Yaw */
    public static double[] calculateRPY(double ax, double ay, double az,
                                        double mx, double my, double mz) {
        double roll = Math.atan2(ay, az);
        double pitch = Math.atan2(-ax, Math.sqrt(ay * ay + az * az));

        // 磁力计倾斜补偿
        double mx2 = mx * Math.cos(pitch) +
                my * Math.sin(roll) * Math.sin(pitch) +
                mz * Math.cos(roll) * Math.sin(pitch);
        double my2 = my * Math.cos(roll) - mz * Math.sin(roll);
        double yaw = Math.atan2(-my2, mx2);

        return new double[]{
                rad2deg(roll),
                rad2deg(pitch),
                rad2deg(yaw)
        };
    }

    /** 计算角度差，考虑0~360环绕 */
    private static double angleDiff(double a, double b) {
        double diff = Math.abs(a - b) % 360.0;
        return diff > 180 ? 360 - diff : diff;
    }

    /** 判断阀门安装方向 */
    public static int calculateOrientation(double roll, double pitch, double threshold) {
        if (Math.abs(pitch) < threshold && Math.abs(roll) < threshold) {
            return ORIENTATION_HORIZONTAL; // 水平安装
        }
        if (Math.abs(Math.abs(pitch) - 90) < threshold ||
                Math.abs(Math.abs(roll) - 90) < threshold) {
            return ORIENTATION_VERTICAL; // 竖直安装
        }
        return ORIENTATION_UNKNOWN; // 倾斜/不确定
    }

    /** 判断阀门开关状态 */
    public static int calculateValveStatus(double roll, double pitch, double yawCurrent,
                                           double yawClosed, double yawOpen,
                                           double tolerance, double halfOpenMargin) {
        if (Math.abs(pitch) > 80 || Math.abs(roll) > 80) {
            return ERROR;
        }
        if (Double.isNaN(yawCurrent)) {
            return ERROR;
        }
        if (angleDiff(yawCurrent, yawClosed) <= tolerance) {
            return CLOSED;
        }
        if (angleDiff(yawCurrent, yawOpen) <= tolerance) {
            return OPEN;
        }

        double diffClosed = angleDiff(yawCurrent, yawClosed);
        double diffOpen = angleDiff(yawCurrent, yawOpen);

        if (diffClosed > tolerance + halfOpenMargin &&
                diffOpen > tolerance + halfOpenMargin) {
            return HALF_OPEN;
        }

        return ERROR;
    }

    /** 一步计算：返回 roll/pitch/yaw + 安装方向 + 开关状态 */
    public static Object[] calculateAll(double ax, double ay, double az,
                                        double mx, double my, double mz,
                                        double yawClosed, double yawOpen,
                                        double tolerance, double halfOpenMargin,
                                        double orientationThreshold) {
        double[] rpy = calculateRPY(ax, ay, az, mx, my, mz);
        int orientation = calculateOrientation(rpy[0], rpy[1], orientationThreshold);
        int status = calculateValveStatus(rpy[0], rpy[1], rpy[2],
                yawClosed, yawOpen, tolerance, halfOpenMargin);
        return new Object[]{rpy[0], rpy[1], rpy[2], orientation, status};
    }

    // 示例
    public static void main(String[] args) {
        double ax=0, ay=0, az=90;
        double mx=30, my=10, mz=50;
        double yawClosed = 90.0, yawOpen = 0.0;
        double tolerance = 10.0;
        double halfOpenMargin = 5.0;
        double orientationThreshold = 15.0;

        Object[] result = calculateAll(ax, ay, az, mx, my, mz,
                yawClosed, yawOpen, tolerance, halfOpenMargin, orientationThreshold);

        System.out.printf("Roll=%.2f°, Pitch=%.2f°, Yaw=%.2f°, Orientation=%d, Status=%d%n",
                result[0], result[1], result[2], result[3], result[4]);
    }
}
