package com.example.cachedb;

import java.util.concurrent.ThreadLocalRandom;

public class ViewServiceNaive {
    private final MemoryDatabase database;
    private final SimpleCache cache;

    public ViewServiceNaive(MemoryDatabase database, SimpleCache cache) {
        this.database = database;
        this.cache = cache;
    }

    /**
     * 조회 API (의도적으로 레이스 조건이 있는 naive 버전)
     * 단계:
     * 1) 캐시에서 조회수 읽기
     * 2) 캐시 미스면 DB에서 읽고 캐시에 저장
     * 3) 조회수 +1
     * 4) DB에 저장
     * 5) 캐시에 저장
     * 6) 최종 조회수 반환
     */
    public int viewPost(long postId) {
        // 1) 캐시에서 조회
        Integer count = cache.get(postId);
        randomTinySleep();

        // 2) 캐시 미스면 DB에서 읽고 캐시에 채움
        if (count == null) {
            Integer fromDb = database.getViewCount(postId);
            count = (fromDb == null) ? 0 : fromDb;
            cache.put(postId, count);
        }
        randomTinySleep();

        // 3) 증가
        int newCount = count + 1;
        randomTinySleep();

        // 4) DB에 저장
        database.saveViewCount(postId, newCount);
        randomTinySleep();

        // 5) 캐시에 저장
        cache.put(postId, newCount);

        // 6) 최종 반환
        return newCount;
    }

    private static void randomTinySleep() {
        try {
            // 0~2ms 정도의 짧은 랜덤 지연으로 타이밍 이슈를 증폭
            Thread.sleep(ThreadLocalRandom.current().nextInt(0, 3));
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }
}


