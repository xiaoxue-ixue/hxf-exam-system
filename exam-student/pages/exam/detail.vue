<template>
    <view class="page">
        <view v-if="loading" class="tip">加载中…</view>
        <view v-else-if="!exam" class="empty">
            <text class="empty-title">找不到这场考试</text>
            <text class="empty-desc">它可能已被教师删除，或不再分配给你</text>
        </view>
        <template v-else>
            <view class="hero">
                <text class="hero-name">{{ exam.name }}</text>
                <text class="hero-status">{{ exam.statusName }}</text>
            </view>

            <view class="card">
                <view class="row">
                    <text class="label">试卷</text>
                    <text class="value">{{ exam.paperName }}</text>
                </view>
                <view class="row">
                    <text class="label">题数</text>
                    <text class="value">{{ exam.questionCount }} 题</text>
                </view>
                <view class="row">
                    <text class="label">总分</text>
                    <text class="value">{{ exam.totalScore }} 分（及格 {{ exam.passScore }} 分）</text>
                </view>
                <view class="row">
                    <text class="label">时长</text>
                    <text class="value">{{ exam.duration }} 分钟</text>
                </view>
                <view class="row">
                    <text class="label">开始</text>
                    <text class="value">{{ formatDateTime(exam.startTime) }}</text>
                </view>
                <view class="row">
                    <text class="label">结束</text>
                    <text class="value">{{ formatDateTime(exam.endTime) }}</text>
                </view>
            </view>

            <view class="notice">
                <text class="notice-title">答题前请注意</text>
                <text class="notice-line">· 进入答题页后，答案会自动暂存在本机，刷新或切后台都不会丢</text>
                <text class="notice-line">· 倒计时按考试结束时间计算，时间到系统会自动交卷</text>
                <text class="notice-line">· 每人只能交卷一次，交卷后不能再修改答案</text>
                <text class="notice-line">· 考试结束后可查看得分、正确答案与题目解析</text>
            </view>

            <button class="primary" :disabled="!exam.canEnter && !exam.canViewResult" @click="handleAction">
                {{ actionText }}
            </button>
        </template>
    </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { requireLogin } from '@/utils/auth.js'
import { getMyExams } from '@/api/exam.js'
import { formatDateTime } from '@/utils/format.js'

const examId = ref(null)
const exam = ref(null)
const loading = ref(false)

onLoad((options) => {
    // 上一页传过来的是字符串，转成数字才能和列表里的 id 比较
    examId.value = Number(options.id)
})

// 学生端没有"单场考试的详情接口"——GET /exam/my 已经把详情要用的字段都给全了。
// 详情页复用同一个接口、按 id 取那一条：既少维护一个接口，
// 又能保证"进入考试"前拿到的是最新的 canEnter（状态随时间变化）。
onShow(() => {
    loadData()
})

async function loadData() {
    if (!requireLogin()) return
    loading.value = true
    try {
        const list = await getMyExams()
        exam.value = list.find((item) => item.id === examId.value) || null
    } finally {
        loading.value = false
    }
}

/** 底部按钮文案：把 5 种状态收敛成 5 句话 */
const actionText = computed(() => {
    if (!exam.value) return '加载中'
    if (exam.value.canEnter) return '进入考试'
    if (exam.value.canViewResult) return '查看成绩与解析'
    return exam.value.enterHint
})

function handleAction() {
    if (!exam.value) return
    if (exam.value.canEnter) {
        uni.navigateTo({ url: '/pages/exam/answer?id=' + exam.value.id })
    } else if (exam.value.canViewResult) {
        uni.navigateTo({ url: '/pages/result/result?id=' + exam.value.id })
    }
}
</script>

<style scoped>
.page {
    min-height: 100vh;
    background-color: #f5f6f8;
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
.hero {
    padding: 60rpx 40rpx;
    background: linear-gradient(135deg, #007aff 0%, #4a90e2 100%);
    display: flex;
    flex-direction: column;
}
.hero-name {
    font-size: 40rpx;
    font-weight: bold;
    color: #ffffff;
}
.hero-status {
    margin-top: 16rpx;
    font-size: 26rpx;
    color: rgba(255, 255, 255, 0.85);
}
.card {
    margin: 24rpx;
    padding: 8rpx 32rpx;
    background-color: #ffffff;
    border-radius: 16rpx;
}
.row {
    padding: 26rpx 0;
    display: flex;
    align-items: center;
    justify-content: space-between;
    border-bottom: 1rpx solid #f0f0f0;
}
.row:last-child {
    border-bottom: none;
}
.label {
    font-size: 28rpx;
    color: #666666;
}
.value {
    flex: 1;
    margin-left: 24rpx;
    font-size: 28rpx;
    color: #333333;
    text-align: right;
}
.notice {
    margin: 0 24rpx;
    padding: 28rpx;
    background-color: #fffbe6;
    border-radius: 16rpx;
    display: flex;
    flex-direction: column;
}
.notice-title {
    margin-bottom: 12rpx;
    font-size: 28rpx;
    font-weight: 500;
    color: #d48806;
}
.notice-line {
    margin-top: 8rpx;
    font-size: 24rpx;
    color: #8a6d3b;
    line-height: 1.7;
}
.primary {
    margin: 40rpx 24rpx 0;
    height: 88rpx;
    line-height: 88rpx;
    font-size: 32rpx;
    color: #ffffff;
    background-color: #007aff;
    border-radius: 12rpx;
}
.primary[disabled] {
    color: #ffffff;
    background-color: #b8c4d0;
}
</style>
