<template>
    <view class="page">
        <view v-if="loading" class="tip">加载中…</view>
        <view v-else-if="loadError" class="empty">
            <text class="empty-title">{{ loadError }}</text>
            <text class="empty-desc">交卷后需等考试结束才能查看成绩与解析</text>
        </view>
        <template v-else>
            <!-- 成绩汇总 -->
            <view class="summary">
                <text class="summary-name">{{ result.examName }}</text>
                <view class="score-row">
                    <text class="score">{{ result.totalScore }}</text>
                    <text class="score-unit">/ {{ result.paperScore }} 分</text>
                </view>
                <view class="summary-tags">
                    <text class="tag" :class="result.isPass ? 'tag-pass' : 'tag-fail'">
                        {{ result.status === 0 ? '待阅卷' : (result.isPass ? '及格' : '不及格') }}
                    </text>
                    <text class="tag tag-pass-score">客观题 {{ result.objectiveScore }} 分</text>
                    <text class="tag tag-pass-score">主观题 {{ result.subjectiveScore }} 分</text>
                </view>
                <text class="summary-meta">交卷时间：{{ formatDateTime(result.submitTime) }}</text>
            </view>

            <!-- 错题统计 -->
            <view class="card">
                <view class="card-title">错题统计</view>
                <view class="stat-row">
                    <view class="stat">
                        <text class="stat-num">{{ wrongList.length }}</text>
                        <text class="stat-label">错题数</text>
                    </view>
                    <view class="stat">
                        <text class="stat-num">{{ objectiveCount }}</text>
                        <text class="stat-label">客观题</text>
                    </view>
                    <view class="stat">
                        <text class="stat-num">{{ accuracy }}%</text>
                        <text class="stat-label">正确率</text>
                    </view>
                </view>
            </view>

            <!-- 逐题解析 -->
            <view class="section-title">题目解析</view>
            <view class="filter-row">
                <text class="filter-count">共 {{ details.length }} 题 · 错题 {{ wrongList.length }} 题</text>
                <view class="filter-toggle" :class="{ on: wrongOnly }" @click="wrongOnly = !wrongOnly">
                    <text>{{ wrongOnly ? '只看错题（已开）' : '只看错题' }}</text>
                </view>
            </view>
            <view v-if="visibleDetails.length === 0" class="empty-tip">
                <text>{{ wrongOnly ? '没有错题，这一场客观题全对' : '暂无题目解析' }}</text>
            </view>
            <view v-for="item in visibleDetails" :key="item.questionId" class="qcard">
                <view class="qhead">
                    <text class="qno">第 {{ item.seq }} 题</text>
                    <text class="qtype">{{ item.typeName }}</text>
                    <text class="qscore">{{ item.maxScore }} 分</text>
                    <text class="qresult" :class="resultClass(item)">
                        {{ resultText(item) }}
                    </text>
                </view>
                <text class="stem">{{ item.stem }}</text>

                <!-- 选项：正确项标绿，学生选错标红 -->
                <view v-if="item.type === 1 || item.type === 2 || item.type === 3" class="options">
                    <view
                        v-for="opt in optionsOf(item)"
                        :key="opt.label"
                        class="option"
                        :class="optionClass(item, opt.label)"
                    >
                        <text class="opt-label">{{ opt.label }}</text>
                        <text class="opt-text">{{ opt.text }}</text>
                    </view>
                </view>

                <view class="answer-line">
                    <text class="answer-label">我的答案</text>
                    <text class="answer-value" :class="{ wrong: isWrong(item) }">{{ showAnswer(item, item.studentAnswer) }}</text>
                </view>
                <view class="answer-line">
                    <text class="answer-label">正确答案</text>
                    <text class="answer-value right">{{ showAnswer(item, item.correctAnswer) }}</text>
                </view>
                <view v-if="item.analysis" class="analysis">
                    <text class="analysis-title">解析</text>
                    <text class="analysis-text">{{ item.analysis }}</text>
                </view>
            </view>
        </template>
    </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { requireLogin } from '@/utils/auth.js'
import { getMyResult, getMyDetail } from '@/api/exam.js'
import { getOptions } from '@/utils/question.js'
import { formatDateTime } from '@/utils/format.js'

const examId = ref(null)
const result = ref({})
const details = ref([])
const loading = ref(true)
const loadError = ref('')
const wrongOnly = ref(false)

