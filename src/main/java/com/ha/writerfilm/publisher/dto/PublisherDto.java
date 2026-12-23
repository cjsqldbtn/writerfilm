package com.ha.writerfilm.publisher.dto;

import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 출판사 목록 항목 (설계서 5.10). 계약 관련 값은 조회 기준(전체 또는 ?novelId= 작품)의 계약만으로 계산한다.
 */
@Getter
@Setter
@NoArgsConstructor
public class PublisherDto {
    private Long publisherId;
    private String publisherName;
    private String email;
    /** 메일 기록 수 (작품 기준과 무관한 전체 수. 출판사 삭제 시 함께 삭제된다) */
    private int mailCount;
    /** 기준 계약 수 */
    private int contractCount;
    /** ACTIVE(계약 진행/유효) / ENDED(계약 종료) / NONE(미계약) */
    private String contractState;
    /** '계약 출판사' 라벨 여부: 유효(ACTIVE) 계약이 있음 */
    private boolean contracted;
    /** 화면 표시용 라벨: 계약 출판사 / 계약 협의중 / 계약 종료 / 미계약 */
    private String contractLabel;
    /** 기준 계약 목록 (계약일 최신순) */
    private List<ContractDto> contracts;
}
