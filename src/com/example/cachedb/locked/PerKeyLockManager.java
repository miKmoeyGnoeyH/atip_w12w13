package com.example.cachedb.locked;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;

public class PerKeyLockManager {
    private final ConcurrentMap<Long, ReentrantLock> lockByKey = new ConcurrentHashMap<>();

    public ReentrantLock getLock(long key) {
        return lockByKey.computeIfAbsent(key, k -> new ReentrantLock());
    }
}


