package com.hbird.search.disk;

import cn.hutool.core.io.FileUtil;
import org.rocksdb.*;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.Random;
import java.util.concurrent.*;

import static org.apache.catalina.startup.ExpandWar.deleteDir;

public class RocksDBAllInOne {

    static {
        RocksDB.loadLibrary();
    }

    private static RocksDB db;

    // ================= 初始化 =================
    public static void init(String path) throws Exception {

        Options options = new Options();
        options.setCreateIfMissing(true);

        // 并发优化
        options.setIncreaseParallelism(4);
        options.setMaxBackgroundCompactions(4);

        // 压缩
        options.setCompressionType(CompressionType.LZ4_COMPRESSION);

        // BloomFilter + 缓存
        BlockBasedTableConfig tableConfig = new BlockBasedTableConfig();
        tableConfig.setFilterPolicy(new BloomFilter(10));
        tableConfig.setBlockCache(new LRUCache(512 * 1024 * 1024));

        options.setTableFormatConfig(tableConfig);

        db = RocksDB.open(options, path);
    }

    // ================= 工具 =================
    public static byte[] longToBytes(long x) {
        byte[] b = new byte[8];
        for (int i = 7; i >= 0; i--) {
            b[i] = (byte) (x & 0xff);
            x >>= 8;
        }
        return b;
    }

    // ================= CRUD =================

    public static void put(long phone, byte isp) throws Exception {
        db.put(longToBytes(phone), new byte[]{isp});
    }

    public static byte get(long phone) throws Exception {
        byte[] val = db.get(longToBytes(phone));
        return val == null ? -1 : val[0];
    }

    public static void delete(long phone) throws Exception {
        db.delete(longToBytes(phone));
    }

    // ================= 批量导入 =================
    /**
     * 从文件批量导入手机号与运营商
     * 文件格式：<手机号>\t<运营商>
     */
    public static void importFile(String path) throws Exception {

        BufferedReader reader = new BufferedReader(new FileReader(path));

        // 批量写选项：关闭WAL提高导入速度
        WriteOptions writeOptions = new WriteOptions();
        writeOptions.setDisableWAL(true);

        WriteBatch batch = new WriteBatch();

        String line;
        long count = 0;
        // 每10万条提交一次
        final int BATCH_SIZE = 100_000;

        while ((line = reader.readLine()) != null) {

            String[] arr = line.split("\t");
            if (arr.length != 2) {
                continue;
            }

            String phone = arr[0].trim();
            if (!isValidPhone(phone)) {
                continue;
            }

            byte isp = convertISP(arr[1].trim());

            batch.put(bytes(phone), new byte[]{isp});
            count++;

            // 批量写
            if (count % BATCH_SIZE == 0) {
                db.write(writeOptions, batch);
                batch.close();
                batch = new WriteBatch();
                System.out.println("导入：" + count);
            }
        }

        // 写入剩余的
        if (count % BATCH_SIZE != 0) {
            db.write(writeOptions, batch);
            batch.close();
        }

        reader.close();
        System.out.println("文件导入完成，总计：" + count);
    }

    // 将手机号字符串转换为字节数组（8字节 long 存储更省空间）
    private static byte[] bytes(String phone) {
        long val = Long.parseLong(phone);
        byte[] b = new byte[8];
        for (int i = 7; i >= 0; i--) {
            b[i] = (byte) (val & 0xff);
            val >>= 8;
        }
        return b;
    }

    // 校验手机号
    private static boolean isValidPhone(String phone) {
        return phone != null && phone.matches("^1\\d{10}$");
    }

    // 运营商转换：YD=0, LT=1, DX=2, GW=3
    private static byte convertISP(String s) {
        switch (s.toUpperCase()) {
            case "YD": return 0;
            case "LT": return 1;
            case "DX": return 2;
            case "GW": return 3;
            default: return -1;
        }
    }

