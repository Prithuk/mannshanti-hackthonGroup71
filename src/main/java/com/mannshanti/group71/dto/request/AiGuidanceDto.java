package com.mannshanti.group71.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiGuidanceDto {
    private String guidance;
    private String wisdomQuote;
    private String wisdomSource;
    private String breathingTechnique; // recommended breathing
}
