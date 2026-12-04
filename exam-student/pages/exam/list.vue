<template>
    <view class="page">
        <!-- 状态筛选：5 种状态，横向滚动避免挤压 -->
        <scroll-view class="tabs" scroll-x :show-scrollbar="false">
            <view
                v-for="tab in tabs"
                :key="tab"
                class="tab"
                :class="{ active: filter === tab }"
                @click="filter = tab"
            >
                <text class="tab-text">{{ tab }}</text>
                <text class="tab-count">{{ countOf(tab) }}</text>
            </view>
        </scroll-view>

        <view v-if="loading" class="tip">加载中…</view>
        <view v-else-if="filtered.length === 0" class="empty">
            <text class="empty-title">{{ filter === '全部' ? '还没有分配给我的考试' : '没有' + filter + '的考试' }}</text>
            <text class="empty-desc">教师在 PC 端「考试管理」里发布并分配考生后，这里就会出现</text>
        </view>
        <view v-else class="list">
            <view v-for="item in filtered" :key="item.id" class="card" @click="goDetail(item)">
                <view class="card-head">
                    <text class="card-name">{{ item.name }}</text>
                    <text class="badge" :class="badgeClass(item.statusName)">{{ item.statusName }}</text>
                </view>
                <text class="card-line">试卷：{{ item.paperName }}</text>
                <text class="card-line">时间：{{ formatShort(item.startTime) }} ~ {{ formatShort(item.endTime) }}</text>
                <view class="card-foot">
                    <text class="card-meta">{{ item.questionCount }} 题 · {{ item.totalScore }} 分 · {{ item.duration }} 分钟</text>
                    <text class="card-hint" :class="hintClass(item)">
                        {{ hintOf(item) }}
                    </text>
                </view>
            </view>
        </view>
    </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onShow, onPullDownRefresh } from '@dcloudio/uni-app'
import { requireLogin } from '@/utils/auth.js'
import { getMyExams } from '@/api/exam.js'
import { formatShort } from '@/utils/format.js'

// 五种状态与后端 statusName 完全一致，直接拿来筛选；「全部」是额外的汇总项
const tabs = ['全部', '未参加未开始', '未参加正在进行', '已参加正在进行', '未参加已结束', '已参加已结束']
const filter = ref('全部')
const list = ref([])
const loading = ref(false)

// 筛选后的列表：只影响显示，不重新请求（数据本来就全在手上）
const filtered = computed(() => {
    if (filter.value === '全部') return list.value
    return list.value.filter((item) => item.statusName === filter.value)
})

function countOf(tab) {
    if (tab === '全部') return list.value.length
    return list.value.filter((item) => item.statusName === tab).length
}

async function loadData() {
    // 守卫：没有 token 就踢回登录页，并且不再往下执行
    if (!requireLogin()) return
    loading.value = true
    try {
        list.value = await getMyExams()
    } finally {
        loading.value = false
    }
}

// 用 onShow 而不是 onLoad：从「详情」「答题」返回时要重新取一次，
// 因为考试状态（待考 -> 进行中 -> 已结束）会随时间变化。
onShow(() => {
    loadData()
})

// 下拉刷新：移动端的习惯动作
onPullDownRefresh(async () => {
    await loadData()
    uni.stopPullDownRefresh()
})

function badgeClass(statusName) {
    if (statusName === '未参加正在进行') return 'badge-going'
    if (statusName === '已参加正在进行') return 'badge-submitted'
    if (statusName === '未参加未开始') return 'badge-wait'
    if (statusName === '已参加已结束') return 'badge-finished'
    return 'badge-done'
}

/** 卡片右下角的一句话：把"下一步能做什么"直接写在列表上 */
function hintOf(item) {
    if (item.canEnter) return '可进入考试'
    if (item.canViewResult) return '查看成绩与解析'
    return item.enterHint
}

function hintClass(item) {
    if (item.canEnter || item.canViewResult) return 'ok'
    return ''
}

function goDetail(item) {
    // 已交卷且考试结束：直接进成绩页；其余情况进详情页看提示
    if (item.canViewResult) {
        uni.navigateTo({ url: '/pages/result/result?id=' + item.id })
        return
    }
    // 普通页面（非 TabBar）用 navigateTo，会进入页面栈，可以返回
    uni.navigateTo({ url: '/pages/exam/detail?id=' + item.id })
}
</script>

<style scoped>
.page {
    min-height: 100vh;
    padding: 24rpx;
    padding-bottom: 40rpx;
}
.tabs {
    white-space: nowrap;
    background-color: #ffffff;
    border-radius: 16rpx;
}
.tab {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    padding: 24rpx 24rpx;
    border-bottom: 4rpx solid transparent;
}
.tab.active {
    border-bottom-color: #007aff;
}
.tab-text {
    font-size: 26rpx;
    color: #666666;
}
.tab.active .tab-text {
    color: #007aff;
    font-weight: 500;
}
.tab-count {
    margin-left: 8rpx;
    font-size: 20rpx;
    color: #999999;
}
.tab.active .tab-count {
    color: #007aff;
}
.tip {
    padding: 120rpx 0;
    text-align: center;
    font-size: 26rpx;
    color: #999999;
}
.empty {
    padding: 120rpx 40rpx;
    display: flex;
    flex-direction: column;
    align-items: center;
}
.empty-title {
    font-size: 30rpx;
    color: #666666;
}
.empty-desc {
    margin-top: 16rpx;
    font-size: 24rpx;
    color: #999999;
    text-align: center;
    line-height: 1.6;
}
.list {
    margin-top: 20rpx;
}
.card {
    margin-bottom: 20rpx;
    padding: 28rpx;
    background-color: #ffffff;
    border-radius: 16rpx;
    display: flex;
    flex-direction: column;
    box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.04);
}
.card-head {
    display: flex;
    align-items: center;
}
.card-name {
    flex: 1;
    font-size: 32rpx;
    font-weight: 500;
    color: #333333;
}
.badge {
    padding: 4rpx 16rpx;
    font-size: 22rpx;
    border-radius: 20rpx;
}
.badge-going {
    color: #18a058;
    background-color: #e8f8ee;
}
.badge-submitted {
    color: #f0ad4e;
    background-color: #fff4e5;
}
.badge-wait {
    color: #007aff;
    background-color: #e8f1ff;
}
.badge-finished {
    color: #4a90e2;
    background-color: #eef4fd;
}
.badge-done {
    color: #999999;
    background-color: #f0f0f0;
}
.card-line {
    margin-top: 12rpx;
    font-size: 26rpx;
    color: #666666;
}
.card-foot {
    margin-top: 20rpx;
    padding-top: 20rpx;
    border-top: 1rpx solid #f0f0f0;
    display: flex;
    align-items: center;
    justify-content: space-between;
}
.card-meta {
    font-size: 24rpx;
    color: #999999;
}
.card-hint {
    font-size: 24rpx;
    color: #dd524d;
}
.card-hint.ok {
    color: #18a058;
}
</style>