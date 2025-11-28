package com.example.cachedb;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Simulation {
    public static void main(String[] args) throws Exception {
        int threads = args.length >= 1 ? Integer.parseInt(args[0]) : 50;
        int iterationsPerThread = args.length >= 2 ? Integer.parseInt(args[1]) : 500;
        long postId = 1L;
        int expected = threads * iterationsPerThread;

        MemoryDatabase db = new MemoryDatabase();
        SimpleCache cache = new SimpleCache();
        ViewServiceNaive service = new ViewServiceNaive(db, cache);

        System.out.println("[RUN] threads=" + threads + ", iterationsPerThread=" + iterationsPerThread
                + ", totalExpected=" + expected);

        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch doneGate = new CountDownLatch(threads);
        ExecutorService pool = Executors.newFixedThreadPool(threads);

        AtomicInteger mismatchLogsPrinted = new AtomicInteger(0);
        int mismatchLogLimit = 80;

        List<Runnable> tasks = new ArrayList<>(threads);
        for (int t = 0; t < threads; t++) {
            tasks.add(() -> {
                try {
                    startGate.await();
                    for (int i = 0; i < iterationsPerThread; i++) {
                        int value = service.viewPost(postId);
                        // 중간 점검: DB/캐시 불일치가 보이면 일부만 로깅
                        if (i % 5 == 0) {
                            Integer dbVal = db.getViewCount(postId);
                            Integer cacheVal = cache.get(postId);
                            if (dbVal == null) dbVal = 0;
                            if (cacheVal == null) cacheVal = 0;
                            if (!dbVal.equals(cacheVal)) {
                                if (mismatchLogsPrinted.getAndIncrement() < mismatchLogLimit) {
                                    System.out.println("[WARN] Mismatch observed! db=" + dbVal + " cache=" + cacheVal + " (lastReturn=" + value + ")");
                                }
                            }
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneGate.countDown();
                }
            });
        }

        for (Runnable r : tasks) {
            pool.submit(r);
        }

        long begin = System.nanoTime();
        startGate.countDown();
        doneGate.await(5, TimeUnit.MINUTES);
        pool.shutdown();
        pool.awaitTermination(1, TimeUnit.MINUTES);
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - begin);

        Integer dbVal = db.getViewCount(postId);
        Integer cacheVal = cache.get(postId);
        int dbCount = dbVal == null ? 0 : dbVal;
        int cacheCount = cacheVal == null ? 0 : cacheVal;

        System.out.println("[RESULT] expected=" + expected
                + ", db=" + dbCount
                + ", cache=" + cacheCount
                + ", elapsedMs=" + elapsedMs);
        if (dbCount != expected || cacheCount != expected) {
            System.out.println("[SUMMARY] Inconsistency detected (as expected in naive version).");
        } else {
            System.out.println("[SUMMARY] Counts match (this would be unexpected for naive version).");
        }
    }
}


