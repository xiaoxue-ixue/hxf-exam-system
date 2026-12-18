<template>
    <view class="page">
        <!-- 顶部：考试名 + 倒计时（吸顶） -->
        <view class="topbar">
            <text class="topbar-title">{{ paper.examName || '答题' }}</text>
            <text class="timer" :class="{ warn: remaining <= 300 }">{{ formatDuration(remaining) }}</text>
        </view>

        <!-- 题目列表：所有题目纵向排列，靠答题卡跳转 -->
        <view class="body">
            <view v-for="(q, index) in paper.questions" :key="q.questionId" :id="'q-' + q.questionId" class="qcard">
                <view class="qhead">
                    <text class="qno">第 {{ index + 1 }} 题</text>
                    <text class="qtype">{{ TYPE_NAMES[q.type] }}</text>
                    <text class="qscore">{{ q.score }} 分</text>
                    <text class="flag" :class="{ on: flags[q.questionId] }" @click="toggleFlag(q)">
                        {{ flags[q.questionId] ? '已标记' : '标记' }}
                    </text>
                </view>
                <text class="stem">{{ q.stem }}</text>

                <!-- 单选 / 多选 / 判断：选项列表 -->
                <view v-if="q.type === 1 || q.type === 2 || q.type === 3" class="options">
                    <view
                        v-for="opt in getOptions(q)"
                        :key="opt.label"
                        class="option"
                        :class="{ chosen: isChosen(q, opt.label) }"
                        @click="chooseOption(q, opt.label)"
                    >
                        <text class="opt-label">{{ opt.label }}</text>
                        <text class="opt-text">{{ opt.text }}</text>
                    </view>
                </view>
                <!-- 填空：单行输入 -->
                <input
                    v-else-if="q.type === 4"
                    class="fill"
                    :value="answers[q.questionId]"
                    placeholder="请输入答案"
                    :disabled="finished"
                    @input="onInput(q, $event)"
                />
                <!-- 简答：多行输入 -->
                <textarea
                    v-else
                    class="essay"
                    :value="answers[q.questionId]"
                    placeholder="请输入答案"
                    :disabled="finished"
                    auto-height
                    @input="onInput(q, $event)"
                />
            </view>
        </view>

        <!-- 底部：进度 + 答题卡入口 + 交卷 -->
        <view class="bottombar">
            <text class="progress">已答 {{ answeredCount }} / {{ paper.questions.length }}</text>
            <view class="actions">
                <view class="sheet-btn" @click="sheetVisible = true">
                    <text class="sheet-btn-text">答题卡</text>
                </view>
                <view class="submit-btn" :class="{ disabled: submitting || finished }" @click="confirmSubmit">
                    <text class="submit-btn-text">{{ submitting ? '提交中…' : '交卷' }}</text>
                </view>
            </view>
        </view>

        <!-- 答题卡抽屉：遮罩与面板是两个独立节点，点遮罩关闭、点面板不关闭 -->
        <view v-if="sheetVisible" class="mask" @click="sheetVisible = false"></view>
        <view v-if="sheetVisible" class="sheet">
            <text class="sheet-title">答题卡</text>
            <view class="legend">
                <text class="lg lg-done">已答</text>
                <text class="lg lg-todo">未答</text>
                <text class="lg lg-flag">标记</text>
            </view>
            <view class="grid">
                <view
                    v-for="(q, index) in paper.questions"
                    :key="q.questionId"
                    class="cell"
                    :class="{ done: isAnswered(q), flagged: flags[q.questionId] }"
                    @click="jumpTo(q)"
                >
                    <text class="cell-no">{{ index + 1 }}</text>
                </view>
            </view>
        </view>
    </view>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { onLoad, onShow, onHide, onUnload } from '@dcloudio/uni-app'
import { requireLogin } from '@/utils/auth.js'
import { startExam, submitExam } from '@/api/exam.js'
import { TYPE_NAMES, getOptions, isMulti, emptyAnswer } from '@/utils/question.js'
import { loadDraft, saveDraft, clearDraft } from '@/utils/draft.js'
import { formatDuration } from '@/utils/format.js'

const examId = ref(null)
const paper = ref({ questions: [] })
// answers 的形状：{ [题目 ID]: 答案 }。单选/判断/填空/简答是字符串，多选是数组
const answers = ref({})
// flags 的形状：{ [题目 ID]: true }
const flags = ref({})
const remaining = ref(0)
const sheetVisible = ref(false)
const finished = ref(false)
const switchCount = ref(0)
const submitting = ref(false)
let timer = null

const answeredCount = computed(() => paper.value.questions.filter((q) => isAnswered(q)).length)

function isAnswered(q) {
    const value = answers.value[q.questionId]
    if (isMulti(q.type)) return Array.isArray(value) && value.length > 0
    return !!value
}

