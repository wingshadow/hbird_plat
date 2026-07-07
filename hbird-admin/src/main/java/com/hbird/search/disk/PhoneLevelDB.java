package com.hbird.search.disk;


import org.iq80.leveldb.*;

import java.io.*;
import java.util.Random;
import java.util.regex.Pattern;

import static org.fusesource.leveldbjni.JniDBFactory.*;

public class PhoneLevelDB {

    private DB db;

    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^1[3-9]\\d{9}$");

    public PhoneLevelDB(String path) throws Exception {

        Options options = new Options();
        options.createIfMissing(true);

        db = factory.open(new File(path), options);
    }

    // ===============================
    // ISP转换
    // ===============================

    static byte convertISP(String s) {

        if (s == null) return -1;

        s = s.trim().toUpperCase();

        switch (s) {

            case "YD":
                return 0;

            case "LT":
                return 1;

            case "DX":
                return 2;

            case "GW":
                return 3;

            default:
                return -1;
        }
    }

    static String ispName(byte b) {

        switch (b) {

            case 0:
                return "移动";

            case 1:
                return "联通";

            case 2:
                return "电信";

            case 3:
                return "广电";

            default:
                return "未知";
        }
    }

    // ===============================
    // 插入
    // ===============================

    public void insert(String phone, byte isp) {

        db.put(bytes(phone), new byte[]{isp});
    }

    // ===============================
    // 查询
    // ===============================

    public Byte query(String phone) {

        byte[] value = db.get(bytes(phone));

        if (value == null) return null;

        return value[0];
    }

    // ===============================
    // 更新
    // ===============================

    public void update(String phone, byte isp) {

        db.put(bytes(phone), new byte[]{isp});
    }

    // ===============================
    // 删除
    // ===============================

    public void delete(String phone) {

        db.delete(bytes(phone));
    }

    // ===============================
    // 批量导入
    // ===============================

    public void importFile(String path) throws Exception {

        BufferedReader reader =
                new BufferedReader(new FileReader(path));

        WriteBatch batch = db.createWriteBatch();

        String line;

        long count = 0;

        while ((line = reader.readLine()) != null) {

            String[] arr = line.split("\t");

            if (arr.length != 2) continue;

            String phone = arr[0];

            if (!isValidPhone(phone)) continue;

            byte isp = convertISP(arr[1]);

            batch.put(bytes(phone), new byte[]{isp});

            count++;

            if (count % 100000 == 0) {

                db.write(batch);
                batch.close();
                batch = db.createWriteBatch();

                System.out.println("导入：" + count);
            }
        }

        db.write(batch);
        batch.close();

        reader.close();
    }

    // ===============================
    // 性能测试
    // ===============================

    public void benchmark() {

        int count = 1_000_000;
        int warmup = 100_000;

        Random r = new Random();

        System.out.println("===== Benchmark Start =====");

        // -----------------------------
        // 1 预热 JVM / 文件缓存
        // -----------------------------
        for (int i = 0; i < warmup; i++) {

            String phone =
                    "13" + (100000000 + r.nextInt(900000000));

            try {
                query(phone);
            } catch (Exception ignored) {
            }
        }

        System.out.println("预热完成：" + warmup + " 次");

        // -----------------------------
        // 2 正式测试
        // -----------------------------
        int hit = 0;

        long start = System.nanoTime();

        for (int i = 0; i < count; i++) {

            String phone =
                    "13" + (100000000 + r.nextInt(900000000));

            try {

                Byte isp = query(phone);

                if (isp != null) {
                    hit++;
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        long end = System.nanoTime();

        long costNs = end - start;

        double costMs = costNs / 1_000_000.0;

        double avgUs = costNs / (double) count / 1000;

        double qps = count / (costMs / 1000);

        // -----------------------------
        // 3 输出结果
        // -----------------------------
        System.out.println("===== Benchmark Result =====");

        System.out.println("总查询次数: " + count);

        System.out.println("命中次数: " + hit);

        System.out.println("命中率: " + (hit * 100.0 / count) + "%");

        System.out.println("总耗时: " + costMs + " ms");

        System.out.println("平均耗时: " + avgUs + " μs");

        System.out.println("QPS: " + (long) qps);
    }

    private boolean isValidPhone(String phone) {

        return phone != null &&
                PHONE_PATTERN.matcher(phone).matches();
    }

    // ===============================
    // main
    // ===============================

    public static void main(String[] args) throws Exception {

        PhoneLevelDB db = new PhoneLevelDB("./phone_db");

        // 批量导入
//        db.importFile("d:/backup_phone_ext.txt");

        // 查询
//        Byte isp = db.query("13800138000");
//
//        System.out.println("运营商：" + ispName(isp));

        // 更新
        db.update("13800138000", convertISP("DX"));

        System.out.println("更新后：" +
                ispName(db.query("13800138000")));

        // 删除
        db.delete("13800138000");

        System.out.println("删除后：" +
                db.query("13800138000"));

        // 性能测试
        db.benchmark();
    }
}
