<template>
    <view class="page">
        <view class="card">
            <view class="row">
                <text class="label">账号</text>
                <text class="value readonly">{{ profile.username }}</text>
            </view>
            <view class="row">
                <text class="label">角色</text>
                <text class="value readonly">{{ profile.roleName }}</text>
            </view>
            <view class="row">
                <text class="label">姓名</text>
                <input class="input" v-model="profile.realName" maxlength="50" placeholder="请输入姓名" />
            </view>
        </view>

        <view class="card">
            <view class="card-title">修改密码</view>
            <view class="row">
                <text class="label">旧密码</text>
                <input class="input" v-model="password.oldPassword" password placeholder="请输入旧密码" />
            </view>
            <view class="row">
                <text class="label">新密码</text>
                <input class="input" v-model="password.newPassword" password placeholder="6~20 位" />
            </view>
            <text class="hint">密码留空表示只修改姓名</text>
        </view>

        <button class="primary" :loading="saving" @click="save">保存</button>
    </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { requireLogin, getUser, setUser } from '@/utils/auth.js'
import { getProfile, updateProfile, changePassword } from '@/api/profile.js'

const profile = reactive({ username: '', realName: '', roleName: '' })
const password = reactive({ oldPassword: '', newPassword: '' })
const saving = ref(false)

onShow(async () => {
    if (!requireLogin()) return
    const data = await getProfile()
    Object.assign(profile, data)
})

async function save() {
    if (saving.value) return
    saving.value = true
    try {
        const data = await updateProfile({ realName: profile.realName })
        if (password.oldPassword || password.newPassword) {
            await changePassword({ ...password })
        }
        // 本地的登录信息也要同步，否则「我的」页仍显示旧姓名
        setUser({ ...(getUser() || {}), realName: data.realName })
        password.oldPassword = ''
        password.newPassword = ''
        uni.showToast({ title: '保存成功', icon: 'success' })
        setTimeout(() => uni.navigateBack(), 700)
    } catch (e) {
        // request.js 已弹提示
    } finally {
        saving.value = false
    }
}
</script>

<style scoped>
.page {
    min-height: 100vh;
    padding: 24rpx;
}
.card {
    margin-bottom: 24rpx;
    padding: 8rpx 28rpx;
    background-color: #ffffff;
    border-radius: 16rpx;
}
.card-title {
    padding: 24rpx 0 8rpx;
    font-size: 28rpx;
    font-weight: 500;
    color: #333333;
}
.row {
    padding: 26rpx 0;
    display: flex;
    align-items: center;
    border-bottom: 1rpx solid #f0f0f0;
}
.row:last-child {
    border-bottom: none;
}
.label {
    width: 130rpx;
    font-size: 28rpx;
    color: #666666;
}
.value {
    flex: 1;
    font-size: 28rpx;
    color: #333333;
    text-align: right;
}
.value.readonly {
    color: #999999;
}
.input {
    flex: 1;
    font-size: 28rpx;
    color: #333333;
    text-align: right;
}
.hint {
    display: block;
    padding: 16rpx 0 24rpx;
    font-size: 22rpx;
    color: #999999;
}
.primary {
    margin-top: 20rpx;
    height: 88rpx;
    line-height: 88rpx;
    font-size: 32rpx;
    color: #ffffff;
    background-color: #0d9488;
    border-radius: 12rpx;
}
</style>
