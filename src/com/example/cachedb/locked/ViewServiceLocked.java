package com.example.cachedb.locked;

import com.example.cachedb.MemoryDatabase;
import com.example.cachedb.SimpleCache;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.locks.ReentrantLock;

public class ViewServiceLocked {
    private final MemoryDatabase database;
    private final SimpleCache cache;
    private final PerKeyLockManager lockManager;

    public ViewServiceLocked(MemoryDatabase database, SimpleCache cache, PerKeyLockManager lockManager) {
        this.database = database;
        this.cache = cache;
        this.lockManager = lockManager;
    }

    /**
     * 게시글 ID 단위 락으로 전체 read-modify-write 구간을 원자화
     */
    public int viewPost(long postId) {
        ReentrantLock lock = lockManager.getLock(postId);
        lock.lock();
        try {
            Integer count = cache.get(postId);
            randomTinySleep();

            if (count == null) {
                Integer fromDb = database.getViewCount(postId);
                count = (fromDb == null) ? 0 : fromDb;
                cache.put(postId, count);
            }
            randomTinySleep();

            int newCount = count + 1;
            randomTinySleep();

            database.saveViewCount(postId, newCount);
            randomTinySleep();

            cache.put(postId, newCount);
            return newCount;
        } finally {
            lock.unlock();
        }
    }

    private static void randomTinySleep() {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextInt(0, 3));
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }
}