    // ================= 查询压测 =================
    public static void readBenchmark(int total, int threadCount) throws Exception {

        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        long start = System.currentTimeMillis();

        for (int t = 0; t < threadCount; t++) {
            pool.execute(() -> {
                Random r = new Random();

                try {
                    for (int i = 0; i < total / threadCount; i++) {
                        long phone = 13000000000L + r.nextInt(total);
                        db.get(longToBytes(phone));
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }

                latch.countDown();
            });
        }

        latch.await();

        long end = System.currentTimeMillis();

        System.out.println("查询总耗时(ms): " + (end - start));
        System.out.println("QPS: " + (total * 1000L / (end - start)));

        pool.shutdown();
    }

    // ================= 更新测试 =================
    public static void updateBenchmark(int count) throws Exception {

        long start = System.currentTimeMillis();

        for (int i = 0; i < count; i++) {
            long phone = 13000000000L + i;
            put(phone, (byte) ((i + 1) % 4));
        }

        long end = System.currentTimeMillis();

        System.out.println("更新速度: " + (count * 1000L / (end - start)) + " /s");
    }

    // ================= 删除测试 =================
    public static void deleteBenchmark(int count) throws Exception {

        long start = System.currentTimeMillis();

        for (int i = 0; i < count; i++) {
            long phone = 13000000000L + i;
            delete(phone);
        }

        long end = System.currentTimeMillis();

        System.out.println("删除速度: " + (count * 1000L / (end - start)) + " /s");
    }

    // ================= Checkpoint =================
    public static void createCheckpointPro() throws Exception {

        String baseDir = "D:/rocksdb-checkpoint/";
        String checkpointDir = baseDir + System.currentTimeMillis();

        File dir = new File(checkpointDir);

        // 1. 创建父目录
        if (!dir.getParentFile().exists()) {
            dir.getParentFile().mkdirs();
        }

        // 2. 防止目录存在（极端情况）
        if (dir.exists()) {
            throw new RuntimeException("Checkpoint目录已存在: " + checkpointDir);
        }

        // 3. 创建 checkpoint
        try (Checkpoint checkpoint = Checkpoint.create(db)) {

            long start = System.currentTimeMillis();

            checkpoint.createCheckpoint(checkpointDir);

            long end = System.currentTimeMillis();

            System.out.println("Checkpoint 完成: " + checkpointDir);
            System.out.println("耗时(ms): " + (end - start));
        }
    }

    public static void restoreFromCheckpoint(String checkpointDir, String dbDir) throws Exception {

        // 1️⃣ 关闭数据库
        if (db != null) {
            db.close();
        }

        // 2️⃣ 删除旧数据
        File dbFolder = new File(dbDir);
        if (dbFolder.exists()) {
            FileUtil.del(dbFolder);
        }

        // 3️⃣ 重命名 checkpoint → db
        File cpFolder = new File(checkpointDir);
        if (!cpFolder.renameTo(dbFolder)) {
            throw new RuntimeException("重命名失败（可能跨盘）");
        }

        // 4️⃣ 重新打开
        init(dbDir);

        System.out.println("已从 checkpoint 恢复: " + checkpointDir);
    }

    // ================= 主函数 =================
    public static void main(String[] args) throws Exception {

//        init("D:/rocksdb-test");
//        // 测试500万（你可改2亿）
//        int count = 5_000_000;
//
//        // 1. 批量导入
//        importFile("d:/backup_phone_ext.txt");
//
//        // 2. 查询压测
//        readBenchmark(1_000_000, 8);
//
//        // 3. 更新测试
//        updateBenchmark(1_000_000);
//
//        // 4. 删除测试
//        deleteBenchmark(1_000_000);

        // 5. 单条查询验证
//        long testPhone = 13008655617L;
//        System.out.println("查询结果: " + get(testPhone));
//
//        db.close();

        init("D:/rocksdb-test");

        // 创建 checkpoint（建议单独目录）
        createCheckpointPro();

        db.close();
    }
}
