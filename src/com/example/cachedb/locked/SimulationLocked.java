package com.example.cachedb.locked;

import com.example.cachedb.MemoryDatabase;
import com.example.cachedb.SimpleCache;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class SimulationLocked {
    public static void main(String[] args) throws Exception {
        int threads = args.length >= 1 ? Integer.parseInt(args[0]) : 50;
        int iterationsPerThread = args.length >= 2 ? Integer.parseInt(args[1]) : 500;
        long postId = 1L;
        int expected = threads * iterationsPerThread;

        MemoryDatabase db = new MemoryDatabase();
        SimpleCache cache = new SimpleCache();
        PerKeyLockManager lockManager = new PerKeyLockManager();
        ViewServiceLocked service = new ViewServiceLocked(db, cache, lockManager);

        System.out.println("[RUN-LOCKED] threads=" + threads + ", iterationsPerThread=" + iterationsPerThread
                + ", totalExpected=" + expected);

        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch doneGate = new CountDownLatch(threads);
        ExecutorService pool = Executors.newFixedThreadPool(threads);

        List<Runnable> tasks = new ArrayList<>(threads);
        for (int t = 0; t < threads; t++) {
            tasks.add(() -> {
                try {
                    startGate.await();
                    for (int i = 0; i < iterationsPerThread; i++) {
                        service.viewPost(postId);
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

        System.out.println("[RESULT-LOCKED] expected=" + expected
                + ", db=" + dbCount
                + ", cache=" + cacheCount
                + ", elapsedMs=" + elapsedMs);
        if (dbCount == expected && cacheCount == expected) {
            System.out.println("[SUMMARY-LOCKED] Counts match as expected with per-key lock.");
        } else {
            System.out.println("[SUMMARY-LOCKED] Unexpected inconsistency; check locking logic.");
        }
    }
}


