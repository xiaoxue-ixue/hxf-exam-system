package com.hxf.exambackend01.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 切屏违规规则的单元测试（纯单元）。
 *
 * <p>阈值的定义是「超过 3 次算违规」，3 与 4 就是唯一需要盯住的一对数字。
 * 只写一个「5 次算违规」的用例，把 &gt; 写成 &gt;= 也照样能过。</p>
 */
class ExamRuleTest {

    @Test
    @DisplayName("阈值本身是 3（锁定口径，改它必须先改这条用例）")
    void limitIsThree() {
        assertEquals(3, ExamRule.SWITCH_VIOLATION_LIMIT);
    }

    @Test
    @DisplayName("边界值：3 次不算违规，4 次才算")
    void boundary() {
        assertFalse(ExamRule.isSwitchViolation(3), "3 次是允许的（阈值是「超过 3」）");
        assertTrue(ExamRule.isSwitchViolation(4), "4 次已超过阈值");
    }

    @Test
    @DisplayName("下边界：0、1、2 次都不算违规")
    void belowBoundary() {
        assertFalse(ExamRule.isSwitchViolation(0));
        assertFalse(ExamRule.isSwitchViolation(1));
        assertFalse(ExamRule.isSwitchViolation(2));
        assertFalse(ExamRule.isSwitchViolation(-1), "非法负数也不应被判违规");
    }

    @Test
    @DisplayName("上边界之外：100 次仍然算违规（不是只认 4）")
    void farAboveBoundary() {
        assertTrue(ExamRule.isSwitchViolation(100));
        assertTrue(ExamRule.isSwitchViolation(Integer.MAX_VALUE));
    }

    @Test
    @DisplayName("没有上报（null）不算违规：没数据不等于违规")
    void nullMeansNoData() {
        assertFalse(ExamRule.isSwitchViolation(null));
    }
}
