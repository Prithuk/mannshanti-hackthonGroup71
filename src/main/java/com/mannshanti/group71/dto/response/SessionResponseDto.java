package com.mannshanti.group71.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public  class SessionResponseDto {
    private String sessionId;
    private String name;
    private Integer currentStreak;
    private Integer totalCheckins;
    private Long totalCapsules;
    private boolean isNewUser;
}