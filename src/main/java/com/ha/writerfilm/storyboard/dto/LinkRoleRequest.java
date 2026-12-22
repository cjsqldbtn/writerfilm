package com.ha.writerfilm.storyboard.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 연결 역할 변경. 생략 시 RELATED */
@Getter
@Setter
@NoArgsConstructor
public class LinkRoleRequest {
    private String linkRole;
}
