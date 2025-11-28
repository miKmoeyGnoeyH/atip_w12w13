package com.example.cachedb;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class MemoryDatabase {
    private final ConcurrentMap<Long, Integer> viewCountByPostId = new ConcurrentHashMap<>();

    public Integer getViewCount(long postId) {
        return viewCountByPostId.get(postId);
    }

    public void saveViewCount(long postId, int newCount) {
        viewCountByPostId.put(postId, newCount);
    }
}


