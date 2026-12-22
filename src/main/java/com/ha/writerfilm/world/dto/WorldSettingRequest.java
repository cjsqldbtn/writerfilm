package com.ha.writerfilm.world.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class WorldSettingRequest {
    private String category;
    private String title;
    private String content;
}
