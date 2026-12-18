package com.hxf.exambackend01.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 题目字典的单元测试（纯单元：不启动 Spring、不连数据库）。
 *
 * <p>每个方法都取合法值、边界值、非法值三类，而不是只测一个「正常情况」；
 * 字典同时承担了防越界职责，只测 type=1 永远发现不了脏数据导致的数组越界。</p>
 */
class QuestionDictTest {

    @Test
    @DisplayName("题型编码转中文名：1~5 各有其名")
    void typeNameKnownCodes() {
        assertEquals("单选题", QuestionDict.typeName(1));
        assertEquals("多选题", QuestionDict.typeName(2));
        assertEquals("判断题", QuestionDict.typeName(3));
        assertEquals("填空题", QuestionDict.typeName(4));
        assertEquals("简答题", QuestionDict.typeName(5));
    }

    @Test
    @DisplayName("题型编码转中文名：0、负数、超界、null 都返回未知（边界值）")
    void typeNameIllegalCodes() {
        assertEquals("未知", QuestionDict.typeName(0));
        assertEquals("未知", QuestionDict.typeName(-1));
        assertEquals("未知", QuestionDict.typeName(6));
        assertEquals("未知", QuestionDict.typeName(Integer.MAX_VALUE));
        assertEquals("未知", QuestionDict.typeName(null));
    }

    @Test
    @DisplayName("中文题型转编码：容忍首尾空格，不认识返回 null")
    void typeCodeOfName() {
        assertEquals(1, QuestionDict.typeCodeOfName("单选题"));
        assertEquals(1, QuestionDict.typeCodeOfName(" 单选题 "));
        assertEquals(5, QuestionDict.typeCodeOfName("  简答题  "));
        assertNull(QuestionDict.typeCodeOfName("选择题"));
        assertNull(QuestionDict.typeCodeOfName(""));
        assertNull(QuestionDict.typeCodeOfName("   "));
        assertNull(QuestionDict.typeCodeOfName(null));
    }

    @Test
    @DisplayName("前端字符串枚举转编码：大小写敏感，不认识返回 null")
    void typeCodeOfFlag() {
        assertEquals(1, QuestionDict.typeCodeOfFlag("SINGLE"));
        assertEquals(2, QuestionDict.typeCodeOfFlag("MULTI"));
        assertEquals(3, QuestionDict.typeCodeOfFlag("JUDGE"));
        assertEquals(4, QuestionDict.typeCodeOfFlag("FILL"));
        assertEquals(5, QuestionDict.typeCodeOfFlag("SHORT"));
        assertEquals(5, QuestionDict.typeCodeOfFlag("  SHORT  "));
        // 前端一直传大写；这里锁定「大小写敏感」的行为
        assertNull(QuestionDict.typeCodeOfFlag("single"));
        assertNull(QuestionDict.typeCodeOfFlag("UNKNOWN"));
        assertNull(QuestionDict.typeCodeOfFlag(null));
    }

    @Test
    @DisplayName("客观题判定：1/2/3 是客观题，4/5 与非法值不是（判分的分界线）")
    void isObjective() {
        assertTrue(QuestionDict.isObjective(1));
        assertTrue(QuestionDict.isObjective(2));
        assertTrue(QuestionDict.isObjective(3));
        assertFalse(QuestionDict.isObjective(4));
        assertFalse(QuestionDict.isObjective(5));
        assertFalse(QuestionDict.isObjective(0));
        assertFalse(QuestionDict.isObjective(-1));
        assertFalse(QuestionDict.isObjective(6));
        assertFalse(QuestionDict.isObjective(null));
    }

    @Test
    @DisplayName("难度：1~3 有名字，0/4/null 返回未知")
    void difficultyName() {
        assertEquals("简单", QuestionDict.difficultyName(1));
        assertEquals("中等", QuestionDict.difficultyName(2));
        assertEquals("困难", QuestionDict.difficultyName(3));
        assertEquals("未知", QuestionDict.difficultyName(0));
        assertEquals("未知", QuestionDict.difficultyName(-1));
        assertEquals("未知", QuestionDict.difficultyName(4));
        assertEquals("未知", QuestionDict.difficultyName(null));
    }

    @Test
    @DisplayName("中文难度转编码：容忍首尾空格，不认识返回 null")
    void difficultyCodeOfName() {
        assertEquals(1, QuestionDict.difficultyCodeOfName("简单"));
        assertEquals(1, QuestionDict.difficultyCodeOfName(" 简单 "));
        assertEquals(2, QuestionDict.difficultyCodeOfName("中等"));
        assertEquals(3, QuestionDict.difficultyCodeOfName("困难"));
        assertEquals(3, QuestionDict.difficultyCodeOfName(" 困难  "));
        assertNull(QuestionDict.difficultyCodeOfName("很难"));
        assertNull(QuestionDict.difficultyCodeOfName(""));
        assertNull(QuestionDict.difficultyCodeOfName(null));
    }

    @Test
    @DisplayName("可读清单按编码顺序拼接（导入报错文案直接用它）")
    void typeNamesText() {
        assertEquals("单选题/多选题/判断题/填空题/简答题", QuestionDict.typeNamesText());
    }
}