/** 客观题数量与正确率：只统计系统自动判分的题 */
const objectiveCount = computed(() => details.value.filter((d) => d.objective).length)
const accuracy = computed(() => {
    if (objectiveCount.value === 0) return 0
    const right = details.value.filter((d) => d.objective && d.isCorrect === 1).length
    return Math.round((right / objectiveCount.value) * 100)
})

/** 错题：客观题答错 */
const wrongList = computed(() => details.value.filter((d) => d.objective && d.isCorrect === 0))
const visibleDetails = computed(() =>
    wrongOnly.value ? details.value.filter((d) => d.objective && d.isCorrect === 0) : details.value
)

onLoad(async (options) => {
    if (!requireLogin()) return
    examId.value = Number(options.id)
    try {
        // 两个接口没有依赖关系，并发请求减少等待
        const [r, d] = await Promise.all([getMyResult(examId.value), getMyDetail(examId.value)])
        result.value = r
        details.value = d
    } catch (e) {
        loadError.value = e.message || '暂时不能查看成绩'
    } finally {
        loading.value = false
    }
})

function optionsOf(item) {
    // 判断题后端不存选项，这里复用答题页的工具造出"对 / 错"
    return getOptions(item)
}

function isWrong(item) {
    return item.objective && item.isCorrect === 0
}

function resultText(item) {
    if (!item.objective) {
        return item.score === null || item.score === undefined ? '待阅卷' : item.score + ' 分'
    }
    return item.isCorrect === 1 ? '答对' : '答错'
}

function resultClass(item) {
    if (!item.objective) {
        return (item.score === null || item.score === undefined) ? 'q-pending' : 'q-right'
    }
    return item.isCorrect === 1 ? 'q-right' : 'q-wrong'
}

function optionClass(item, label) {
    const correct = parseLabels(item.correctAnswer).includes(label)
    const chosen = parseLabels(item.studentAnswer).includes(label)
    if (correct) return 'opt-correct'
    if (chosen) return 'opt-wrong'
    return ''
}

/** 把 "A,C" 拆成 ['A','C']；填空/简答的整段文本不会命中选项，返回空数组 */
function parseLabels(value) {
    if (!value) return []
    return String(value).split(',').map((s) => s.trim()).filter(Boolean)
}

/** 判断题把 A/B 显示成"对/错"，选择题原样，填空/简答显示文本 */
function showAnswer(item, value) {
    if (!value) return '未作答'
    if (item.type === 3) {
        return String(value).split(',').map((v) => (v.trim() === 'A' ? '对' : v.trim() === 'B' ? '错' : v)).join('、')
    }
    return value
}
</script>

