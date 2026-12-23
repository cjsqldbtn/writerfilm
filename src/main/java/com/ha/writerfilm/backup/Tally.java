package com.ha.writerfilm.backup;

import java.util.LinkedHashMap;
import java.util.Map;

/** 항목별 개수 집계 (0이 아닌 값만 남긴다, 키 순서는 BackupKeys.ORDER 우선) */
public final class Tally {
    private final Map<String, Integer> counts = new LinkedHashMap<>();

    public void add(String key) {
        add(key, 1);
    }

    public void add(String key, int n) {
        if (n != 0) {
            counts.merge(key, n, Integer::sum);
        }
    }

    public int get(String key) {
        return counts.getOrDefault(key, 0);
    }

    public void addAll(Tally other) {
        other.counts.forEach(this::add);
    }

    /** BackupKeys.ORDER 순서로 정렬한 복사본 */
    public Map<String, Integer> toMap() {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String key : BackupKeys.ORDER) {
            if (counts.containsKey(key)) {
                result.put(key, counts.get(key));
            }
        }
        counts.forEach(result::putIfAbsent);
        return result;
    }
}
