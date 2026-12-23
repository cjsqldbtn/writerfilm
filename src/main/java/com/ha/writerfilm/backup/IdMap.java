package com.ha.writerfilm.backup;

import java.util.HashMap;
import java.util.Map;

/**
 * 파일 안 원래 ID → 복원으로 새로 받은 ID. 항목 종류마다 하나씩 쓴다.
 * 원래 ID가 null이거나 등록되지 않았으면 null (참조 대상 없음).
 */
public final class IdMap {
    private final Map<Long, Long> map = new HashMap<>();

    /** oldId가 null이면 등록하지 않는다 (파일 안에서 참조될 수 없는 항목) */
    public void put(Long oldId, Long newId) {
        if (oldId != null) {
            map.put(oldId, newId);
        }
    }

    public Long get(Long oldId) {
        return oldId == null ? null : map.get(oldId);
    }

    public boolean contains(Long oldId) {
        return oldId != null && map.containsKey(oldId);
    }

    public int size() {
        return map.size();
    }
}
