package com.hbird.search.lucene;

import org.apache.lucene.document.*;
import org.apache.lucene.index.*;
import org.apache.lucene.search.*;
import org.apache.lucene.store.FSDirectory;
import org.apache.lucene.search.ControlledRealTimeReopenThread;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Pattern;

public class PhoneSearcher {

    private static final String INDEX_DIR = "./phone_index";

    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^1[3-9]\\d{9}$");

    private static final int BATCH_SIZE = 10000;

    private static final int QUERY_BATCH = 1000;

    private final IndexWriter writer;
    private final SearcherManager searcherManager;
    private final ControlledRealTimeReopenThread<IndexSearcher> reopenThread;

    public PhoneSearcher() throws Exception {

        FSDirectory dir = FSDirectory.open(Paths.get(INDEX_DIR));

        IndexWriterConfig iwc = new IndexWriterConfig();

        iwc.setRAMBufferSizeMB(256);

        iwc.setUseCompoundFile(false);

        iwc.setOpenMode(IndexWriterConfig.OpenMode.CREATE_OR_APPEND);

        TieredMergePolicy mergePolicy = new TieredMergePolicy();

        mergePolicy.setMaxMergedSegmentMB(2048);

        iwc.setMergePolicy(mergePolicy);

        writer = new IndexWriter(dir, iwc);

        searcherManager = new SearcherManager(writer, null);

        reopenThread =
                new ControlledRealTimeReopenThread<>(
                        writer,
                        searcherManager,
                        5.0,
                        0.1
                );

        reopenThread.setDaemon(true);

        reopenThread.start();
    }

    private boolean isValidPhone(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone).matches();
    }

    // ====================== 导入 ======================

    public void importFile(String filePath) throws Exception {

        BufferedReader br =
                new BufferedReader(
                        new InputStreamReader(
                                new FileInputStream(filePath),
                                StandardCharsets.UTF_8
                        ),
                        1024 * 1024
                );

        List<Document> batch = new ArrayList<>(BATCH_SIZE);

        String line;

        while ((line = br.readLine()) != null) {

            String[] arr = line.split("\t");

            if (arr.length != 2) {
                continue;
            }

            String phone = arr[0];

            if (!isValidPhone(phone)) {
                continue;
            }

            int isp = convertISP(arr[1]);

            long phoneLong = Long.parseLong(phone);

            Document doc = new Document();

            doc.add(new LongPoint("phone", phoneLong));

            doc.add(new StoredField("phone", phone));

            doc.add(new IntPoint("isp", isp));

            doc.add(new StoredField("isp", isp));

            batch.add(doc);

            if (batch.size() >= BATCH_SIZE) {

                writer.addDocuments(batch);

                batch.clear();
            }
        }

        if (!batch.isEmpty()) {

            writer.addDocuments(batch);
        }

        writer.commit();

        br.close();
    }

    // ====================== 单条查询 ======================

    public PhoneInfo query(String phone) throws Exception {

        if (!isValidPhone(phone)) {
            return null;
        }

        long phoneLong = Long.parseLong(phone);

        IndexSearcher searcher = searcherManager.acquire();

        try {

            Query query = LongPoint.newExactQuery("phone", phoneLong);

            TopDocs docs = searcher.search(query, 1);

            if (docs.totalHits.value == 0) {
                return null;
            }

            Document doc = searcher.doc(docs.scoreDocs[0].doc);

            return new PhoneInfo(
                    doc.get("phone"),
                    Integer.parseInt(doc.get("isp"))
            );

        } finally {

            searcherManager.release(searcher);
        }
    }

    // ====================== 批量查询 ======================

    public List<PhoneInfo> batchQuery(List<String> phones) throws Exception {

        List<PhoneInfo> result = new ArrayList<>();

        for (int i = 0; i < phones.size(); i += QUERY_BATCH) {

            int end = Math.min(i + QUERY_BATCH, phones.size());

            List<String> sub = phones.subList(i, end);

            result.addAll(batchQueryInternal(sub));
        }

        return result;
    }

    private List<PhoneInfo> batchQueryInternal(List<String> phones) throws Exception {

        BooleanQuery.Builder builder = new BooleanQuery.Builder();

        for (String phone : phones) {

            if (!isValidPhone(phone)) {
                continue;
            }

            builder.add(
                    LongPoint.newExactQuery("phone", Long.parseLong(phone)),
                    BooleanClause.Occur.SHOULD
            );
        }

        IndexSearcher searcher = searcherManager.acquire();

        List<PhoneInfo> res = new ArrayList<>();

        try {

            TopDocs docs = searcher.search(builder.build(), phones.size());

            for (ScoreDoc sd : docs.scoreDocs) {

                Document doc = searcher.doc(sd.doc);

                res.add(new PhoneInfo(
                        doc.get("phone"),
                        Integer.parseInt(doc.get("isp"))
                ));
            }

        } finally {

            searcherManager.release(searcher);
        }

        return res;
    }

    // ====================== 更新 ======================

    public void upsertPhone(String phone, int isp) throws Exception {

        long phoneLong = Long.parseLong(phone);

        Document doc = new Document();

        doc.add(new LongPoint("phone", phoneLong));
        doc.add(new StoredField("phone", phone));

        doc.add(new IntPoint("isp", isp));
        doc.add(new StoredField("isp", isp));

        // 删除旧数据
        writer.deleteDocuments(
                LongPoint.newExactQuery("phone", phoneLong)
        );

        // 新增
        writer.addDocument(doc);

        writer.commit();
    }

    // ====================== 删除 ======================

    public void deletePhone(String phone) throws Exception {

        long phoneLong = Long.parseLong(phone);

        writer.deleteDocuments(
                LongPoint.newExactQuery("phone", phoneLong)
        );

        writer.commit();
    }

    // ====================== benchmark ======================

    public void benchmark(int count) throws Exception {

        long base = 13012550000L;

        long start = System.currentTimeMillis();

        for (int i = 0; i < count; i++) {

            query(String.valueOf(base + (i % 10000)));
        }

        long end = System.currentTimeMillis();

        long time = end - start;

        double qps = count * 1000.0 / time;

        System.out.println("QPS = " + qps);

        System.out.println("Avg = " + (double) time / count + " ms");
    }

    private int convertISP(String s) {

        switch (s.trim().toUpperCase()) {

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

    public void close() throws Exception {

        reopenThread.close();

        searcherManager.close();

        writer.close();
    }
}