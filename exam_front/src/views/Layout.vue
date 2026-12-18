<template>
  <el-container class="layout">
    <!-- 侧边栏：深青渐变 + 角色过滤菜单 -->
    <el-aside width="232px" class="aside">
      <div class="brand">
        <div class="brand-icon">
          <svg viewBox="0 0 48 48" width="25" height="25" fill="none" stroke="currentColor"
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

      <div class="nav-label">工作台</div>
      <el-menu router :default-active="route.path" class="side-menu">
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon"/></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>

      <div class="side-footer">
        <div class="role-card">
          <span class="role-label">当前身份</span>
          <strong>{{ roleName }}</strong>
          <span class="role-desc">{{ roleDesc }}</span>
        </div>
      </div>
    </el-aside>

    <el-container class="workspace">
      <el-header class="header">
        <div class="header-left">
          <div class="breadcrumb">工作台 <span>/</span> {{ pageTitle }}</div>
          <h1>{{ pageTitle }}</h1>
          <p>{{ pageDesc }}</p>
        </div>
        <div class="header-right">
          <div class="header-date">
            <el-icon><Calendar/></el-icon>
            {{ today }}
          </div>
          <el-dropdown trigger="click" @command="handleCommand">
            <div class="user-chip" tabindex="0" role="button" aria-label="打开用户菜单">
              <span class="avatar">{{ avatarText }}</span>
              <div class="user-meta">
                <strong>{{ userName }}</strong>
                <span>{{ roleName }}</span>
              </div>
              <el-icon class="chevron"><ArrowDown/></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">
                  <el-icon><User/></el-icon> 个人信息
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided>
                  <el-icon><SwitchButton/></el-icon> 退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <router-view/>
      </el-main>
    </el-container>

    <!-- 个人信息 / 修改密码（管理员与教师共用） -->
    <el-dialog v-model="profileVisible" title="个人信息" width="480px">
      <div class="profile-head">
        <span class="profile-avatar">{{ avatarText }}</span>
        <div class="profile-meta">
          <strong>{{ profile.realName || userName }}</strong>
          <span>{{ profile.roleName }} · {{ profile.username }}</span>
        </div>
      </div>
      <el-form label-width="88px">
        <el-form-item label="账号">
          <span>{{ profile.username }}</span>
        </el-form-item>
        <el-form-item label="角色">
          <el-tag effect="plain">{{ profile.roleName }}</el-tag>
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="profile.realName" maxlength="50" placeholder="请输入姓名"/>
        </el-form-item>
      </el-form>
      <el-divider content-position="left">修改密码</el-divider>
      <el-form label-width="88px">
        <el-form-item label="旧密码">
          <el-input v-model="password.oldPassword" type="password" show-password
                    placeholder="请输入当前密码"/>
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="password.newPassword" type="password" show-password
                    placeholder="6~20 位"/>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="profileVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveProfile">保存</el-button>
      </template>
    </el-dialog>
  </el-container>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowDown,
  Calendar,
  Collection,
  DataAnalysis,
  Document,
  DocumentChecked,
  SwitchButton,
  Tickets,
  User,
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user.js'
import { hasRole } from '@/utils/permission.js'
import { getProfile, updateProfile, changePassword } from '@/api/profile.js'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const allMenus = [
  { path: '/home/user', title: '用户管理', icon: User, roles: ['ADMIN'] },
  { path: '/home/category', title: '题目分类', icon: Collection, roles: ['ADMIN', 'TEACHER'] },
  { path: '/home/question', title: '题目管理', icon: Document, roles: ['ADMIN', 'TEACHER'] },
  { path: '/home/paper', title: '试卷管理', icon: Tickets, roles: ['ADMIN', 'TEACHER'] },
  { path: '/home/exam', title: '考试管理', icon: Calendar, roles: ['ADMIN', 'TEACHER'] },
  { path: '/home/result', title: '成绩管理', icon: DataAnalysis, roles: ['ADMIN', 'TEACHER'] },
  { path: '/home/log', title: '操作日志', icon: DocumentChecked, roles: ['ADMIN'] },
]
const menus = computed(() => allMenus.filter((item) => hasRole(item.roles)))

