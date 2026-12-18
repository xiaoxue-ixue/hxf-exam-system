<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user.js'
import { login, getCaptcha } from '@/api/auth.js'
import { landingPath } from '@/utils/permission.js'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const form = reactive({
  username: '',
  password: '',
  captchaId: '',
  captchaCode: '',
})
const captcha = reactive({ captchaId: '', image: '' })
const error = ref('')
const showPassword = ref(false)
const loading = ref(false)

const features = [
  {
    title: '智能组卷',
    desc: '手动 / 随机组卷，按题型与难度灵活配置',
    path: 'M5 7h14M5 12h9M5 17h6M17 12l3 3-3 3',
  },
  {
    title: '在线答题',
    desc: '答题卡、倒计时、自动保存，体验流畅',
    path: 'M6 4h9a2 2 0 0 1 2 2v13H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2Zm3 5h5m-5 4h6',
  },
  {
    title: '自动判分',
    desc: '客观题即时评分，主观题高效阅卷',
    path: 'M5 12l4 4L19 6M5 19h14',
  },
  {
    title: '数据洞察',
    desc: '成绩统计、分布图表与一键导出',
    path: 'M5 18V9m5 9V5m5 13v-7m5 7V3',
  },
]

async function refreshCaptcha() {
  try {
    const data = await getCaptcha()
    captcha.captchaId = data.captchaId
    captcha.image = data.image
    form.captchaId = data.captchaId
  } catch (e) {
    captcha.captchaId = ''
    captcha.image = ''
  }
}

onMounted(refreshCaptcha)

