<template>
  <div class="log-page">
    <el-card shadow="never" class="toolbar-card">
      <div class="toolbar">
        <div class="filters">
          <el-select v-model="query.module" placeholder="全部模块" clearable style="width: 160px">
            <el-option v-for="item in modules" :key="item" :label="item" :value="item" />
          </el-select>
          <el-input
              v-model="query.keyword"
              placeholder="搜索操作人 / 动作 / 对象 / 详情"
              clearable
              style="width: 280px"
              @keyup.enter="handleSearch"
          />
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </div>
        <div class="count">共 {{ total }} 条记录</div>
      </div>
    </el-card>

    <el-card shadow="never">
      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column label="操作时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="110" />
        <el-table-column label="模块" width="110">
          <template #default="{ row }">
            <el-tag effect="plain" round>{{ row.module }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="action" label="动作" width="150" />
        <el-table-column prop="target" label="操作对象" min-width="190" show-overflow-tooltip />
        <el-table-column prop="detail" label="详情" min-width="280" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.detail">{{ row.detail }}</span>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="ip" label="IP" width="130" />
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
          class="pagination"
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @change="loadData"
      />
    </el-card>

    <el-dialog v-model="detailVisible" title="操作日志详情" width="620px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="操作时间">{{ formatTime(currentLog.createdAt) }}</el-descriptions-item>
        <el-descriptions-item label="操作人">{{ currentLog.operatorName }}</el-descriptions-item>
        <el-descriptions-item label="模块">{{ currentLog.module }}</el-descriptions-item>
        <el-descriptions-item label="动作">{{ currentLog.action }}</el-descriptions-item>
        <el-descriptions-item label="操作对象">{{ currentLog.target || '—' }}</el-descriptions-item>
        <el-descriptions-item label="来源 IP">{{ currentLog.ip || '—' }}</el-descriptions-item>
        <el-descriptions-item label="详情">
          <span class="detail-text">{{ currentLog.detail || '—' }}</span>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button type="primary" @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { pageOperationLogs } from '../../api/operationLog.js'

const modules = ['用户管理', '题库分类', '题库管理', '试卷管理', '考试管理', '成绩管理', '个人信息', '其他']
const query = reactive({ pageNum: 1, pageSize: 10, module: '', keyword: '' })
const list = ref([])
const total = ref(0)
const loading = ref(false)
const detailVisible = ref(false)
const currentLog = ref({})

async function loadData() {
  loading.value = true
  try {
    const data = await pageOperationLogs(query)
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  loadData()
}

function handleReset() {
  query.module = ''
  query.keyword = ''
  query.pageNum = 1
  loadData()
}

function formatTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 19) : ''
}

function openDetail(row) {
  currentLog.value = row
  detailVisible.value = true
}

onMounted(loadData)
</script>

<style scoped>
.log-page {
  padding: 4px;
}

.toolbar-card {
  margin-bottom: 16px;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.filters {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.count {
  color: #7b9a96;
  font-size: 12px;
  white-space: nowrap;
}

.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}

.muted {
  color: #a1b6b3;
}

.detail-text {
  line-height: 1.7;
  word-break: break-word;
}
</style>
