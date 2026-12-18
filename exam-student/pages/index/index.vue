<template>
    <view class="page">
        <view class="hero">
            <view class="hero-top">
                <view class="hello-wrap">
                    <text class="hello">你好，{{ user.realName || user.username || '同学' }}</text>
                    <text class="sub">账号 {{ user.username || '-' }} · 学生</text>
                </view>
                <view class="avatar">{{ avatarText }}</view>
            </view>
            <view class="hero-note">
                <text class="hero-note-title">今天也要认真作答</text>
                <text class="hero-note-desc">每一次练习，都是向目标靠近的一步。</text>
            </view>
        </view>

        <view class="content">
            <!-- 待考概览：三个数字由 /exam/my 的数据现算，不新增接口 -->
            <view class="overview">
                <view class="stat">
                    <text class="stat-num">{{ waitingCount }}</text>
                    <text class="stat-label">待考</text>
                </view>
                <view class="stat stat-middle">
                    <text class="stat-num going">{{ goingCount }}</text>
                    <text class="stat-label">进行中</text>
                </view>
                <view class="stat">
                    <text class="stat-num done">{{ finishedCount }}</text>
                    <text class="stat-label">已交卷</text>
                </view>
            </view>

            <!-- 最该现在处理的那一场：进行中的优先，其次是最早开始的待考 -->
            <view v-if="focus" class="focus" @click="goExamList">
                <view class="focus-dot"></view>
                <view class="focus-text">
                    <text class="focus-title">{{ focus.title }}</text>
                    <text class="focus-desc">{{ focus.desc }}</text>
                </view>
                <text class="focus-arrow">›</text>
            </view>

            <view class="section-title">快速入口</view>
            <view class="grid">
                <view class="cell" @click="goExamList">
                    <view class="cell-icon">
                        <text class="cell-icon-text">考</text>
                    </view>
                    <text class="cell-title">我的考试</text>
                    <text class="cell-desc">待考 / 进行中 / 已结束</text>
                </view>
                <view class="cell" @click="goExamList">
                    <view class="cell-icon cell-icon-orange">
                        <text class="cell-icon-text">分</text>
                    </view>
                    <text class="cell-title">我的成绩</text>
                    <text class="cell-desc">查看得分、解析与错题</text>
                </view>
            </view>

            <view class="tip-card">
                <text class="tip-title">考试小贴士</text>
                <text class="tip-line">1. 开始考试前请确认网络稳定。</text>
                <text class="tip-line">2. 答题过程中切屏会被记录，请专注作答。</text>
                <text class="tip-line">3. 交卷后需等考试结束再查看成绩与解析。</text>
            </view>
        </view>
    </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { getUser, requireLogin } from '@/utils/auth.js'
import { getMyExams } from '@/api/exam.js'
import { formatShort } from '@/utils/format.js'

const user = ref({})
const exams = ref([])

const avatarText = computed(() => {
    const name = user.value.realName || user.value.username || '同学'
    return name.charAt(0)
})

// 三个数字都由 /exam/my 的数据现算，不额外要接口
const waitingCount = computed(() =>
    exams.value.filter((item) => item.statusName === '未参加未开始').length
)
const goingCount = computed(() =>
    exams.value.filter((item) => item.statusName === '未参加正在进行').length
)
const finishedCount = computed(() => exams.value.filter((item) => item.submitted).length)

/**
 * 页面上最显眼的那一条提示。
 * 优先级："进行中"排第一——那是现在就该动手的；没有进行中的，就提示最近开考的一场待考。
 */
const focus = computed(() => {
    const open = exams.value.filter((item) => !item.submitted)
    const going = open.find((item) => item.statusName === '未参加正在进行')
    if (going) {
        return { title: '正在进行的考试：' + going.name, desc: '点击进入考试列表' }
    }
    const waiting = open
        .filter((item) => item.statusName === '未参加未开始')
        .sort((a, b) => String(a.startTime).localeCompare(String(b.startTime)))[0]
    if (waiting) {
        return { title: '下一场：' + waiting.name, desc: '开始时间 ' + formatShort(waiting.startTime) }
    }
    return null
})

onShow(() => {
    // 守卫：没有 token 就踢回登录页，并且不再往下执行
    if (!requireLogin()) return
    user.value = getUser() || {}
    loadData()
})

async function loadData() {
    try {
        exams.value = (await getMyExams()) || []
    } catch (e) {
        // 提示已由 request.js 统一处理
    }
}

function goExamList() {
    // 跳转到 tabBar 页面必须用 uni.switchTab。
    // 用 navigateTo 会报 "can not navigateTo a tabbar page"。
    uni.switchTab({ url: '/pages/exam/list' })
}
</script>

<style scoped>
.page {
    min-height: 100vh;
    padding-bottom: 48rpx;
    background-color: #f0fdfa;
}

