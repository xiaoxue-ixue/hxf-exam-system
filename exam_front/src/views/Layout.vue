<template>
  <el-container class="layout">
    <!-- 侧边栏 -->
    <el-aside width="200px" class="aside">
      <div class="logo">在线考试系统</div>
      <el-menu
          router
          :default-active="$route.path"
          background-color="#001529"
          text-color="#ccc"
          active-text-color="#409eff"
      >
        <el-menu-item index="/home/user">
          <span>用户管理</span>
        </el-menu-item>
        <el-menu-item index="/home/category">
          <span>题目分类</span>
        </el-menu-item>
        <el-menu-item index="/home/question">
          <span>题目管理</span>
        </el-menu-item>
        <el-menu-item index="/home/paper">
          <span>试卷管理</span>
        </el-menu-item>
        <el-menu-item index="/home/exam">
          <span>考试管理</span>
        </el-menu-item>
        <el-menu-item index="/home/result">
          <span>成绩管理</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <!-- 顶栏 -->
      <el-header class="header">
        <span class="title">在线考试系统</span>
        <el-dropdown @command="handleCommand">
          <span class="user-name">
            {{ userStore.userInfo?.realName || userStore.userInfo?.username }}
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人信息</el-dropdown-item>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <!-- 内容区：由子路由渲染 -->
      <el-main class="main">
        <router-view/>
      </el-main>
    </el-container>

    <!-- 个人信息 / 修改密码（三种角色共用） -->
    <el-dialog v-model="profileVisible" title="个人信息" width="460px">
      <el-form label-width="90px">
        <el-form-item label="账号">
          <span>{{ profile.username }}</span>
        </el-form-item>
        <el-form-item label="角色">
          <span>{{ profile.roleName }}</span>
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="profile.realName" maxlength="50"/>
        </el-form-item>
      </el-form>
      <el-divider content-position="left">修改密码</el-divider>
      <el-form label-width="90px">
        <el-form-item label="旧密码">
          <el-input v-model="password.oldPassword" type="password" show-password/>
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="password.newPassword" type="password" show-password placeholder="6~20 位"/>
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
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user.js'
import { getProfile, updateProfile, changePassword } from '@/api/profile.js'

const router = useRouter()
const userStore = useUserStore()

const profileVisible = ref(false)
const saving = ref(false)
const profile = reactive({ username: '', realName: '', roleName: '' })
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
}

.aside {
  background: #001529;
}

.logo {
  height: 60px;
  line-height: 60px;
  text-align: center;
  color: #fff;
  font-size: 18px;
  font-weight: bold;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #eee;
  background: #fff;
}

.title {
  font-size: 16px;
  font-weight: bold;
}

.user-name {
  cursor: pointer;
  color: #333;
}

.main {
  background: #f5f5f5;
}
</style>