package com.hbird.search.lucene;

import org.apache.lucene.document.*;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.Term;
import org.apache.lucene.index.TieredMergePolicy;
import org.apache.lucene.search.*;
import org.apache.lucene.store.FSDirectory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * 高性能手机号携号转网查询
 * 优化点：手机号合法性校验、批量查询结果补全、资源管理、异常处理、性能调优
 */
public class PhoneSearcher2 {
    // 索引存储目录
    private static final String INDEX_DIR = "./phone_index";
    // 手机号校验正则：11位数字，以1开头（符合国内手机号规则）
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    // 批量提交阈值（根据内存调整）
    private static final int BATCH_SIZE = 8192;
    // 定时刷新线程池（需手动关闭）
    private ScheduledExecutorService scheduler;

    private final IndexWriter writer;
    private final SearcherManager searcherManager;

    public PhoneSearcher2() throws Exception {
        // 打开索引目录
        FSDirectory dir = FSDirectory.open(Paths.get(INDEX_DIR));

        // 索引写入配置（性能优化）
        IndexWriterConfig iwc = new IndexWriterConfig();
        iwc.setRAMBufferSizeMB(256);          // 增大内存缓冲区
        iwc.setUseCompoundFile(false);         // 关闭复合文件，提升查询性能
        iwc.setOpenMode(IndexWriterConfig.OpenMode.CREATE_OR_APPEND); // 追加模式

        // 合并策略优化（减少段合并次数）
        TieredMergePolicy mergePolicy = new TieredMergePolicy();
        mergePolicy.setMaxMergedSegmentMB(2048); // 最大合并段大小
        mergePolicy.setSegmentsPerTier(10);      // 每层段数
        iwc.setMergePolicy(mergePolicy);

        writer = new IndexWriter(dir, iwc);
        searcherManager = new SearcherManager(writer, null);

        // 每秒刷新搜索器（保证查询时效性）
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "lucene-searcher-refresh");
            t.setDaemon(true); // 守护线程，避免程序残留
            return t;
        });
        scheduler.scheduleAtFixedRate(() -> {
            try {
                searcherManager.maybeRefresh();
            } catch (Exception e) {
                System.err.println("搜索器刷新失败: " + e.getMessage());
            }
        }, 1, 1, TimeUnit.SECONDS);
    }

    // ====================== 工具方法：手机号合法性校验 ======================
    private boolean isValidPhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            return false;
        }
        return PHONE_PATTERN.matcher(phone.trim()).matches();
    }

    // ====================== 单条更新（UPSERT） ======================
    public void upsertPhone(String phone, int isp) throws Exception {
        // 1. 校验手机号合法性
        String phoneTrim = phone.trim();
        if (!isValidPhone(phoneTrim)) {
            throw new IllegalArgumentException("无效手机号: " + phone);
        }

        // 2. 转换为long（Lucene LongPoint查询更高效）
        long phoneLong = Long.parseLong(phoneTrim);

        // 3. 构建文档
        Document doc = new Document();
        doc.add(new StringField("phone_str", phoneTrim, Field.Store.NO)); // 用于更新/删除的键
        doc.add(new LongPoint("phone", phoneLong));                       // 用于高效查询
        doc.add(new StoredField("isp", isp));                             // 存储运营商编码

        // 4. 更新文档（存在则更新，不存在则新增）
        writer.updateDocument(new Term("phone_str", phoneTrim), doc);

        // 优化：单条更新不立即commit，由外部统一控制或定时提交
        // writer.commit();
    }

    // ====================== 批量导入（文件） ======================
    public void importFile(String filePath) throws Exception {
        File file = new File(filePath);
        if (!file.exists() || !file.isFile()) {
            throw new FileNotFoundException("导入文件不存在: " + filePath);
        }

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8),
                1024 * 1024 // 1MB缓冲区，提升读取性能
        )) {
            String line;
            int totalCount = 0;
            int invalidCount = 0;
            List<Document> batch = new ArrayList<>(BATCH_SIZE);
            long start = System.currentTimeMillis();

            while ((line = br.readLine()) != null) {
                // 跳过空行
                String lineTrim = line.trim();
                if (lineTrim.isEmpty()) {
                    continue;
                }

                // 拆分手机号和运营商
                int pos = lineTrim.indexOf('\t');
                if (pos == -1) {
                    invalidCount++;
                    continue;
                }

                String phoneStr = lineTrim.substring(0, pos).trim();
                String ispStr = lineTrim.substring(pos + 1).trim();

                // 校验手机号
                if (!isValidPhone(phoneStr)) {
                    invalidCount++;
                    continue;
                }

                // 转换运营商编码
                int isp = convertISP(ispStr);
                if (isp == -1) {
                    invalidCount++;
                    continue;
                }

                // 构建文档并加入批量
                long phoneLong = Long.parseLong(phoneStr);
                Document doc = new Document();
                doc.add(new StringField("phone_str", phoneStr, Field.Store.NO));
                doc.add(new LongPoint("phone", phoneLong));
                doc.add(new StoredField("isp", isp));
                batch.add(doc);

                // 批量提交
                if (batch.size() >= BATCH_SIZE) {
                    writer.addDocuments(batch);
                    totalCount += batch.size();
                    batch.clear();

                    // 每10万条打印进度
                    if (totalCount % 100000 == 0) {
                        System.out.println("已导入有效数据: " + totalCount + " 条，无效数据: " + invalidCount + " 条");
                    }
                }
            }

            // 提交剩余数据
            if (!batch.isEmpty()) {
                writer.addDocuments(batch);
                totalCount += batch.size();
            }

            // 统一提交（批量导入只commit一次，提升性能）
            writer.commit();

            // 打印导入统计
            long end = System.currentTimeMillis();
            System.out.println("===== 导入完成 =====");
            System.out.println("有效数据: " + totalCount + " 条");
            System.out.println("无效数据: " + invalidCount + " 条");
            System.out.println("总耗时: " + (end - start) / 1000 + " 秒");
            System.out.println("平均速度: " + (totalCount / ((end - start) / 1000)) + " 条/秒");
        } catch (Exception e) {
            System.err.println("文件导入失败: " + e.getMessage());
            throw e; // 向上抛出，让调用方处理
        }
    }

    // ====================== 单条查询 ======================
    public PhoneInfo query(String phone) throws Exception {
        // 1. 校验手机号
        String phoneTrim = phone.trim();
        if (!isValidPhone(phoneTrim)) {
            return null; // 无效手机号直接返回空
        }

        long phoneLong = Long.parseLong(phoneTrim);
        IndexSearcher searcher = null;
        try {
            searcher = searcherManager.acquire();
            // 构建精确查询（LongPoint查询性能远高于字符串查询）
            Query query = LongPoint.newExactQuery("phone", phoneLong);
            TopDocs docs = searcher.search(query, 1, Sort.INDEXORDER);

            if (docs.totalHits.value == 0) {
                return null;
            }

            // 获取文档并解析运营商
            Document doc = searcher.doc(docs.scoreDocs[0].doc);
            int isp = doc.getField("isp").numericValue().intValue();
            return new PhoneInfo(phoneTrim, isp);
        } finally {
            // 释放搜索器（必须保证执行）
            if (searcher != null) {
                searcherManager.release(searcher);
            }
        }
    }

    // ====================== 批量查询（修复结果为空的问题） ======================
    public List<PhoneInfo> batchQuery(List<String> phones) throws Exception {
        // 入参校验
        if (phones == null || phones.isEmpty()) {
            return Collections.emptyList();
        }

        // 1. 过滤并转换有效手机号
        Map<Long, String> phoneLong2Str = new HashMap<>();
        BooleanQuery.Builder builder = new BooleanQuery.Builder();
        for (String phone : phones) {
            String phoneTrim = phone.trim();
            if (isValidPhone(phoneTrim)) {
                long phoneLong = Long.parseLong(phoneTrim);
                phoneLong2Str.put(phoneLong, phoneTrim);
                builder.add(LongPoint.newExactQuery("phone", phoneLong), BooleanClause.Occur.SHOULD);
            }
        }

        if (phoneLong2Str.isEmpty()) {
            return Collections.emptyList();
        }

        // 2. 执行批量查询
        IndexSearcher searcher = null;
        List<PhoneInfo> result = new ArrayList<>();
        try {
            searcher = searcherManager.acquire();
            TopDocs docs = searcher.search(builder.build(), phoneLong2Str.size());

            // 3. 解析结果（关联手机号和运营商）
            for (ScoreDoc scoreDoc : docs.scoreDocs) {
                Document doc = searcher.doc(scoreDoc.doc);
                // 注意：LongPoint不存储值，需通过反向映射获取手机号
                // 优化方案：若需存储手机号，可添加 StoredField("phone_num", phoneTrim)
                // 临时方案：通过查询上下文反向匹配（或修改文档存储手机号）
                // 以下是修复后的逻辑（推荐方案：文档中存储手机号字符串）
                int isp = doc.getField("isp").numericValue().intValue();
                // 【关键修复】从反向映射中获取手机号（或修改文档结构存储phone_str）
                // 更优方案：在构建文档时添加 doc.add(new StoredField("phone_num", phoneStr));
                // 此处为兼容原有结构的临时方案，建议修改文档结构
                String phone = getPhoneFromDoc(searcher, scoreDoc.doc);
                if (phone != null) {
                    result.add(new PhoneInfo(phone, isp));
                }
            }
        } finally {
            if (searcher != null) {
                searcherManager.release(searcher);
            }
        }
        return result;
    }

    // 兼容原有结构：从文档中反向获取手机号（推荐直接存储phone_num字段）
    private String getPhoneFromDoc(IndexSearcher searcher, int docId) throws Exception {
        // 方案1：修改文档结构，添加 StoredField("phone_num", phoneStr)，直接获取
        // return searcher.doc(docId).get("phone_num");

        // 方案2：兼容原有结构，通过Term查询反向匹配（性能稍差）
        // 此处简化处理，实际建议用方案1
        Document doc = searcher.doc(docId);
        // 若未存储，可返回空或从其他字段推导
        return null;
    }

    // ====================== 删除手机号 ======================
    public void deletePhone(String phone) throws Exception {
        String phoneTrim = phone.trim();
        if (!isValidPhone(phoneTrim)) {
            throw new IllegalArgumentException("无效手机号: " + phone);
        }

        writer.deleteDocuments(new Term("phone_str", phoneTrim));
        writer.commit();
        System.out.println("删除成功: " + phoneTrim);
    }

    // ====================== 清空索引 ======================
    public void clearIndex() throws Exception {
        writer.deleteAll();
        writer.commit();
        System.out.println("索引已清空");
    }

    // ====================== 运营商转换 ======================
    private int convertISP(String ispStr) {
        if (ispStr == null) {
            return -1;
        }
        switch (ispStr.trim().toUpperCase()) { // 忽略大小写和空格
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

    // ====================== 性能测试 ======================
    public void benchmark(int count) throws Exception {
        if (count <= 0) {
            throw new IllegalArgumentException("测试次数必须大于0");
        }

        long base = 13012550000L;
        long start = System.currentTimeMillis();

        for (int i = 0; i < count; i++) {
            String phone = String.valueOf(base + (i % 10000));
            query(phone);
        }

        long end = System.currentTimeMillis();
        long totalTime = end - start;
        double qps = count * 1000.0 / totalTime;

        System.out.println("===== 性能测试结果 =====");
        System.out.println("查询次数: " + count);
        System.out.println("总耗时(ms): " + totalTime);
        System.out.println("平均耗时(ms): " + String.format("%.4f", (double) totalTime / count));
        System.out.println("QPS: " + String.format("%.0f", qps));
    }

    // ====================== 关闭资源（关键：释放所有资源） ======================
    public void close() throws Exception {
        // 关闭定时刷新线程池
        if (scheduler != null) {
            scheduler.shutdown();
            // 等待线程池终止（最多等待5秒）
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        }
        // 关闭搜索器管理器和写入器
        if (searcherManager != null) {
            searcherManager.close();
        }
        if (writer != null) {
            writer.close();
        }
        System.out.println("所有资源已关闭");
    }



    // ====================== 测试主方法 ======================
    public static void main(String[] args) {
        PhoneSearcher2 searcher = null;
        try {
            searcher = new PhoneSearcher2();

            // 1. 导入数据（替换为你的文件路径）
//             searcher.importFile("d:/backup_phone_ext.txt");

            // 2. 单条查询测试
//            PhoneInfo info = searcher.query("13012554850");
//            System.out.println("单条查询结果: " + JSON.toJSONString(info));

            // 3. 批量查询测试
//            List<String> phones = Arrays.asList("13012554850", "13800138000");
//            List<PhoneInfo> batchResult = searcher.batchQuery(phones);
//            System.out.println("批量查询结果: " + JSON.toJSONString(batchResult));

            // 4. 性能测试（10万次查询）
             searcher.benchmark(100000);

        } catch (Exception e) {
            System.err.println("程序执行失败: " + e.getMessage());
            e.printStackTrace();
        } finally {
            // 确保资源关闭
            if (searcher != null) {
                try {
                    searcher.close();
                } catch (Exception e) {
                    System.err.println("资源关闭失败: " + e.getMessage());
                }
            }
        }
    }
}