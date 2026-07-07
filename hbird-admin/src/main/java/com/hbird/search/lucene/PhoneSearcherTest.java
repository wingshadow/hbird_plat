package com.hbird.search.lucene;

import java.util.*;
import java.util.concurrent.*;

public class PhoneSearcherTest {

    private static final int THREADS = 16;
    private static final int QUERY_PER_THREAD = 100000;

    public static void main(String[] args) throws Exception {

        PhoneSearcher searcher = new PhoneSearcher();

        try {

            // 1 导入测试
            // testImport(searcher);

            // 2 单条查询测试
            testSingleQuery(searcher);

            // 3 批量查询测试
            testBatchQuery(searcher);

            // 4 更新测试
            testUpdate(searcher);

            // 5 删除测试
            testDelete(searcher);

            // 6 高并发压测
            testConcurrency(searcher);

        } finally {
            searcher.close();
        }
    }

    /**
     * 导入测试
     */
    public static void testImport(PhoneSearcher searcher) throws Exception {

        long start = System.currentTimeMillis();

        searcher.importFile("phone.txt");

        long end = System.currentTimeMillis();

        System.out.println("导入耗时：" + (end - start) + " ms");
    }

    /**
     * 单条查询测试
     */
    public static void testSingleQuery(PhoneSearcher searcher) throws Exception {

        System.out.println("===== 单条查询测试 =====");

        long start = System.currentTimeMillis();

        for (int i = 0; i < 100000; i++) {

            String phone = "1301255" + String.format("%04d", i % 10000);

            PhoneInfo info = searcher.query(phone);
        }

        long end = System.currentTimeMillis();

        long time = end - start;

        double qps = 100000 * 1000.0 / time;

        System.out.println("总耗时：" + time + " ms");
        System.out.println("QPS：" + qps);
    }

    /**
     * 批量查询测试
     */
    public static void testBatchQuery(PhoneSearcher searcher) throws Exception {

        System.out.println("===== 批量查询测试 =====");

        List<String> phones = new ArrayList<>();

        for (int i = 0; i < 10000; i++) {

            phones.add("1301255" + String.format("%04d", i));
        }

        long start = System.currentTimeMillis();

        List<PhoneInfo> result = searcher.batchQuery(phones);

        long end = System.currentTimeMillis();

        System.out.println("返回数量：" + result.size());

        System.out.println("耗时：" + (end - start) + " ms");
    }

    /**
     * 更新测试
     */
    public static void testUpdate(PhoneSearcher searcher) throws Exception {

        System.out.println("===== 更新测试 =====");

        searcher.upsertPhone("13800138000", 1);

        PhoneInfo info = searcher.query("13800138000");

        System.out.println(info);
    }

    /**
     * 删除测试
     */
    public static void testDelete(PhoneSearcher searcher) throws Exception {

        System.out.println("===== 删除测试 =====");

        searcher.deletePhone("13800138000");

        PhoneInfo info = searcher.query("13800138000");

        System.out.println("删除后查询：" + info);
    }

    /**
     * 高并发压测
     */
    public static void testConcurrency(PhoneSearcher searcher) throws Exception {

        System.out.println("===== 并发压测 =====");

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);

        CountDownLatch latch = new CountDownLatch(THREADS);

        long start = System.currentTimeMillis();

        for (int t = 0; t < THREADS; t++) {

            pool.submit(() -> {

                try {

                    for (int i = 0; i < QUERY_PER_THREAD; i++) {

                        String phone =
                                "1301255" + String.format("%04d", i % 10000);

                        searcher.query(phone);
                    }

                } catch (Exception e) {
                    e.printStackTrace();
                }

                latch.countDown();
            });
        }

        latch.await();

        long end = System.currentTimeMillis();

        long totalQuery = (long) THREADS * QUERY_PER_THREAD;

        long time = end - start;

        double qps = totalQuery * 1000.0 / time;

        System.out.println("线程数：" + THREADS);
        System.out.println("总查询：" + totalQuery);
        System.out.println("总耗时：" + time + " ms");
        System.out.println("QPS：" + qps);

        pool.shutdown();
    }
}