function isChosen(q, label) {
    const value = answers.value[q.questionId]
    if (isMulti(q.type)) return Array.isArray(value) && value.includes(label)
    return value === label
}

function chooseOption(q, label) {
    if (finished.value) return
    if (isMulti(q.type)) {
        // 多选：再点一次取消选择。先复制出新数组再赋值，避免直接改原数组
        const next = Array.isArray(answers.value[q.questionId])
            ? answers.value[q.questionId].slice()
            : []
        const at = next.indexOf(label)
        if (at >= 0) {
            next.splice(at, 1)
        } else {
            next.push(label)
        }
        answers.value[q.questionId] = next.sort()
    } else {
        answers.value[q.questionId] = label
    }
}

function onInput(q, e) {
    if (finished.value) return
    answers.value[q.questionId] = e.detail.value
}

function toggleFlag(q) {
    flags.value[q.questionId] = !flags.value[q.questionId]
}

function jumpTo(q) {
    sheetVisible.value = false
    // pageScrollTo 支持 selector：跳到 id 对应的元素，不用自己算 scrollTop
    uni.pageScrollTo({ selector: '#q-' + q.questionId, duration: 200 })
}

// ---------- 倒计时 ----------
function startTimer() {
    stopTimer()
    timer = setInterval(() => {
        if (remaining.value <= 1) {
            remaining.value = 0
            stopTimer()
            onTimeUp()
            return
        }
        remaining.value -= 1
    }, 1000)
}

function stopTimer() {
    if (timer) {
        clearInterval(timer)
        timer = null
    }
}

function onTimeUp() {
    finished.value = true
    uni.showModal({
        title: '时间到',
        content: '考试时间已结束，系统将自动为你交卷。',
        showCancel: false
    })
    doSubmit()
}

// ---------- 交卷 ----------
/** 把本页的 answers 整理成后端要的形状：多选数组用逗号连接 */
function buildAnswers() {
    return paper.value.questions.map((q) => {
        let value = answers.value[q.questionId]
        if (Array.isArray(value)) {
            value = value.join(',')
        }
        return { questionId: q.questionId, userAnswer: value || '' }
    })
}

function confirmSubmit() {
    if (finished.value || submitting.value) return
    const unanswered = paper.value.questions.length - answeredCount.value
    uni.showModal({
        title: '确认交卷',
        content: unanswered > 0
            ? `还有 ${unanswered} 道题未作答，交卷后不能修改，确定交卷吗？`
            : '交卷后不能修改答案，确定交卷吗？',
        success: (res) => {
            if (res.confirm) doSubmit()
        }
    })
}

async function doSubmit() {
    if (submitting.value) return
    submitting.value = true
    try {
        await submitExam(examId.value, buildAnswers(), switchCount.value)
        clearDraft(examId.value)
        stopTimer()
        finished.value = true
        uni.showToast({ title: '交卷成功', icon: 'success' })
        // redirectTo 而不是 navigateTo：交完卷不该再回到答题页
        setTimeout(() => {
            uni.redirectTo({ url: '/pages/result/result?id=' + examId.value })
        }, 600)
    } catch (e) {
        // request.js 已弹提示；保住草稿，允许再次交卷
    } finally {
        submitting.value = false
    }
}

// ---------- 载入 ----------
onLoad((options) => {
    if (!requireLogin()) return
    examId.value = Number(options.id)
    // 先恢复上次的草稿：这样"刷新 / 切后台再回来"答案还在
    const draft = loadDraft(examId.value)
    if (draft) {
        answers.value = draft.answers
        flags.value = draft.flags
        uni.showToast({ title: '已恢复上次作答', icon: 'none' })
    }
    loadPaper()
})

async function loadPaper() {
    try {
        const data = await startExam(examId.value)
        paper.value = data
        remaining.value = data.remainingSeconds || 0
        // 草稿里没有的题目补一个初始值：多选必须是数组，否则后面 push 会报错
        data.questions.forEach((q) => {
            if (answers.value[q.questionId] === undefined) {
                answers.value[q.questionId] = emptyAnswer(q.type)
            }
        })
        if (remaining.value <= 0) {
            finished.value = true
        } else {
            startTimer()
        }
    } catch (e) {
        // request.js 已经弹过提示，这里只负责退回上一页
        setTimeout(() => uni.navigateBack(), 900)
    }
}

// ---------- 答案暂存 ----------
// 深度监听 answers 与 flags：任何一个变化都立刻写入本地存储。
// 有了它，"防刷新"就不需要额外代码 —— 刷新后 onLoad 里再读回来即可。
watch(
    [answers, flags],
    () => {
        if (examId.value) {
            saveDraft(examId.value, answers.value, flags.value)
        }
    },
    { deep: true }
)

// ---------- 防切屏 ----------
onHide(() => {
    // 切到后台（切到其它 App、小程序隐藏、切走浏览器标签）都会触发
    switchCount.value += 1
})