const roleText = { ADMIN: '管理员', TEACHER: '教师', STUDENT: '学生' }
const roleHint = {
  ADMIN: '拥有用户、题库、试卷、考试与成绩的全部管理权限。',
  TEACHER: '负责题库、组卷、考试安排、阅卷与成绩分析。',
  STUDENT: '学生请使用学生端参加考试。',
}
const roleName = computed(() => roleText[userStore.userInfo?.role] || '用户')
const roleDesc = computed(() => roleHint[userStore.userInfo?.role] || '')
const userName = computed(() => userStore.userInfo?.realName || userStore.userInfo?.username || '用户')
const avatarText = computed(() => (userName.value || 'U').trim().slice(0, 1).toUpperCase())
const pageTitle = computed(() => route.meta?.title || '工作台')
const pageDesc = computed(() => route.meta?.description || '在线考试系统管理后台')
const today = computed(() =>
  new Intl.DateTimeFormat('zh-CN', {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    weekday: 'long',
  }).format(new Date()),
)

const profileVisible = ref(false)
const saving = ref(false)
const profile = reactive({ username: '', realName: '', role: '', roleName: '' })
const password = reactive({ oldPassword: '', newPassword: '' })

async function handleCommand(command) {
  if (command === 'logout') {
    userStore.logout()
    router.push('/login')
  } else if (command === 'profile') {
    await openProfile()
  }
}

async function openProfile() {
  const data = await getProfile()
  Object.assign(profile, data)
  password.oldPassword = ''
  password.newPassword = ''
  profileVisible.value = true
}

