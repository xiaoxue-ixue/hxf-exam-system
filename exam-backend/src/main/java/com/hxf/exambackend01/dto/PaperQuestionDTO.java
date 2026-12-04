package com.hxf.exambackend01.dto;

import lombok.Data;

/**
 * 试卷中的一道题（前端组卷时提交的最小信息）。
 * 注意：没有总分、没有题干——题干只是给用户看的，保存时不需要。
 */
@Data
public class PaperQuestionDTO {
    private Long questionId;
    /** 这道题在这份卷子里的分值 */
    private Integer score;
    /** 这道题在这份卷子里的顺序（从 1 开始） */
    private Integer seq;
}
