package com.hxf.exambackend01.common;

/**
 * 考试规则常量。
 *
 * <p>把「多少算违规」这类业务规则集中在一处：阈值调整时只改这里，
 * 后端判违规、前端展示规则读同一个值。</p>
 */
public final class ExamRule {

    private ExamRule() {
    }

    /** 切屏违规阈值：超过这个次数即标记为切屏违规（第 14 周定） */
    public static final int SWITCH_VIOLATION_LIMIT = 3;

    /**
     * 判断切屏次数是否构成违规。
     *
     * <p>次数为空（学生端没有上报）按不违规处理；该值只用于展示与导出，
     * 不落库，规则调整后历史数据自动按新阈值重算。</p>
     */
    public static boolean isSwitchViolation(Integer switchCount) {
        return switchCount != null && switchCount > SWITCH_VIOLATION_LIMIT;
    }
}
