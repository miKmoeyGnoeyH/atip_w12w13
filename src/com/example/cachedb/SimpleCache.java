package com.example.cachedb;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class SimpleCache {
    private final ConcurrentMap<Long, Integer> cache = new ConcurrentHashMap<>();

    public Integer get(long postId) {
        return cache.get(postId);
    }

    public void put(long postId, int count) {
        cache.put(postId, count);
    }
}