.hero {
    padding: 78rpx 40rpx 96rpx;
    background:
        radial-gradient(circle at 88% 6%, rgba(45, 212, 191, 0.32), transparent 36%),
        linear-gradient(155deg, #0b3b36 0%, #0f766e 100%);
    border-radius: 0 0 52rpx 52rpx;
    display: flex;
    flex-direction: column;
}

.hero-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
}

.hello-wrap {
    display: flex;
    flex-direction: column;
}

.hello {
    font-size: 44rpx;
    font-weight: bold;
    color: #ffffff;
}

.sub {
    margin-top: 12rpx;
    font-size: 24rpx;
    color: rgba(255, 255, 255, 0.74);
}

.avatar {
    width: 88rpx;
    height: 88rpx;
    border-radius: 50%;
    border: 4rpx solid rgba(255, 255, 255, 0.35);
    background-color: rgba(255, 255, 255, 0.14);
    color: #ffffff;
    font-size: 34rpx;
    font-weight: bold;
    display: flex;
    align-items: center;
    justify-content: center;
}

.hero-note {
    margin-top: 46rpx;
    padding: 26rpx 28rpx;
    border-radius: 24rpx;
    background-color: rgba(255, 255, 255, 0.1);
    border: 1rpx solid rgba(255, 255, 255, 0.14);
    display: flex;
    flex-direction: column;
}

.hero-note-title {
    font-size: 30rpx;
    font-weight: 500;
    color: #ffffff;
}

.hero-note-desc {
    margin-top: 8rpx;
    font-size: 24rpx;
    color: rgba(255, 255, 255, 0.7);
}

.content {
    margin-top: -56rpx;
    padding: 0 28rpx;
}

.overview {
    padding: 30rpx 12rpx;
    border-radius: 28rpx;
    background-color: #ffffff;
    box-shadow: 0 16rpx 40rpx rgba(11, 59, 54, 0.1);
    display: flex;
    align-items: center;
}

.stat {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
}

.stat-middle {
    border-left: 1rpx solid #e3f3ef;
    border-right: 1rpx solid #e3f3ef;
}

.stat-num {
    font-size: 50rpx;
    font-weight: bold;
    color: #134e4a;
    line-height: 1.2;
}

.stat-num.going {
    color: #0d9488;
}

.stat-num.done {
    color: #ea580c;
}

.stat-label {
    margin-top: 8rpx;
    font-size: 24rpx;
    color: #7b9a96;
}

.focus {
    margin-top: 24rpx;
    padding: 24rpx 26rpx;
    border-radius: 22rpx;
    background: linear-gradient(135deg, #fff7ed, #ffffff);
    border: 1rpx solid #fde3c8;
    display: flex;
    align-items: center;
}

.focus-dot {
    width: 16rpx;
    height: 16rpx;
    border-radius: 50%;
    background-color: #ea580c;
    box-shadow: 0 0 0 8rpx rgba(234, 88, 12, 0.12);
}

.focus-text {
    flex: 1;
    margin-left: 20rpx;
    display: flex;
    flex-direction: column;
}

.focus-title {
    font-size: 28rpx;
    font-weight: 500;
    color: #7c2d12;
}

.focus-desc {
    margin-top: 6rpx;
    font-size: 22rpx;
    color: #a16207;
}

.focus-arrow {
    font-size: 42rpx;
    color: #d97706;
    line-height: 1;
}

.section-title {
    margin: 38rpx 8rpx 18rpx;
    font-size: 28rpx;
    font-weight: 500;
    color: #134e4a;
}

.grid {
    display: flex;
    flex-direction: column;
}

.cell {
    position: relative;
    margin-bottom: 20rpx;
    padding: 32rpx;
    border-radius: 24rpx;
    background-color: #ffffff;
    box-shadow: 0 8rpx 24rpx rgba(15, 23, 42, 0.04);
    display: flex;
    flex-direction: column;
}

.cell-icon {
    width: 72rpx;
    height: 72rpx;
    border-radius: 22rpx;
    background-color: #e3faf6;
    display: flex;
    align-items: center;
    justify-content: center;
}

.cell-icon-orange {
    background-color: #fff1e6;
}

.cell-icon-text {
    font-size: 32rpx;
    font-weight: bold;
    color: #0d9488;
}

.cell-icon-orange .cell-icon-text {
    color: #ea580c;
}

.cell-title {
    margin-top: 20rpx;
    font-size: 32rpx;
    font-weight: 500;
    color: #1f2937;
}

.cell-desc {
    margin-top: 8rpx;
    font-size: 24rpx;
    color: #7b9a96;
}

.tip-card {
    margin-top: 12rpx;
    padding: 30rpx;
    border-radius: 24rpx;
    background-color: #ffffff;
    border: 1rpx solid #d9f3ee;
    display: flex;
    flex-direction: column;
}

.tip-title {
    margin-bottom: 12rpx;
    font-size: 28rpx;
    font-weight: 500;
    color: #134e4a;
}

.tip-line {
    margin-top: 8rpx;
    font-size: 24rpx;
    color: #7b9a96;
    line-height: 1.7;
}
</style>
