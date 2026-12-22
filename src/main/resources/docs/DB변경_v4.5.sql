-- ============================================================================
-- 웹소설 통합 집필 관리 시스템 - DB 변경 스크립트 v4.4 → v4.5 (Oracle 11g)
-- 사용자 요청 (2026-12-22): 작품 순서·캐릭터 순서를 드래그 앤 드롭으로 변경
-- 컬럼 추가와 초기값 설정만 하며 기존 데이터는 삭제하지 않는다.
-- ============================================================================

-- [1] 작품 표시 순서 (회원별). 기존 작품은 지금 화면 순서(최근 등록 순)를 그대로 유지한다.
--     새 작품은 맨 위(가장 작은 값 - 1)에 추가된다.
ALTER TABLE NOVEL ADD (DISPLAY_ORDER NUMBER(10) DEFAULT 0 NOT NULL);
COMMENT ON COLUMN NOVEL.DISPLAY_ORDER IS '작품 목록 표시 순서 (회원별, 작은 값이 위)';

MERGE INTO NOVEL n
USING (SELECT NOVEL_ID,
              ROW_NUMBER() OVER (PARTITION BY MEMBER_ID ORDER BY NOVEL_ID DESC) AS RN
         FROM NOVEL) s
   ON (n.NOVEL_ID = s.NOVEL_ID)
 WHEN MATCHED THEN UPDATE SET n.DISPLAY_ORDER = s.RN;

-- [2] 캐릭터 표시 순서 (작품별). 기존 캐릭터는 지금 화면 순서(등록 순)를 유지한다.
--     새 캐릭터는 맨 아래(가장 큰 값 + 1)에 추가된다.
ALTER TABLE CHARACTER ADD (DISPLAY_ORDER NUMBER(10) DEFAULT 0 NOT NULL);
COMMENT ON COLUMN CHARACTER.DISPLAY_ORDER IS '캐릭터 목록 표시 순서 (작품별, 작은 값이 위)';

MERGE INTO CHARACTER c
USING (SELECT CHARACTER_ID,
              ROW_NUMBER() OVER (PARTITION BY NOVEL_ID ORDER BY CHARACTER_ID) AS RN
         FROM CHARACTER) s
   ON (c.CHARACTER_ID = s.CHARACTER_ID)
 WHEN MATCHED THEN UPDATE SET c.DISPLAY_ORDER = s.RN;

COMMIT;

-- [3] 인덱스: 목록 조회 정렬용. IDX_NOVEL_MEMBER, IDX_CHAR_NOVEL을 정렬 컬럼까지 포함하도록 교체
DROP INDEX IDX_NOVEL_MEMBER;
CREATE INDEX IDX_NOVEL_MEMBER ON NOVEL (MEMBER_ID, IS_DELETED, DISPLAY_ORDER);
DROP INDEX IDX_CHAR_NOVEL;
CREATE INDEX IDX_CHAR_NOVEL ON CHARACTER (NOVEL_ID, DISPLAY_ORDER);
