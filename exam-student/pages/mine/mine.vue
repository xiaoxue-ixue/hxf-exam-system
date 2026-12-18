<template>
    <view class="page">
        <view class="profile">
            <view class="avatar">{{ avatarText }}</view>
            <view class="info">
                <text class="name">{{ user.realName || user.username || '未登录' }}</text>
                <text class="line">账号：{{ user.username || '-' }}</text>
                <text class="line">角色：学生</text>
            </view>
        </view>

        <view class="list">
            <view class="row" @click="goExams">
                <text class="row-label">我的成绩</text>
                <text class="row-value">查看 ›</text>
            </view>
            <view class="row" @click="goProfile">
                <text class="row-label">个人信息与密码</text>
                <text class="row-value">修改 ›</text>
            </view>
            <view class="row">
                <text class="row-label">版本</text>
                <text class="row-value">v1.0.0</text>
            </view>
        </view>

        <button class="logout-btn" @click="handleLogout">退出登录</button>
    </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { getUser, requireLogin, clearAuth } from '@/utils/auth.js'

const user = ref({})

/** 头像占位：取姓名 / 账号的第一个字 */
const avatarText = computed(() => {
    const name = user.value.realName || user.value.username || ''
    return name ? name.charAt(0).toUpperCase() : '?'
})

onShow(() => {
    if (!requireLogin()) return
    user.value = getUser() || {}
})

function goExams() {
    // 考试列表是 tabBar 页面，必须用 switchTab
    uni.switchTab({ url: '/pages/exam/list' })
}

function goProfile() {
    uni.navigateTo({ url: '/pages/mine/profile' })
}

function handleLogout() {
    // uni.showModal 是跨端的确认框（PC 端用的是 Element Plus 的 ElMessageBox）
    uni.showModal({
        title: '退出登录',
        content: '确定要退出当前账号吗？',
        success: (res) => {
            if (!res.confirm) return
            clearAuth()
            // 退出后回到登录页，用 reLaunch 彻底清掉页面栈，
            // 避免用户按"返回"又回到登录后的页面。
            uni.reLaunch({ url: '/pages/login/login' })
        }
    })
}
</script>

<style scoped>
.page {
    min-height: 100vh;
}
.profile {
    padding: 60rpx 40rpx;
    background-color: #ffffff;
    display: flex;
    align-items: center;
}
.avatar {
    width: 120rpx;
    height: 120rpx;
    border-radius: 50%;
    background-color: #0d9488;
    color: #ffffff;
    font-size: 48rpx;
    display: flex;
    align-items: center;
    justify-content: center;
}
.info {
    margin-left: 30rpx;
    display: flex;
    flex-direction: column;
}
.name {
    font-size: 36rpx;
    color: #333333;
    font-weight: 500;
}
.line {
    margin-top: 10rpx;
    font-size: 26rpx;
    color: #999999;
}
.list {
    margin-top: 24rpx;
    background-color: #ffffff;
}
.row {
    padding: 32rpx 40rpx;
    display: flex;
    align-items: center;
    justify-content: space-between;
    border-bottom: 1rpx solid #f0f0f0;
}
.row-label {
    font-size: 30rpx;
    color: #333333;
}
.row-value {
    font-size: 26rpx;
    color: #999999;
}
.logout-btn {
    margin: 60rpx 40rpx 0;
    height: 88rpx;
    line-height: 88rpx;
    font-size: 30rpx;
    color: #dd524d;
    background-color: #ffffff;
    border-radius: 12rpx;
}
</style>
