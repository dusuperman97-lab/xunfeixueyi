package com.project.platform.dto.miniapp;

import com.project.platform.entity.QuestionTestRecord;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class MiniappPracticeSubmitRequest {
    private Integer courseId;
    private Integer sectionId;
    private String idempotencyKey;
    private String clientSource;
    private List<QuestionTestRecord> records = new ArrayList<>();
}
