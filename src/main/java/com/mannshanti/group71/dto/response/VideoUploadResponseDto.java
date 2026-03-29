package com.mannshanti.group71.dto.response;


import com.mannshanti.group71.dto.request.VideoAnalysisDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VideoUploadResponseDto {
    private String tempVideoPath;
    private VideoAnalysisDto analysis;
}
