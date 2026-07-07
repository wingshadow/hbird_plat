package com.hbird.common.utils;

/**
 * @program: gas_watch_plat
 * @description:
 * @author: zhb
 * @create: 2025-08-27 15:04
 */
public class IMUUtil {

    // 弧度转角度
    private static double rad2deg(double rad) {
        return rad * 180.0 / Math.PI;
    }

    // 计算欧拉角
    public static double[] computeEulerAngles(double ax, double ay, double az,
                                              double mx, double my, double mz) {
        double roll = Math.atan2(ay, az);
        double pitch = Math.atan2(-ax, Math.sqrt(ay * ay + az * az));

        // 磁力计补偿计算Yaw
        double magXcomp = mx * Math.cos(pitch) + my * Math.sin(roll) * Math.sin(pitch) + mz * Math.cos(roll) * Math.sin(pitch);
        double magYcomp = my * Math.cos(roll) - mz * Math.sin(roll);
        double yaw = Math.atan2(magXcomp, magYcomp);

        double rollDeg = rad2deg(roll);
        double pitchDeg = rad2deg(pitch);
        double yawDeg = rad2deg(yaw);
        if (yawDeg < 0) {
            yawDeg += 360;
        }

        return new double[]{rollDeg, pitchDeg, yawDeg};
    }

    // 竖直安装阀门判断
    public static int determineValveStateVertical(double roll, double pitch) {
        if (pitch > -5 && pitch < 5 && roll > 80 && roll < 90) {
            return 0;
        } else if (pitch > 70 && pitch < 80 && roll > 10 && roll < 20) {
            return 1;
        }
        return 3;
    }

    // 水平安装阀门判断
    public static int determineValveStateHorizontal(double roll, double pitch) {
        if ((roll > 170 || roll < -170) && Math.abs(pitch) < 10) {
            return 0;
        } else if (roll > 150 && roll < 160 && Math.abs(pitch) < 10) {
            return 1;
        }
        return 3;
    }

    public static void main(String[] args) {
        // 每行是 {ax, ay, az, mx, my, mz}
        double[][] sensorData = new double[][]{
                {0.057462, 1.006299, 0.061085, 0.20944, 0.25494, -0.61187},   // 竖直
                {-0.975018, 0.064611, 0.239687, -0.10927, 0.3276, -0.53151},
                {-0.9949892163276672,0.06875919550657272,0.1233602911233902,-0.14498402178287506,0.2922360301017761,-0.48579996824264526}// 竖直

        };

        String[] installation = new String[]{"vertical", "vertical", "horizontal", "horizontal"};

        for (int i = 0; i < sensorData.length; i++) {
            double ax = sensorData[i][0];
            double ay = sensorData[i][1];
            double az = sensorData[i][2];
            double mx = sensorData[i][3];
            double my = sensorData[i][4];
            double mz = sensorData[i][5];

            double[] euler = computeEulerAngles(ax, ay, az, mx, my, mz);
            int state;
            if ("vertical".equals(installation[i])) {
                state = determineValveStateVertical(euler[0], euler[1]);
            } else {
                state = determineValveStateHorizontal(euler[0], euler[1]);
            }

            System.out.printf("Data %d => Roll: %.2f, Pitch: %.2f, Yaw: %.2f, Valve State: %s%n",
                    i + 1, euler[0], euler[1], euler[2], state);
        }
    }

}

