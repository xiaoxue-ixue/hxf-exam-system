package com.hxf.exambackend01.service.impl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 判分口径单元测试（纯 Java，不启动 Spring、不连数据库）。
 *
 * <p>覆盖需求 F-67 的分界线与三种客观题的比较规则：
 * 题型 1~3 自动判分，4 填空与 5 简答不判分。</p>
 *
 * <p>这些断言故意写成「具体值比较」，把 {@code OBJECTIVE_MAX_TYPE} 改成 4
 * 或把多选改成顺序敏感时，测试会立即变红。</p>
 */
class AnswerJudgeTest {

    @Test
    @DisplayName("客观题范围：1~3 是客观题，4 填空与 5 简答不是")
    void objectiveRange() {
        assertTrue(ExamResultServiceImpl.isObjective(1), "单选题应为客观题");
        assertTrue(ExamResultServiceImpl.isObjective(2), "多选题应为客观题");
        assertTrue(ExamResultServiceImpl.isObjective(3), "判断题应为客观题");
        assertFalse(ExamResultServiceImpl.isObjective(4), "填空题应留给教师阅卷");
        assertFalse(ExamResultServiceImpl.isObjective(5), "简答题应留给教师阅卷");
        assertFalse(ExamResultServiceImpl.isObjective(0), "0 不是合法题型");
        assertFalse(ExamResultServiceImpl.isObjective(null), "题型为空时不能判为客观题");
    }

    @Test
    @DisplayName("单选：答案相同判对，大小写不敏感，不同判错")
    void singleChoice() {
        assertTrue(ExamResultServiceImpl.isCorrect(1, "B", "B"));
        assertTrue(ExamResultServiceImpl.isCorrect(1, "b", "B"), "单选应忽略大小写");
        assertFalse(ExamResultServiceImpl.isCorrect(1, "C", "B"));
        assertFalse(ExamResultServiceImpl.isCorrect(1, "AB", "B"));
    }

    @Test
    @DisplayName("多选：顺序无关、全角逗号可识别、集合不同判错")
    void multiChoice() {
        assertTrue(ExamResultServiceImpl.isCorrect(2, "C,A", "A,C"), "多选顺序无关");
        assertTrue(ExamResultServiceImpl.isCorrect(2, "a,c", "A,C"), "多选忽略大小写");
        assertTrue(ExamResultServiceImpl.isCorrect(2, "A，C", "A,C"), "全角逗号应转半角");
        assertTrue(ExamResultServiceImpl.isCorrect(2, " A , C ", "A,C"), "多余空格应去掉");
        assertFalse(ExamResultServiceImpl.isCorrect(2, "A,B", "A,C"));
        assertFalse(ExamResultServiceImpl.isCorrect(2, "A", "A,C"), "少选不得分");
        assertFalse(ExamResultServiceImpl.isCorrect(2, "A,B,C", "A,C"), "多选不得分");
    }

    @Test
    @DisplayName("判断：对/错严格比较")
    void judge() {
        assertTrue(ExamResultServiceImpl.isCorrect(3, "对", "对"));
        assertTrue(ExamResultServiceImpl.isCorrect(3, "错", "错"));
        assertFalse(ExamResultServiceImpl.isCorrect(3, "错", "对"));
    }

    @Test
    @DisplayName("空答案与空白答案一律判错，不抛异常")
    void blankAnswers() {
        assertFalse(ExamResultServiceImpl.isCorrect(1, null, "B"));
        assertFalse(ExamResultServiceImpl.isCorrect(1, "B", null));
        assertFalse(ExamResultServiceImpl.isCorrect(1, "", "B"));
        assertFalse(ExamResultServiceImpl.isCorrect(1, "   ", "B"));
        assertFalse(ExamResultServiceImpl.isCorrect(2, "", "A,C"));
    }

    @Test
    @DisplayName("归一化：去空白、全角逗号转半角")
    void normalize() {
        assertEquals("HelloWorld", ExamResultServiceImpl.normalize(" Hello World "));
        assertEquals("A,C", ExamResultServiceImpl.normalize("A，C"));
        assertEquals("", ExamResultServiceImpl.normalize(null));
    }

    @Test
    @DisplayName("多选排序：去空项、转大写、按字典序拼接")
    void splitSort() {
        assertEquals("A,C", ExamResultServiceImpl.splitSort("C,A"));
        assertEquals("A,C", ExamResultServiceImpl.splitSort("a,,c,"));
    }
}