package com.ha.writerfilm.backup;

/**
 * 복원에서 새 ID를 받는 시퀀스. 매퍼 SQL에 이름을 그대로 넣으므로(${sequence}) 이 enum 값만 허용한다.
 */
public enum BackupSequence {
    SEQ_NOVEL_ID, SEQ_CHAPTER_ID, SEQ_SB_CHAPTER_ID, SEQ_SB_ITEM_ID, SEQ_CHAR_FIELD_ID, SEQ_CHARACTER_ID,
    SEQ_TEMPLATE_ID, SEQ_WORLD_ID, SEQ_PUBLISHER_ID, SEQ_CONTRACT_ID
}
