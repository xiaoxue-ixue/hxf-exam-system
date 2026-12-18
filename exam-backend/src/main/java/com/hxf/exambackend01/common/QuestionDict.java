package com.hxf.exambackend01.common;

import java.util.Arrays;
import java.util.Map;

/**
 * 题目字典：题型与难度的「编码 ↔ 中文名」换算，后端唯一一份。
 *
 * <p>第 15 周之前，同一张题型表在多个 Service 里各存了一份（常量数组、中文映射、
 * 字符串枚举映射、私有判题方法），改一处容易漏其他处。这里统一收口。</p>
 *
 * <p>三类编码要分清：</p>
 * <ul>
 *   <li>{@code 1..5}：数据库 {@code question.type} 的存储值；</li>
 *   <li>{@code SINGLE/MULTI/JUDGE/FILL/SHORT}：前端表单用的字符串枚举；</li>
 *   <li>{@code 单选题 / 多选题 / 判断题 / 填空题 / 简答题}：Excel 导入导出与人读界面用的中文名。</li>
 * </ul>
 */
public final class QuestionDict {

    /** 题型编码：单选 */
    public static final int TYPE_SINGLE = 1;
    /** 题型编码：多选 */
    public static final int TYPE_MULTI = 2;
    /** 题型编码：判断 */
    public static final int TYPE_JUDGE = 3;
    /** 题型编码：填空 */
    public static final int TYPE_FILL = 4;
    /** 题型编码：简答 */
    public static final int TYPE_SHORT = 5;

    /** 题型中文名，下标即编码；0 位空出，让 1~5 对上数据库的值 */
    private static final String[] TYPE_NAMES = {"", "单选题", "多选题", "判断题", "填空题", "简答题"};
    /** Excel 里的中文题型 → 编码 */
    private static final Map<String, Integer> TYPE_NAME_TO_CODE = Map.of(
            "单选题", TYPE_SINGLE, "多选题", TYPE_MULTI, "判断题", TYPE_JUDGE,
            "填空题", TYPE_FILL, "简答题", TYPE_SHORT);
    /** 前端表单的字符串枚举 → 编码 */
    private static final Map<String, Integer> TYPE_FLAG_TO_CODE = Map.of(
            "SINGLE", TYPE_SINGLE, "MULTI", TYPE_MULTI, "JUDGE", TYPE_JUDGE,
            "FILL", TYPE_FILL, "SHORT", TYPE_SHORT);
    /** 难度中文名，下标即编码 */
    private static final String[] DIFF_NAMES = {"", "简单", "中等", "困难"};
    /** Excel 里的中文难度 → 编码 */
    private static final Map<String, Integer> DIFF_NAME_TO_CODE = Map.of(
            "简单", 1, "中等", 2, "困难", 3);

    private QuestionDict() {
    }

    /**
     * 题型编码 → 中文名。
     *
     * <p>非法编码（null、0、负数、超过 5）统一返回「未知」，不抛异常也不越界；
     * 这样脏数据不会再把导出或列表接口打成数组越界。</p>
     */
    public static String typeName(Integer type) {
        if (type == null || type < 1 || type >= TYPE_NAMES.length) {
            return "未知";
        }
        return TYPE_NAMES[type];
    }

    /** Excel 里的中文题型 → 编码；不认识返回 null（由调用方决定报什么错） */
    public static Integer typeCodeOfName(String name) {
        if (name == null) {
            return null;
        }
        return TYPE_NAME_TO_CODE.get(name.trim());
    }

    /**
     * 可读的题型清单：「单选题/多选题/判断题/填空题/简答题」。
     *
     * <p>导入报错文案直接用它，避免业务代码里再写一份与字典并行的清单。</p>
     */
    public static String typeNamesText() {
        return String.join("/", Arrays.copyOfRange(TYPE_NAMES, 1, TYPE_NAMES.length));
    }

    /** 前端表单的字符串枚举 → 编码；不认识返回 null（大小写敏感） */
    public static Integer typeCodeOfFlag(String flag) {
        if (flag == null) {
            return null;
        }
        return TYPE_FLAG_TO_CODE.get(flag.trim());
    }

    /**
     * 是否客观题：单选、多选、判断（需求 F-67）。
     *
     * <p>交卷自动判分与教师阅卷必须共用这一份口径，否则会出现
     * 「系统判了分、教师还能改分」的自相矛盾。</p>
     */
    public static boolean isObjective(Integer type) {
        return type != null && (type == TYPE_SINGLE || type == TYPE_MULTI || type == TYPE_JUDGE);
    }

    /** 难度编码 → 中文名；非法编码返回「未知」 */
    public static String difficultyName(Integer difficulty) {
        if (difficulty == null || difficulty < 1 || difficulty >= DIFF_NAMES.length) {
            return "未知";
        }
        return DIFF_NAMES[difficulty];
    }

    /** Excel 里的中文难度 → 编码；不认识返回 null */
    public static Integer difficultyCodeOfName(String name) {
        if (name == null) {
            return null;
        }
        return DIFF_NAME_TO_CODE.get(name.trim());
    }
}