onShow(() => {
    if (!requireLogin()) return
    if (switchCount.value > 0) {
        uni.showToast({
            title: '检测到切屏 ' + switchCount.value + ' 次，交卷时会一并记录',
            icon: 'none'
        })
    }
})

onUnload(() => {
    stopTimer()
})
</script>

<style scoped>
.page {
    min-height: 100vh;
    padding-bottom: 140rpx;
}
.topbar {
    position: sticky;
    top: 0;
    z-index: 10;
    padding: 22rpx 30rpx;
    background-color: #ffffff;
    border-bottom: 1rpx solid #f0f0f0;
    display: flex;
    align-items: center;
    justify-content: space-between;
}
.topbar-title {
    flex: 1;
    margin-right: 20rpx;
    font-size: 30rpx;
    font-weight: 500;
    color: #333333;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
}
.timer {
    font-size: 32rpx;
    font-weight: bold;
    color: #0d9488;
}
.timer.warn {
    color: #dd524d;
}
.body {
    padding: 24rpx;
}
.qcard {
    margin-bottom: 20rpx;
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
    color: #0d9488;
    background-color: #e3faf6;
    border-radius: 8rpx;
}
.qscore {
    margin-left: 12rpx;
    font-size: 24rpx;
    color: #999999;
}
.flag {
    margin-left: auto;
    font-size: 24rpx;
    color: #999999;
}
.flag.on {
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
    margin-top: 16rpx;
    padding: 20rpx 24rpx;
    background-color: #f7f8fa;
    border: 1rpx solid transparent;
    border-radius: 12rpx;
    display: flex;
    align-items: center;
}
.option.chosen {
    border-color: #0d9488;
    background-color: #e3faf6;
}
.opt-label {
    width: 44rpx;
    height: 44rpx;
    line-height: 44rpx;
    text-align: center;
    font-size: 24rpx;
    color: #666666;
    background-color: #ffffff;
    border-radius: 50%;
}
.option.chosen .opt-label {
    color: #ffffff;
    background-color: #0d9488;
}
.opt-text {
    margin-left: 16rpx;
    font-size: 28rpx;
    color: #333333;
}
.fill {
    margin-top: 20rpx;
    height: 80rpx;
    padding: 0 20rpx;
    font-size: 28rpx;
    color: #333333;
    background-color: #f7f8fa;
    border-radius: 12rpx;
}
.essay {
    margin-top: 20rpx;
    width: auto;
    min-height: 160rpx;
    padding: 20rpx;
    font-size: 28rpx;
    color: #333333;
    background-color: #f7f8fa;
    border-radius: 12rpx;
}
.bottombar {
    position: fixed;
    left: 0;
    right: 0;
    bottom: 0;
    padding: 16rpx 30rpx;
    background-color: #ffffff;
    border-top: 1rpx solid #f0f0f0;
    display: flex;
    align-items: center;
    justify-content: space-between;
}
.progress {
    font-size: 26rpx;
    color: #666666;
}
.actions {
    display: flex;
    align-items: center;
}
.sheet-btn {
    padding: 14rpx 32rpx;
    background-color: #f0f4ff;
    border-radius: 40rpx;
}
.sheet-btn-text {
    font-size: 26rpx;
    color: #0d9488;
}
.submit-btn {
    margin-left: 20rpx;
    padding: 14rpx 36rpx;
    background-color: #0d9488;
    border-radius: 40rpx;
}
.submit-btn.disabled {
    background-color: #b8c4d0;
}
.submit-btn-text {
    font-size: 26rpx;
    color: #ffffff;
}
.mask {
    position: fixed;
    left: 0;
    right: 0;
    top: 0;
    bottom: 0;
    z-index: 20;
    background-color: rgba(0, 0, 0, 0.45);
}
.sheet {
    position: fixed;
    left: 0;
    right: 0;
    bottom: 0;
    z-index: 21;
    padding: 30rpx 30rpx 60rpx;
    background-color: #ffffff;
    border-radius: 24rpx 24rpx 0 0;
}
.sheet-title {
    display: block;
    text-align: center;
    font-size: 30rpx;
    font-weight: 500;
    color: #333333;
}
.legend {
    margin-top: 16rpx;
    display: flex;
    justify-content: center;
}
.lg {
    margin: 0 16rpx;
    font-size: 22rpx;
    color: #666666;
}
.lg-done {
    color: #18a058;
}
.lg-todo {
    color: #999999;
}
.lg-flag {
    color: #f0ad4e;
}
.grid {
    margin-top: 20rpx;
    display: flex;
    flex-wrap: wrap;
}
.cell {
    width: 72rpx;
    height: 72rpx;
    margin: 12rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    background-color: #f0f0f0;
    border-radius: 50%;
}
.cell.done {
    background-color: #e8f8ee;
}
.cell.flagged {
    background-color: #fff1d6;
}
.cell-no {
    font-size: 26rpx;
    color: #333333;
}
</style>