<style scoped>
.page {
    min-height: 100vh;
    background-color: #f0fdfa;
    padding-bottom: 40rpx;
}
.tip {
    padding: 120rpx 0;
    text-align: center;
    font-size: 26rpx;
    color: #999999;
}
.empty {
    padding: 120rpx 40rpx;
    display: flex;
    flex-direction: column;
    align-items: center;
}
.empty-title {
    font-size: 30rpx;
    color: #666666;
}
.empty-desc {
    margin-top: 16rpx;
    font-size: 24rpx;
    color: #999999;
}
.summary {
    padding: 50rpx 40rpx;
    background: linear-gradient(135deg, #0b3b36 0%, #0d9488 100%);
    display: flex;
    flex-direction: column;
}
.summary-name {
    font-size: 32rpx;
    color: #ffffff;
}
.score-row {
    margin-top: 20rpx;
    display: flex;
    align-items: baseline;
}
.score {
    font-size: 84rpx;
    font-weight: bold;
    color: #ffffff;
}
.score-unit {
    margin-left: 12rpx;
    font-size: 28rpx;
    color: rgba(255, 255, 255, 0.85);
}
.summary-tags {
    margin-top: 16rpx;
    display: flex;
    flex-wrap: wrap;
}
.tag {
    margin-right: 16rpx;
    margin-bottom: 8rpx;
    padding: 6rpx 18rpx;
    font-size: 22rpx;
    border-radius: 20rpx;
    background-color: rgba(255, 255, 255, 0.2);
    color: #ffffff;
}
.tag-pass {
    background-color: #18a058;
}
.tag-fail {
    background-color: #dd524d;
}
.summary-meta {
    margin-top: 16rpx;
    font-size: 24rpx;
    color: rgba(255, 255, 255, 0.85);
}
.card {
    margin: 24rpx;
    padding: 28rpx;
    background-color: #ffffff;
    border-radius: 16rpx;
}
.card-title {
    font-size: 28rpx;
    font-weight: 500;
    color: #333333;
}
.stat-row {
    margin-top: 20rpx;
    display: flex;
}
.stat {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
}
.stat-num {
    font-size: 40rpx;
    font-weight: bold;
    color: #0d9488;
}
.stat-label {
    margin-top: 8rpx;
    font-size: 24rpx;
    color: #999999;
}
.section-title {
    margin: 10rpx 24rpx 0;
    font-size: 28rpx;
    font-weight: 500;
    color: #333333;
}
.filter-row {
    margin: 18rpx 24rpx 0;
    display: flex;
    align-items: center;
    justify-content: space-between;
}
.filter-count {
    font-size: 24rpx;
    color: #7b9a96;
}
.filter-toggle {
    padding: 10rpx 20rpx;
    border-radius: 999rpx;
    background-color: #ffffff;
    border: 1rpx solid #c7efe8;
    color: #0f766e;
    font-size: 23rpx;
}
.filter-toggle.on {
    background-color: #0d9488;
    border-color: #0d9488;
    color: #ffffff;
}
.empty-tip {
    margin: 24rpx;
    padding: 40rpx;
    border-radius: 16rpx;
    background-color: #ffffff;
    text-align: center;
    font-size: 26rpx;
    color: #7b9a96;
}
.qcard {
    margin: 20rpx 24rpx;
    padding: 28rpx;
    background-color: #ffffff;
    border-radius: 16rpx;
    display: flex;
    flex-direction: column;
}
.qhead {
    display: flex;
    align-items: center;
}
.qno {
    font-size: 28rpx;
    font-weight: 500;
    color: #333333;
}
.qtype {
    margin-left: 12rpx;
    padding: 4rpx 12rpx;
    font-size: 22rpx;
    color: #0f766e;
    background-color: #e3faf6;
    border-radius: 8rpx;
}
.qscore {
    margin-left: 12rpx;
    font-size: 24rpx;
    color: #999999;
}
.qresult {
    margin-left: auto;
    font-size: 24rpx;
}
.q-right {
    color: #18a058;
}
.q-wrong {
    color: #dd524d;
}
.q-pending {
    color: #f0ad4e;
}
.stem {
    margin-top: 20rpx;
    font-size: 30rpx;
    color: #333333;
    line-height: 1.7;
}
.options {
    margin-top: 16rpx;
}
.option {
    margin-top: 12rpx;
    padding: 16rpx 20rpx;
    background-color: #f7f8fa;
    border: 1rpx solid transparent;
    border-radius: 12rpx;
    display: flex;
    align-items: center;
}
.option.opt-correct {
    border-color: #18a058;
    background-color: #e8f8ee;
}
.option.opt-wrong {
    border-color: #dd524d;
    background-color: #fdecea;
}
.opt-label {
    width: 40rpx;
    height: 40rpx;
    line-height: 40rpx;
    text-align: center;
    font-size: 22rpx;
    color: #666666;
    background-color: #ffffff;
    border-radius: 50%;
}
.opt-text {
    margin-left: 16rpx;
    font-size: 28rpx;
    color: #333333;
}
.answer-line {
    margin-top: 16rpx;
    display: flex;
}
.answer-label {
    width: 130rpx;
    font-size: 26rpx;
    color: #999999;
}
.answer-value {
    flex: 1;
    font-size: 26rpx;
    color: #333333;
    word-break: break-all;
}
.answer-value.wrong {
    color: #dd524d;
}
.answer-value.right {
    color: #18a058;
}
.analysis {
    margin-top: 16rpx;
    padding: 20rpx;
    background-color: #fffbe6;
    border-radius: 12rpx;
    display: flex;
    flex-direction: column;
}
.analysis-title {
    font-size: 24rpx;
    font-weight: 500;
    color: #d48806;
}
.analysis-text {
    margin-top: 8rpx;
    font-size: 26rpx;
    color: #8a6d3b;
    line-height: 1.7;
}
</style>
