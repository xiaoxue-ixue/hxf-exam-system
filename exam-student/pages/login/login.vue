<template>
    <view class="login-page">
        <view class="decor decor-1"></view>
        <view class="decor decor-2"></view>

        <view class="header">
            <view class="logo">
                <text class="logo-text">考</text>
            </view>
            <text class="title">在线考试系统</text>
            <text class="subtitle">学生端 · 专注每一次作答</text>
        </view>

        <view class="form-card">
            <view class="form-head">
                <text class="form-title">欢迎登录</text>
                <text class="form-desc">使用老师分配的账号进入考试</text>
            </view>

            <view class="field">
                <text class="label">账号</text>
                <input
                    class="input"
                    v-model="form.username"
                    placeholder="请输入学号 / 账号"
                    :maxlength="20"
                    @input="form.captchaCode = form.captchaCode"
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
            <view class="field">
                <text class="label">验证码</text>
                <view class="captcha-row">
                    <input
                        class="input captcha-input"
                        v-model="form.captchaCode"
                        placeholder="请输入图中字符"
                        :maxlength="6"
                    />
                    <view class="captcha-box" @click="refreshCaptcha">
                        <image
                            v-if="captcha.image"
                            class="captcha-img"
                            :src="captcha.image"
                            mode="aspectFit"
                        />
                        <text v-else class="captcha-tip">获取验证码</text>
                    </view>
                </view>
            </view>

            <button
                class="login-btn"
                :loading="loading"
                :disabled="loading"
                @click="handleLogin"
            >
                {{ loading ? '登录中…' : '登  录' }}
            </button>
            <text class="tip">登录遇到问题请联系任课老师</text>
        </view>

        <text class="footer">滇池学院 · 软件工程综合实践</text>
    </view>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getCaptcha, login } from '@/api/auth.js'
import { getToken, setToken, setUser } from '@/utils/auth.js'

const form = reactive({
    username: '',
    password: '',
    captchaCode: ''
})
const captcha = reactive({
    captchaId: '',
    image: ''
})
const loading = ref(false)

async function refreshCaptcha() {
    try {
        const data = await getCaptcha()
        captcha.captchaId = data.captchaId
        captcha.image = data.image
    } catch (e) {
        captcha.captchaId = ''
        captcha.image = ''
    }
}

// 登录页是本项目的启动页（pages.json 里 pages 数组的第一项）。
// 如果本地已经存过 token（上次登录过还没退出），就不用再手输一遍密码，直接进首页。
onLoad(() => {
    if (getToken()) {
        uni.switchTab({ url: '/pages/index/index' })
        return
    }
    refreshCaptcha()
})