async function saveProfile() {
  saving.value = true
  try {
    const data = await updateProfile({ realName: profile.realName })
    // 顶栏显示的是 store 里的姓名，改完要同步
    userStore.setUserInfo({ ...(userStore.userInfo || {}), realName: data.realName })
    if (password.oldPassword || password.newPassword) {
      await changePassword({ ...password })
      ElMessage.success('姓名与密码已更新')
    } else {
      ElMessage.success('个人信息已更新')
    }
    profileVisible.value = false
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.layout {
  height: 100vh;
  min-height: 720px;
  background: var(--app-bg);
}

.aside {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  padding: 22px 14px 18px;
  overflow: hidden;
  background: linear-gradient(180deg, #0b3b36 0%, #0f172a 100%);
}

.aside::before {
  position: absolute;
  top: -80px;
  right: -90px;
  width: 230px;
  height: 230px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(45, 212, 191, 0.25), transparent 68%);
  content: '';
  pointer-events: none;
}

.brand {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 4px 8px 28px;
}

.brand-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 42px;
  height: 42px;
  flex: 0 0 42px;
  border-radius: 14px;
  color: #fff;
  background: linear-gradient(145deg, #14b8a6, #0d9488);
  box-shadow: 0 8px 22px rgba(13, 148, 136, 0.38);
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.brand-text strong {
  color: #fff;
  font-size: 18px;
  font-weight: 600;
  letter-spacing: 1px;
}

.brand-text span {
  color: rgba(226, 232, 240, 0.6);
  font-size: 11px;
  letter-spacing: 1.8px;
}

.nav-label {
  padding: 0 12px 10px;
  color: rgba(203, 213, 225, 0.46);
  font-size: 11px;
  letter-spacing: 2px;
}

.side-menu {
  position: relative;
  z-index: 1;
  flex: 1;
  border-right: none;
  background: transparent;
}

:deep(.side-menu .el-menu-item) {
  position: relative;
  height: 46px;
  margin: 4px 0;
  padding: 0 14px !important;
  border-radius: 12px;
  color: #cbd5e1;
  font-size: 14px;
  line-height: 46px;
  transition: background-color 0.2s ease, color 0.2s ease, box-shadow 0.2s ease;
}

:deep(.side-menu .el-menu-item .el-icon) {
  margin-right: 10px;
  font-size: 17px;
}

:deep(.side-menu .el-menu-item:hover) {
  color: #fff;
  background: rgba(255, 255, 255, 0.07);
}

:deep(.side-menu .el-menu-item.is-active) {
  color: #fff;
  background: linear-gradient(90deg, rgba(20, 184, 166, 0.3), rgba(20, 184, 166, 0.08));
  box-shadow: inset 0 0 0 1px rgba(45, 212, 191, 0.2);
}

:deep(.side-menu .el-menu-item.is-active::before) {
  position: absolute;
  top: 12px;
  bottom: 12px;
  left: 0;
  width: 3px;
  border-radius: 0 3px 3px 0;
  background: #2dd4bf;
  content: '';
}

.side-footer {
  position: relative;
  z-index: 1;
  margin-top: auto;
}

.role-card {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px;
  border: 1px solid rgba(148, 163, 184, 0.14);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.045);
}

.role-label {
  color: rgba(203, 213, 225, 0.55);
  font-size: 11px;
  letter-spacing: 1.5px;
}

.role-card strong {
  color: #fff;
  font-size: 15px;
}

.role-desc {
  color: rgba(203, 213, 225, 0.62);
  font-size: 11.5px;
  line-height: 1.6;
}

.workspace {
  min-width: 0;
}

.header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  height: auto;
  padding: 22px 32px 16px;
  gap: 20px;
  border-bottom: 1px solid rgba(13, 148, 136, 0.08);
  background: rgba(240, 253, 250, 0.88);
  backdrop-filter: blur(12px);
}

.breadcrumb {
  margin-bottom: 5px;
  color: #7b9a96;
  font-size: 12px;
  letter-spacing: 0.4px;
}

.breadcrumb span {
  margin: 0 6px;
  color: #b6d3cf;
}

.header-left h1 {
  color: var(--app-ink);
  font-family: var(--app-font-heading);
  font-size: 30px;
  font-weight: 600;
  line-height: 1.2;
  letter-spacing: 0.5px;
}

.header-left p {
  margin-top: 6px;
  max-width: 640px;
  color: #64748b;
  font-size: 13px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 18px;
  padding-top: 4px;
}

.header-date {
  display: flex;
  align-items: center;
  gap: 7px;
  color: #64748b;
  font-size: 12px;
  white-space: nowrap;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 12px 6px 7px;
  border: 1px solid rgba(13, 148, 136, 0.12);
  border-radius: 999px;
  background: #fff;
  box-shadow: 0 4px 14px rgba(15, 23, 42, 0.04);
  cursor: pointer;
  transition: box-shadow 0.2s ease, transform 0.2s ease;
}

.user-chip:hover {
  transform: translateY(-1px);
  box-shadow: 0 8px 20px rgba(15, 23, 42, 0.07);
}

.avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  color: #fff;
  background: linear-gradient(135deg, #0d9488, #14b8a6);
  font-size: 15px;
  font-weight: 600;
}

.user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.user-meta strong {
  color: #1f2937;
  font-size: 13px;
  font-weight: 600;
}

.user-meta span {
  color: #0f766e;
  font-size: 11px;
}

.chevron {
  color: #94a3b8;
  font-size: 12px;
}

.main {
  padding: 24px 32px 32px;
  overflow: auto;
}

.profile-head {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 20px;
  padding: 16px;
  border-radius: 14px;
  background: linear-gradient(135deg, #ecfdf8, #f6fffd);
}

.profile-avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 48px;
  height: 48px;
  border-radius: 50%;
  color: #fff;
  background: linear-gradient(135deg, #0d9488, #14b8a6);
  font-size: 20px;
  font-weight: 600;
}

.profile-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.profile-meta strong {
  color: var(--app-ink);
  font-size: 16px;
}

.profile-meta span {
  color: #64748b;
  font-size: 12px;
}

@media (max-width: 1100px) {
  .header-date {
    display: none;
  }
}

@media (max-width: 900px) {
  .aside {
    width: 72px !important;
    padding: 18px 10px;
  }

  .brand {
    justify-content: center;
    padding: 4px 0 24px;
  }

  .brand-text,
  .nav-label,
  .role-card {
    display: none;
  }

  :deep(.side-menu .el-menu-item) {
    justify-content: center;
    padding: 0 !important;
  }

  :deep(.side-menu .el-menu-item .el-icon) {
    margin-right: 0;
  }

  :deep(.side-menu .el-menu-item span) {
    display: none;
  }

  .header {
    padding: 18px;
  }

  .header-left h1 {
    font-size: 24px;
  }

  .header-left p {
    display: none;
  }

  .main {
    padding: 18px;
  }
}
</style>
