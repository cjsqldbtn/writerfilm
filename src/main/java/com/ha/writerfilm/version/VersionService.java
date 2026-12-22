package com.ha.writerfilm.version;

import java.util.List;

import com.ha.writerfilm.version.dto.VersionCreateRequest;
import com.ha.writerfilm.version.dto.VersionDetailDto;
import com.ha.writerfilm.version.dto.VersionRestoreRequest;
import com.ha.writerfilm.version.dto.VersionRestoreResult;
import com.ha.writerfilm.version.dto.VersionSummaryDto;

/** 원고 버전 관리 (설계서 5.5) */
public interface VersionService {
    List<VersionSummaryDto> getVersions(Long memberId, Long chapterId);

    VersionDetailDto getVersion(Long memberId, Long versionId);

    VersionSummaryDto createManual(Long memberId, Long chapterId, VersionCreateRequest request);

    VersionSummaryDto updateMemo(Long memberId, Long versionId, String memo);

    void deleteVersion(Long memberId, Long versionId);

    VersionRestoreResult restore(Long memberId, Long versionId, VersionRestoreRequest request);
}
