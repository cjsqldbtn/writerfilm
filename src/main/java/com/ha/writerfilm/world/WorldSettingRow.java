package com.ha.writerfilm.world;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** WORLD_SETTING 행 */
@Getter
@Setter
@NoArgsConstructor
public class WorldSettingRow {
    private Long settingId;
    private Long novelId;
    private String category;
    private String title;
    private String content;
}