async function handleLogin() {
    // 1. 先做本地校验，避免明显不合法的请求打到后端
    if (!form.username.trim() || !form.password.trim()) {
        uni.showToast({ title: '请输入账号和密码', icon: 'none' })
        return
    }
    if (!form.captchaCode.trim()) {
        uni.showToast({ title: '请输入验证码', icon: 'none' })
        return
    }
    if (!captcha.captchaId) {
        uni.showToast({ title: '验证码加载失败，请点击验证码重试', icon: 'none' })
        return
    }
    // 2. 请求后端。注意 loading 用 try/finally，保证无论成功失败都会复位
    loading.value = true
    try {
        const data = await login({
            username: form.username.trim(),
            password: form.password,
            captchaId: captcha.captchaId,
            captchaCode: form.captchaCode.trim()
        })
        // 3. 学生端只接受学生账号。
        //    后端登录接口是三角色共用的，教师 / 管理员账号也可能登录成功，
        //    所以"角色过滤"必须由学生端自己把关。
        if (data.role !== 'STUDENT') {
            uni.showToast({ title: '请使用学生账号登录', icon: 'none' })
            form.captchaCode = ''
            await refreshCaptcha()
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
        // 验证码一次性，失败后必须换图；错误提示已由 request.js 统一 toast
        form.captchaCode = ''
        await refreshCaptcha()
    } finally {
        loading.value = false
    }
}
</script>

<style scoped>
.login-page {
    position: relative;
    min-height: 100vh;
    padding: 0 40rpx 60rpx;
    display: flex;
    flex-direction: column;
    align-items: center;
    overflow: hidden;
    background: linear-gradient(180deg, #0b3b36 0%, #0f766e 34%, #f0fdfa 34%);
}

.decor {
    position: absolute;
    border-radius: 50%;
    pointer-events: none;
}

.decor-1 {
    top: -160rpx;
    right: -120rpx;
    width: 520rpx;
    height: 520rpx;
    border: 2rpx solid rgba(153, 246, 228, 0.18);
}

.decor-2 {
    top: 220rpx;
    left: -180rpx;
    width: 420rpx;
    height: 420rpx;
    background: radial-gradient(circle, rgba(45, 212, 191, 0.18), transparent 68%);
}

.header {
    position: relative;
    z-index: 1;
    margin-top: 100rpx;
    display: flex;
    flex-direction: column;
    align-items: center;
}

.logo {
    width: 112rpx;
    height: 112rpx;
    border-radius: 32rpx;
    background: linear-gradient(145deg, #14b8a6, #0d9488);
    box-shadow: 0 16rpx 36rpx rgba(4, 47, 46, 0.28);
    display: flex;
    align-items: center;
    justify-content: center;
}

.logo-text {
    font-size: 50rpx;
    font-weight: bold;
    color: #ffffff;
}

.title {
    margin-top: 28rpx;
    font-size: 52rpx;
    font-weight: bold;
    color: #ffffff;
    letter-spacing: 4rpx;
}

.subtitle {
    margin-top: 14rpx;
    font-size: 26rpx;
    color: rgba(255, 255, 255, 0.78);
    letter-spacing: 2rpx;
}

.form-card {
    position: relative;
    z-index: 1;
    width: 100%;
    margin-top: 70rpx;
    padding: 48rpx 40rpx 40rpx;
    border-radius: 28rpx;
    background-color: #ffffff;
    box-shadow: 0 24rpx 60rpx rgba(11, 59, 54, 0.16);
}

.form-head {
    margin-bottom: 34rpx;
    display: flex;
    flex-direction: column;
}

.form-title {
    font-size: 38rpx;
    font-weight: bold;
    color: #134e4a;
}

.form-desc {
    margin-top: 10rpx;
    font-size: 24rpx;
    color: #7b9a96;
}

.field {
    margin-bottom: 30rpx;
}

.label {
    display: block;
    margin-bottom: 14rpx;
    font-size: 26rpx;
    color: #475569;
    font-weight: 500;
}

.input {
    width: 100%;
    height: 88rpx;
    padding: 0 24rpx;
    border-radius: 16rpx;
    background-color: #f4fdfb;
    color: #1f2937;
    font-size: 30rpx;
    box-sizing: border-box;
}

.captcha-row {
    display: flex;
    align-items: center;
}

.captcha-input {
    flex: 1;
    min-width: 0;
}

.captcha-box {
    width: 220rpx;
    height: 88rpx;
    margin-left: 16rpx;
    border: 1rpx solid #c7efe8;
    border-radius: 16rpx;
    background-color: #e9fbf7;
    display: flex;
    align-items: center;
    justify-content: center;
    overflow: hidden;
}

.captcha-img {
    width: 100%;
    height: 100%;
}

.captcha-tip {
    font-size: 22rpx;
    color: #0f766e;
}

.login-btn {
    margin-top: 18rpx;
    height: 92rpx;
    line-height: 92rpx;
    border-radius: 18rpx;
    background: linear-gradient(135deg, #0d9488, #0f766e);
    box-shadow: 0 16rpx 30rpx rgba(13, 148, 136, 0.24);
    color: #ffffff;
    font-size: 32rpx;
    letter-spacing: 2rpx;
}

.login-btn[disabled] {
    opacity: 0.65;
}

.tip {
    display: block;
    margin-top: 24rpx;
    text-align: center;
    font-size: 22rpx;
    color: #a1b6b3;
}

.footer {
    position: relative;
    z-index: 1;
    margin-top: auto;
    padding-top: 40rpx;
    font-size: 22rpx;
    color: #8aa8a4;
}
</style>
