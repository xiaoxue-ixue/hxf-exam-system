<template>
    <view class="page">
        <view class="hero">
            <text class="hello">你好，{{ user.realName || user.username || '同学' }}</text>
            <text class="sub">账号 {{ user.username || '-' }} · 学生</text>
        </view>

        <view class="grid">
            <view class="cell" @click="goExamList">
                <text class="cell-title">我的考试</text>
                <text class="cell-desc">5 种考试状态一览</text>
            </view>
            <view class="cell" @click="goExamList">
                <text class="cell-title">我的成绩</text>
                <text class="cell-desc">交卷后查看得分</text>
            </view>
            <view class="cell" @click="goExamList">
                <text class="cell-title">错题解析</text>
                <text class="cell-desc">成绩页内查看错题</text>
            </view>
        </view>
    </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { getUser, requireLogin } from '@/utils/auth.js'

const user = ref({})

// 用 onShow 而不是 onLoad：
// onShow 每次页面显示都会触发（从其它页切回来也算），
// 这样"我的"页里改了昵称、重新登录等信息，切回首页就能立刻刷新。
onShow(() => {
    // 守卫：没有 token 就踢回登录页，并且不再往下执行
    if (!requireLogin()) return
    user.value = getUser() || {}
})

function goExamList() {
    // 跳转到 tabBar 页面必须用 uni.switchTab。
    // 用 navigateTo 会报 "can not navigateTo a tabbar page"。
    uni.switchTab({ url: '/pages/exam/list' })
}
</script>

<style scoped>
.page {
    min-height: 100vh;
    padding-bottom: 40rpx;
}
.hero {
    padding: 60rpx 40rpx 50rpx;
    background: linear-gradient(135deg, #007aff 0%, #4a90e2 100%);
    display: flex;
    flex-direction: column;
}
.hello {
    font-size: 44rpx;
    font-weight: bold;
    color: #ffffff;
}
.sub {
    margin-top: 16rpx;
    font-size: 26rpx;
    color: rgba(255, 255, 255, 0.85);
}
.grid {
    padding: 30rpx;
    display: flex;
    flex-direction: column;
}
.cell {
    margin-bottom: 24rpx;
    padding: 36rpx 32rpx;
    background-color: #ffffff;
    border-radius: 16rpx;
    display: flex;
    flex-direction: column;
    box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.04);
}
.cell-title {
    font-size: 32rpx;
    color: #333333;
    font-weight: 500;
}
.cell-desc {
    margin-top: 12rpx;
    font-size: 24rpx;
    color: #999999;
}
</style>