async function handleLogin() {
  if (!form.username.trim() || !form.password.trim()) {
    error.value = '请输入账号和密码'
    return
  }
  if (!form.captchaCode.trim()) {
    error.value = '请输入验证码'
    return
  }
  if (!captcha.captchaId) {
    error.value = '验证码加载失败，请点击验证码区域重试'
    return
  }

  error.value = ''
  loading.value = true
  try {
    const data = await login({
      username: form.username.trim(),
      password: form.password,
      captchaId: captcha.captchaId,
      captchaCode: form.captchaCode.trim(),
    })
    if (data.role === 'STUDENT') {
      error.value = '学生账号请使用学生端登录'
      await refreshCaptcha()
      form.captchaCode = ''
      return
    }
    // data 即后端返回的 LoginVO：{token, userId, username, realName, role}
    userStore.setToken(data.token)
    userStore.setUserInfo(data)
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string'
        ? route.query.redirect
        : landingPath()
    router.push(redirect)
  } catch (e) {
    // 错误提示已由 request.js 响应拦截器统一弹出；验证码一次性，失败后必须换图
    form.captchaCode = ''
    await refreshCaptcha()
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <!-- 左侧品牌区 -->
    <section class="login-visual">
      <div class="visual-orbs" aria-hidden="true"></div>

      <div class="brand">
        <div class="brand-icon">
          <svg viewBox="0 0 48 48" width="30" height="30" fill="none" stroke="currentColor"
               stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round">
            <path d="M24 8 L40 16 L24 24 L8 16 Z"/>
            <path d="M14 20 v9 c0 0 5 5 10 5 s10 -5 10 -5 v-9"/>
            <path d="M40 16 v10"/>
          </svg>
        </div>
        <div class="brand-text">
          <strong>智考</strong>
          <span>在线考试系统</span>
        </div>
      </div>

      <div class="visual-copy">
        <p class="eyebrow">EXAM · MANAGEMENT</p>
        <h1>让每一次考试，<br/>都更从容。</h1>
        <p class="lead">
          集题库、组卷、考试、答题与成绩分析于一体的一站式在线考试平台。
        </p>
      </div>

      <ul class="feature-list">
        <li v-for="item in features" :key="item.title">
          <span class="feature-icon">
            <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor"
                 stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path :d="item.path"/>
            </svg>
          </span>
          <span class="feature-text">
            <strong>{{ item.title }}</strong>
            <span>{{ item.desc }}</span>
          </span>
        </li>
      </ul>

      <div class="visual-footer">滇池学院 · 软件工程综合实践</div>
    </section>

    <!-- 右侧登录区 -->
    <section class="login-panel">
      <div class="mobile-brand">
        <div class="brand-icon">
          <svg viewBox="0 0 48 48" width="24" height="24" fill="none" stroke="currentColor"
               stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round">
            <path d="M24 8 L40 16 L24 24 L8 16 Z"/>
            <path d="M14 20 v9 c0 0 5 5 10 5 s10 -5 10 -5 v-9"/>
            <path d="M40 16 v10"/>
          </svg>
        </div>
        <div class="brand-text">
          <strong>智考</strong>
          <span>在线考试系统</span>
        </div>
      </div>

      <div class="login-card">
        <div class="card-head">
          <span class="welcome-tag">管理后台</span>
          <h2>欢迎回来</h2>
          <p>请使用管理员或教师账号登录，开始管理考试。</p>
        </div>

        <form class="login-form" @submit.prevent="handleLogin">
          <label class="field-label" for="login-username">账号</label>
          <div class="field" :class="{ active: form.username !== '' }">
            <span class="icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor"
                   stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                <circle cx="12" cy="8" r="4"/>
                <path d="M4 21 c0 -4.4 3.6 -7 8 -7 s8 2.6 8 7"/>
              </svg>
            </span>
            <input id="login-username" v-model="form.username" type="text" autocomplete="username"
                   placeholder="请输入账号" @input="error = ''"/>
          </div>

          <label class="field-label" for="login-password">密码</label>
          <div class="field" :class="{ active: form.password !== '' }">
            <span class="icon" aria-hidden="true">
              <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor"
                   stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                <rect x="4" y="10" width="16" height="11" rx="2.5"/>
                <path d="M8 10 V7.5 C8 4.5 10 3 12 3 s4 1.5 4 4.5 V10"/>
              </svg>
            </span>
            <input id="login-password" v-model="form.password" :type="showPassword ? 'text' : 'password'"
                   autocomplete="current-password" placeholder="请输入密码" @input="error = ''"/>
            <button type="button" class="eye" :title="showPassword ? '隐藏密码' : '显示密码'"
                    :aria-label="showPassword ? '隐藏密码' : '显示密码'"
                    @click="showPassword = !showPassword">
              <svg v-if="!showPassword" viewBox="0 0 24 24" width="16" height="16" fill="none"
                   stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                <path d="M2 12 s3.6 -6.5 10 -6.5 S22 12 22 12 s-3.6 6.5 -10 6.5 S2 12 2 12Z"/>
                <circle cx="12" cy="12" r="2.6"/>
              </svg>
              <svg v-else viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor"
                   stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                <path d="M2 12 s3.6 -6.5 10 -6.5 S22 12 22 12 s-3.6 6.5 -10 6.5 S2 12 2 12Z"/>
                <circle cx="12" cy="12" r="2.6"/>
                <path d="M4 20 L20 4"/>
              </svg>
            </button>
          </div>

          <label class="field-label" for="login-captcha">验证码</label>
          <div class="captcha-row">
            <div class="field captcha-field" :class="{ active: form.captchaCode !== '' }">
              <span class="icon" aria-hidden="true">
                <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor"
                     stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M12 3l8 3v6c0 4.6-3.2 7.6-8 9-4.8-1.4-8-4.4-8-9V6Z"/>
                  <path d="M8.5 12l2.4 2.4 4.6-4.8"/>
                </svg>
              </span>
              <input id="login-captcha" v-model="form.captchaCode" type="text" maxlength="6"
                     autocomplete="off" placeholder="请输入图中字符" @input="error = ''"/>
            </div>
            <button type="button" class="captcha-box" title="点击刷新验证码"
                    aria-label="点击刷新验证码" @click="refreshCaptcha">
              <img v-if="captcha.image" :src="captcha.image" alt="图形验证码"/>
              <span v-else>{{ captcha.captchaId ? '加载中…' : '点击重试' }}</span>
            </button>
          </div>

          <p class="error" :class="{ show: error !== '' }" role="alert" aria-live="polite">
            <svg v-if="error" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor"
                 stroke-width="2" stroke-linecap="round" aria-hidden="true">
              <circle cx="12" cy="12" r="9"/>
              <path d="M12 7.5 v5.5"/>
              <path d="M12 16.6 v0.1"/>
            </svg>
            {{ error }}
          </p>

          <button class="submit" type="submit" :disabled="loading">
            {{ loading ? '登录中…' : '登录管理后台' }}
          </button>
        </form>

        <div class="login-tip">
          <span>演示账号</span>
          <strong>admin / 123456</strong>
        </div>
        <p class="login-note">学生请使用学生端 App / H5 登录</p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.login-page {
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(0, 0.95fr);
  min-height: 100vh;
  background: var(--app-bg);
}

.login-visual {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 46px 56px 38px;
  overflow: hidden;
  color: #fff;
  background:
    radial-gradient(circle at 86% 16%, rgba(45, 212, 191, 0.3), transparent 34%),
    radial-gradient(circle at 12% 88%, rgba(234, 88, 12, 0.16), transparent 26%),
    linear-gradient(150deg, #0b3b36 0%, #0f3d3a 42%, #0f172a 100%);
}

.visual-orbs {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.visual-orbs::before,
.visual-orbs::after {
  position: absolute;
  border: 1px solid rgba(153, 246, 228, 0.14);
  border-radius: 50%;
  content: '';
}

.visual-orbs::before {
  top: -180px;
  right: -160px;
  width: 520px;
  height: 520px;
}

.visual-orbs::after {
  right: 92px;
  bottom: -260px;
  width: 480px;
  height: 480px;
}

.brand {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 12px;
}

.brand-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 50px;
  height: 50px;
  border-radius: 16px;
  color: #fff;
  background: linear-gradient(145deg, #14b8a6, #0d9488);
  box-shadow: 0 12px 28px rgba(13, 148, 136, 0.4);
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.brand-text strong {
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 2px;
}

.brand-text span {
  color: rgba(226, 232, 240, 0.64);
  font-size: 11px;
  letter-spacing: 2px;
}

.visual-copy {
  position: relative;
  z-index: 1;
  margin: auto 0;
  padding: 40px 0 36px;
}

.eyebrow {
  margin-bottom: 18px;
  color: #5eead4;
  font-size: 12px;
  letter-spacing: 3px;
}

.visual-copy h1 {
  margin: 0;
  font-family: var(--app-font-heading);
  font-size: clamp(38px, 4.2vw, 60px);
  font-weight: 500;
  line-height: 1.18;
  letter-spacing: 2px;
}

.lead {
  max-width: 470px;
  margin-top: 22px;
  color: rgba(226, 232, 240, 0.72);
  font-size: 15px;
  line-height: 1.9;
}

.feature-list {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.feature-list li {
  display: flex;
  align-items: flex-start;
  gap: 11px;
}

.feature-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  flex: 0 0 38px;
  border: 1px solid rgba(94, 234, 212, 0.18);
  border-radius: 12px;
  color: #5eead4;
  background: rgba(20, 184, 166, 0.12);
}

.feature-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.feature-text strong {
  color: #f8fafc;
  font-size: 13.5px;
  font-weight: 600;
}

.feature-text span {
  color: rgba(203, 213, 225, 0.66);
  font-size: 11.5px;
  line-height: 1.55;
}

.visual-footer {
  position: relative;
  z-index: 1;
  margin-top: 34px;
  color: rgba(203, 213, 225, 0.42);
  font-size: 11.5px;
  letter-spacing: 1.2px;
}

.login-panel {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 44px;
  background:
    radial-gradient(circle at 80% 0%, rgba(153, 246, 228, 0.32), transparent 30%),
    #f7fffd;
}

.mobile-brand {
  display: none;
}

.login-card {
  width: 100%;
  max-width: 450px;
  padding: 38px 40px 32px;
  border: 1px solid rgba(13, 148, 136, 0.1);
  border-radius: 24px;
  background: #fff;
  box-shadow: 0 24px 60px rgba(15, 23, 42, 0.09);
}

.card-head {
  margin-bottom: 28px;
}

.welcome-tag {
  display: inline-block;
  margin-bottom: 13px;
  padding: 4px 11px;
  border-radius: 999px;
  color: #0f766e;
  background: #e6faf6;
  font-size: 11.5px;
  letter-spacing: 1px;
}

.card-head h2 {
  margin: 0;
  color: var(--app-ink);
  font-family: var(--app-font-heading);
  font-size: 34px;
  font-weight: 600;
  line-height: 1.2;
}

.card-head p {
  margin-top: 9px;
  color: #7b8b98;
  font-size: 12.5px;
}

.field-label {
  display: block;
  margin: 0 0 7px;
  color: #475569;
  font-size: 12.5px;
  font-weight: 500;
}

.field {
  display: flex;
  align-items: center;
  height: 46px;
  margin-bottom: 16px;
  padding: 0 12px;
  border: 1.5px solid #dcefeb;
  border-radius: 11px;
  background: #fbfffe;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, background-color 0.2s ease;
}

.field:focus-within {
  border-color: #14b8a6;
  background: #fff;
  box-shadow: 0 0 0 4px rgba(20, 184, 166, 0.11);
}

.field .icon {
  display: flex;
  color: #9fb8b5;
  transition: color 0.2s ease;
}

.field:focus-within .icon,
.field.active .icon {
  color: #0d9488;
}

.field input {
  flex: 1;
  height: 100%;
  min-width: 0;
  padding: 0 9px;
  border: none;
  outline: none;
  background: transparent;
  color: #1f2937;
  font-family: inherit;
  font-size: 14.5px;
}

.field input::placeholder {
  color: #b2c4c2;
  font-size: 13px;
}

.eye {
  display: flex;
  padding: 4px;
  border: none;
  background: transparent;
  color: #b2c4c2;
  cursor: pointer;
  transition: color 0.2s ease;
}

.eye:hover {
  color: #0d9488;
}

.captcha-row {
  display: flex;
  gap: 10px;
}

.captcha-field {
  flex: 1;
  min-width: 0;
}

.captcha-box {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 126px;
  height: 46px;
  flex: 0 0 126px;
  margin-bottom: 16px;
  padding: 0;
  overflow: hidden;
  border: 1.5px solid #dcefeb;
  border-radius: 11px;
  background: #f1fcfa;
  color: #7b9a96;
  font-family: inherit;
  font-size: 12px;
  cursor: pointer;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.captcha-box:hover {
  border-color: #14b8a6;
  box-shadow: 0 0 0 4px rgba(20, 184, 166, 0.09);
}

.captcha-box img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.error {
  display: flex;
  align-items: center;
  gap: 5px;
  height: 20px;
  margin: 0 0 8px;
  color: #dc2626;
  font-size: 12px;
  opacity: 0;
  transform: translateY(-2px);
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.error.show {
  opacity: 1;
  transform: translateY(0);
}

.submit {
  width: 100%;
  height: 46px;
  border: none;
  border-radius: 11px;
  color: #fff;
  background: linear-gradient(135deg, #0d9488 0%, #0f766e 100%);
  box-shadow: 0 10px 24px rgba(13, 148, 136, 0.24);
  font-family: inherit;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 1px;
  cursor: pointer;
  transition: transform 0.15s ease, box-shadow 0.2s ease, filter 0.2s ease;
}

.submit:hover:not(:disabled) {
  filter: brightness(1.04);
  transform: translateY(-1px);
  box-shadow: 0 14px 28px rgba(13, 148, 136, 0.3);
}

.submit:active:not(:disabled) {
  transform: translateY(0);
}

.submit:disabled {
  cursor: not-allowed;
  opacity: 0.72;
}

.login-tip {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-top: 20px;
  padding: 9px 12px;
  border-radius: 10px;
  color: #7b9a96;
  background: #f4fdfb;
  font-size: 12px;
}

.login-tip strong {
  color: #0f766e;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.login-note {
  margin-top: 12px;
  color: #a1b6b3;
  font-size: 11.5px;
  text-align: center;
}

@media (max-width: 960px) {
  .login-page {
    grid-template-columns: 1fr;
  }

  .login-visual {
    display: none;
  }

  .login-panel {
    min-height: 100vh;
    padding: 28px 20px;
  }

  .mobile-brand {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 22px;
    color: var(--app-ink);
  }

  .mobile-brand .brand-icon {
    width: 42px;
    height: 42px;
    border-radius: 13px;
  }

  .mobile-brand .brand-text span {
    color: #7b9a96;
  }

  .login-card {
    padding: 30px 24px 26px;
    border-radius: 20px;
  }
}
</style>
