<template>
  <div>
    <!-- 搜索栏 -->
    <el-card class="search-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="考试名称">
          <el-input v-model="query.keyword" placeholder="搜索考试名称" clearable style="width: 220px"
                    @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 列表 -->
    <el-card>
      <div class="toolbar">
        <el-button type="primary" @click="openDialog()">新增考试</el-button>
      </div>
      <el-table :data="list" v-loading="loading" border>
        <el-table-column prop="id" label="ID" width="55" />
        <el-table-column prop="name" label="考试名称" min-width="150" show-overflow-tooltip />
        <el-table-column prop="paperName" label="试卷" width="130" show-overflow-tooltip />
        <el-table-column label="开始时间" width="160">
          <template #default="{ row }">{{ formatTime(row.startTime) }}</template>
        </el-table-column>
        <el-table-column label="结束时间" width="160">
          <template #default="{ row }">{{ formatTime(row.endTime) }}</template>
        </el-table-column>
        <el-table-column prop="duration" label="时长(分)" width="80" />
        <el-table-column prop="passScore" label="及格分" width="70" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="statusTagMap[row.status]">{{ row.statusName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="快照" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.snapshotCreatedAt" type="success" effect="plain">已冻结</el-tag>
            <el-tag v-else type="info" effect="plain">未冻结</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="studentCount" label="考生数" width="70" />
        <el-table-column label="操作" width="260">
          <template #default="{ row }">
            <el-button size="small" @click="openStudentDialog(row)">分配考生</el-button>
            <el-button v-if="row.status === 0" size="small" type="success" @click="handlePublish(row)">发布</el-button>
            <el-button v-if="row.status === 1" size="small" type="warning" @click="handleUnpublish(row)">撤销</el-button>
            <el-button size="small" @click="openDialog(row)">编辑</el-button>
            <el-button v-permission="'ADMIN'" size="small" type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="query.pageNum"
                     v-model:page-size="query.pageSize" :total="total" :page-sizes="[10, 20, 50]"
                     layout="total, sizes, prev, pager, next" @change="loadData" />
    </el-card>

    <!-- 新增/编辑考试对话框 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑考试' : '新增考试'" width="620px" top="5vh">
      <el-form :model="form" label-width="90px">
        <el-form-item label="考试名称">
          <el-input v-model="form.name" maxlength="100" show-word-limit placeholder="请输入考试名称" />
        </el-form-item>
        <el-form-item label="关联试卷">
          <el-select v-model="form.paperId" placeholder="请选择试卷" style="width: 100%">
            <el-option v-for="p in paperList" :key="p.id"
                       :label="`${p.name}（${p.totalScore}分/${p.duration}分钟）`" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间">
          <el-date-picker v-model="form.startTime" type="datetime" placeholder="选择开始时间"
                          style="width: 100%" />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker v-model="form.endTime" type="datetime" placeholder="选择结束时间"
                          style="width: 100%" />
        </el-form-item>
        <el-form-item label="考试时长">
          <el-input-number v-model="form.duration" :min="1" :max="240" /> 分钟
        </el-form-item>
        <el-form-item label="及格分">
          <el-input-number v-model="form.passScore" :min="0" :max="1000" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">确定</el-button>
      </template>
    </el-dialog>

    <!-- 分配考生对话框 -->
    <el-dialog v-model="studentVisible" title="分配考生" width="620px" top="5vh">
      <p class="tip">勾选需要参加考试的学生，点击确定保存。</p>
      <el-table ref="studentTableRef" :data="allStudents" row-key="userId" border max-height="400"
                @selection-change="onStudentSelectionChange">
        <el-table-column type="selection" reserve-selection width="50" />
        <el-table-column prop="username" label="账号" width="140" />
        <el-table-column prop="realName" label="姓名" width="140" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="studentVisible = false">取消</el-button>
        <el-button type="primary" :loading="studentSaving" @click="handleSaveStudents">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  pageExams, getExamDetail, addExam, updateExam, deleteExam,
  publishExam, unpublishExam, listExamStudents, saveExamStudents, pageStudents,
} from '../../api/exam'
import { pagePapers } from '../../api/paper'

// 状态标签颜色：0 未发布（灰）/ 1 已发布（绿）
const statusTagMap = { 0: 'info', 1: 'success' }

// 列表
const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, keyword: null })

// 新增/编辑
const dialogVisible = ref(false)
const form = reactive({ id: null, name: '', paperId: null, startTime: null, endTime: null, duration: 60, passScore: 60 })
const paperList = ref([])

// 分配考生
const studentVisible = ref(false)
const studentSaving = ref(false)
const currentExamId = ref(null)
const allStudents = ref([])
const studentSelection = ref([])
const studentTableRef = ref(null)

