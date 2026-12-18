import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { currentRole, isPcRole, landingPath } from '../utils/permission.js'

const routes = [
    { path: '/', redirect: '/login' },
    { path: '/login', name: 'Login', component: () => import('../views/LoginPage.vue') },
    {
        path: '/home',
        name: 'Home',
        component: () => import('../views/Layout.vue'),
        redirect: () => landingPath(),
        meta: { roles: ['ADMIN', 'TEACHER'] },
        children: [
            {
                path: 'user',
                name: 'UserList',
                component: () => import('../views/user/UserList.vue'),
                meta: {
                    title: '用户管理',
                    description: '维护账号、角色与启用状态，保证系统访问安全可控。',
                    roles: ['ADMIN'],
                },
            },
            {
                path: 'category',
                name: 'CategoryList',
                component: () => import('../views/question/CategoryList.vue'),
                meta: {
                    title: '题目分类',
                    description: '按层级维护题库分类，让题目组织清晰有序。',
                    roles: ['ADMIN', 'TEACHER'],
                },
            },
            {
                path: 'question',
                name: 'QuestionList',
                component: () => import('../views/question/QuestionList.vue'),
                meta: {
                    title: '题目管理',
                    description: '管理题目内容、题型、难度与答案，支持批量导入导出。',
                    roles: ['ADMIN', 'TEACHER'],
                },
            },
            {
                path: 'paper',
                name: 'PaperList',
                component: () => import('../views/paper/PaperList.vue'),
                meta: {
                    title: '试卷管理',
                    description: '手动或随机组卷，配置题型、分值与题目顺序。',
                    roles: ['ADMIN', 'TEACHER'],
                },
            },
            {
                path: 'exam',
                name: 'ExamList',
                component: () => import('../views/exam/ExamList.vue'),
                meta: {
                    title: '考试管理',
                    description: '创建考试、发布安排并分配考生，掌握每场考试的状态。',
                    roles: ['ADMIN', 'TEACHER'],
                },
            },
            {
                path: 'result',
                name: 'ResultList',
                component: () => import('../views/result/ResultList.vue'),
                meta: {
                    title: '成绩管理',
                    description: '查看成绩、阅卷、统计与导出，洞察教学效果。',
                    roles: ['ADMIN', 'TEACHER'],
                },
            },
            {
                path: 'log',
                name: 'OperationLog',
                component: () => import('../views/log/OperationLogList.vue'),
                meta: {
                    title: '操作日志',
                    description: '查看关键管理动作与阅卷分值变化，做到操作留痕、可追溯。',
                    roles: ['ADMIN'],
                },
            },
        ],
    },
]

const router = createRouter({
    history: createWebHistory(),
    routes,
})

router.beforeEach((to, from, next) => {
    const token = localStorage.getItem('token')
    const role = currentRole()

    if (to.path === '/login') {
        if (token && isPcRole(role)) next(landingPath())
        else next()
        return
    }
    if (!token || !isPcRole(role)) {
        next('/login')
        return
    }
    const allowed = to.meta?.roles
    if (allowed && !allowed.includes(role)) {
        ElMessage.warning('当前账号无权访问该页面')
        next(landingPath())
        return
    }
    next()
})

export default router
