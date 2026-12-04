<template>
    <view class="login-page">
        <view class="header">
            <text class="title">在线考试系统</text>
            <text class="subtitle">学生端</text>
        </view>
        <view class="form">
            <view class="field">
                <text class="label">账号</text>
                <input
                    class="input"
                    v-model="form.username"
                    placeholder="请输入学号 / 账号"
                    :maxlength="20"
                />
            </view>
            <view class="field">
                <text class="label">密码</text>
                <input
                    class="input"
                    v-model="form.password"
                    password
                    placeholder="请输入密码"
                    :maxlength="20"
                />
            </view>
            <button
                class="login-btn"
                :loading="loading"
                :disabled="loading"
                @click="handleLogin"
            >
                {{ loading ? '登录中…' : '登  录' }}
            </button>
        </view>
        <text class="tip">请使用老师分配的账号登录</text>
    </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { post } from '@/utils/request.js'
import { getToken, setToken, setUser } from '@/utils/auth.js'

const form = reactive({
    username: '',
    password: ''
})
const loading = ref(false)

// 登录页是本项目的启动页（pages.json 里 pages 数组的第一项）。
// 如果本地已经存过 token（上次登录过还没退出），就不用再手输一遍密码，直接进首页。
onLoad(() => {
    if (getToken()) {
        uni.switchTab({ url: '/pages/index/index' })
    }
})

async function handleLogin() {
    // 1. 先做本地校验，避免明显不合法的请求打到后端
    if (!form.username || !form.password) {
        uni.showToast({ title: '请输入账号和密码', icon: 'none' })
        return
    }
    // 2. 请求后端。注意 loading 用 try/finally，保证无论成功失败都会复位
    loading.value = true
    try {
        const data = await post('/auth/login', form)
        // 3. 学生端只接受学生账号。
        //    后端登录接口是三角色共用的，教师 / 管理员账号也能登录成功，
        //    所以"角色过滤"必须由学生端自己把关。
        if (data.role !== 'STUDENT') {
            uni.showToast({ title: '请使用学生账号登录', icon: 'none' })
            return
        }
        // 4. 保存登录态（token + 用户信息），供后续请求与页面展示使用
        setToken(data.token)
        setUser({
            userId: data.userId,
            username: data.username,
            realName: data.realName,
            role: data.role
        })
        // 5. 提示后跳首页。switchTab 会立刻切换页面，把 toast 一起切掉，
        //    所以这里延迟一点再跳，让学生能看清"登录成功"。
        uni.showToast({ title: '登录成功', icon: 'success' })
        setTimeout(() => {
            uni.switchTab({ url: '/pages/index/index' })
        }, 800)
    } catch (e) {
        // 失败提示已由 request.js 统一 toast，这里不用重复处理
    } finally {
        loading.value = false
    }
}
</script>

<style scoped>
.login-page {
    min-height: 100vh;
    display: flex;
    flex-direction: column;
    align-items: center;
    background: linear-gradient(160deg, #007aff 0%, #4a90e2 45%, #f5f6f8 45%);
}
.header {
    margin-top: 160rpx;
    margin-bottom: 80rpx;
    display: flex;
    flex-direction: column;
    align-items: center;
}
.title {
    font-size: 52rpx;
    font-weight: bold;
    color: #ffffff;
    letter-spacing: 4rpx;
}
.subtitle {
    margin-top: 16rpx;
    font-size: 28rpx;
    color: rgba(255, 255, 255, 0.85);
}
.form {
    width: 640rpx;
    padding: 60rpx 40rpx;
    background-color: #ffffff;
    border-radius: 20rpx;
    box-shadow: 0 8rpx 30rpx rgba(0, 0, 0, 0.08);
}
.field {
    margin-bottom: 40rpx;
}
.label {
    display: block;
    margin-bottom: 16rpx;
    font-size: 28rpx;
    color: #666666;
}
.input {
    height: 88rpx;
    padding: 0 24rpx;
    font-size: 30rpx;
    color: #333333;
    background-color: #f7f8fa;
    border-radius: 12rpx;
}
.login-btn {
    margin-top: 20rpx;
    height: 88rpx;
    line-height: 88rpx;
    font-size: 32rpx;
    color: #ffffff;
    background-color: #007aff;
    border-radius: 12rpx;
}
.login-btn[disabled] {
    opacity: 0.6;
}
.tip {
    margin-top: 40rpx;
    font-size: 24rpx;
    color: #999999;
}
</style>