async function loadData() {
  loading.value = true
  try {
    const data = await pageExams(query)
    list.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.pageNum = 1
  loadData()
}

function handleReset() {
  query.keyword = null
  query.pageNum = 1
  loadData()
}

/** 显示用：只做字符串替换，不经过 Date（避免被时区转换） */
function formatTime(dt) {
  if (!dt) return '-'
  return dt.replace('T', ' ').replace(/\.\d+$/, '')
}

/** 提交用：按本地时间各字段自己拼，不能用 toISOString()（那是 UTC） */
function toLocalString(dt) {
  const p = n => String(n).padStart(2, '0')
  return `${dt.getFullYear()}-${p(dt.getMonth() + 1)}-${p(dt.getDate())}`
    + `T${p(dt.getHours())}:${p(dt.getMinutes())}:${p(dt.getSeconds())}`
}

async function loadPapers() {
  const data = await pagePapers({ pageNum: 1, pageSize: 1000 })
  paperList.value = data.records
}

// ===== 新增/编辑 =====
function openDialog(row) {
  if (row) {
    getExamDetail(row.id).then(d => {
      form.id = d.id
      form.name = d.name
      form.paperId = d.paperId
      // 后端字符串 → Date 对象（按本地时间解析），供选择器显示
      form.startTime = d.startTime ? new Date(d.startTime) : null
      form.endTime = d.endTime ? new Date(d.endTime) : null
      form.duration = d.duration
      form.passScore = d.passScore
    })
  } else {
    form.id = null
    form.name = ''
    form.paperId = null
    form.startTime = null
    form.endTime = null
    form.duration = 60
    form.passScore = 60
  }
  loadPapers()
  dialogVisible.value = true
}

async function handleSave() {
  if (!form.name) {
    ElMessage.warning('请输入考试名称')
    return
  }
  if (!form.paperId) {
    ElMessage.warning('请选择关联试卷')
    return
  }
  if (!form.startTime || !form.endTime) {
    ElMessage.warning('请设置开始和结束时间')
    return
  }
  // 浅拷贝：转换只影响 data，不污染 form（否则选择器会显示不出时间）
  const data = { ...form }
  if (data.startTime instanceof Date) data.startTime = toLocalString(data.startTime)
  if (data.endTime instanceof Date) data.endTime = toLocalString(data.endTime)
  if (form.id) {
    await updateExam(data)
    ElMessage.success('修改成功')
  } else {
    await addExam(data)
    ElMessage.success('新增成功')
  }
  dialogVisible.value = false
  loadData()
}

// ===== 分配考生 =====
async function openStudentDialog(row) {
  currentExamId.value = row.id
  studentSelection.value = []
  studentVisible.value = true
  // 加载全部学生
  allStudents.value = await pageStudents()
  // 加载已分配考生并回勾：否则"什么都不动点确定"会把名单清空
  const assigned = await listExamStudents(row.id)
  const assignedIds = new Set(assigned.map(s => s.userId))
  studentTableRef.value?.clearSelection()
  await nextTick()
  allStudents.value.forEach(s => {
    if (assignedIds.has(s.userId)) {
      studentTableRef.value?.toggleRowSelection(s, true)
    }
  })
}

function onStudentSelectionChange(rows) {
  studentSelection.value = rows
}

async function handleSaveStudents() {
  studentSaving.value = true
  try {
    await saveExamStudents(currentExamId.value, {
      studentIds: studentSelection.value.map(s => s.userId),
    })
    ElMessage.success('考生分配成功')
    studentVisible.value = false
    loadData()
  } finally {
    studentSaving.value = false
  }
}

// ===== 发布、撤销与删除 =====
async function handlePublish(row) {
  await ElMessageBox.confirm(`确定发布考试「${row.name}」吗？发布后学生即可参加考试。`, '确认发布', { type: 'warning' })
  await publishExam(row.id)
  ElMessage.success('发布成功')
  loadData()
}

async function handleUnpublish(row) {
  await ElMessageBox.confirm(`确定撤销「${row.name}」的发布吗？`, '确认撤销', { type: 'warning' })
  await unpublishExam(row.id)
  ElMessage.success('已撤销')
  loadData()
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除考试「${row.name}」吗？`, '提示', { type: 'warning' })
  await deleteExam(row.id)
  ElMessage.success('删除成功')
  loadData()
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.search-card {
  margin-bottom: 16px;
}

.toolbar {
  margin-bottom: 16px;
}

.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}

.tip {
  margin: 0 0 12px;
  color: #909399;
  font-size: 13px;
}
</style>
