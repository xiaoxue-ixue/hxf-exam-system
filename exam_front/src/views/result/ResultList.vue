<template>
  <div class="result-page">
    <el-card shadow="never" class="toolbar">
      <el-select v-model="examId" placeholder="请选择考试" style="width: 320px" @change="loadAll">
        <el-option v-for="e in exams" :key="e.id" :label="e.name" :value="e.id"/>
      </el-select>
      <el-button type="primary" :disabled="!examId" @click="handleExport">导出成绩单</el-button>
    </el-card>

    <template v-if="examId">
      <el-row :gutter="16" class="cards">
        <el-col :span="6">
          <el-card shadow="never">
            <div class="metric">
              <div class="metric-value">{{ stats?.submittedCount || 0 }} / {{ stats?.assignedCount || 0 }}</div>
              <div class="metric-label">交卷 / 应考（缺考不计入统计）</div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card shadow="never">
            <div class="metric">
              <div class="metric-value">{{ stats?.avgScore ?? '-' }}</div>
              <div class="metric-label">平均分</div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card shadow="never">
            <div class="metric">
              <div class="metric-value">{{ stats?.maxScore ?? '-' }} / {{ stats?.minScore ?? '-' }}</div>
              <div class="metric-label">最高分 / 最低分</div>
            </div>
          </el-card>
        </el-col>
        <el-col :span="6">
          <el-card shadow="never">
            <div class="metric">
              <div class="metric-value">{{ stats?.passRate ?? 0 }}%</div>
              <div class="metric-label">及格率（{{ stats?.passCount || 0 }} / {{ stats?.submittedCount || 0 }}）</div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <el-alert
          v-if="stats && stats.pendingCount > 0"
          class="alert"
          type="warning"
          show-icon
          :closable="false"
          :title="`还有 ${stats.pendingCount} 份卷子未阅卷，上面的平均分与及格率只是暂定值`"
      />

      <el-row :gutter="16" class="charts">
        <el-col :span="14">
          <el-card shadow="never" header="分数段分布（柱状图）">
            <div ref="barRef" class="chart"></div>
          </el-card>
        </el-col>
        <el-col :span="10">
          <el-card shadow="never" header="及格占比（饼图）">
            <div ref="pieRef" class="chart"></div>
          </el-card>
        </el-col>
      </el-row>

      <el-card shadow="never" header="成绩列表">
        <el-table :data="rows" v-loading="loading" border stripe>
          <el-table-column prop="username" label="账号" width="120"/>
          <el-table-column prop="realName" label="姓名" width="110"/>
          <el-table-column prop="objectiveScore" label="客观题" width="90"/>
          <el-table-column prop="subjectiveScore" label="主观题" width="90"/>
          <el-table-column prop="totalScore" label="总分" width="80"/>
          <el-table-column prop="passScore" label="及格分" width="90"/>
          <el-table-column label="是否及格" width="100">
            <template #default="{ row }">
              <el-tag v-if="row.isPass === true" type="success">及格</el-tag>
              <el-tag v-else-if="row.isPass === false" type="danger">未及格</el-tag>
              <el-tag v-else type="warning">待阅卷</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="待阅题数" width="100">
            <template #default="{ row }">
              <span :class="{ pending: row.pendingCount > 0 }">{{ row.pendingCount }}</span>
            </template>
          </el-table-column>
          <el-table-column label="切屏" width="130">
            <template #default="{ row }">
              <span v-if="row.switchCount === null || row.switchCount === undefined" class="muted">—</span>
              <el-tag v-else :type="row.switchViolation ? 'danger' : 'info'" effect="plain">
                {{ row.switchCount }} 次<template v-if="row.switchViolation"> · 违规</template>
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="交卷时间" min-width="170">
            <template #default="{ row }">{{ formatTime(row.submitTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="90" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openGrade(row)">阅卷</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="rows.length === 0" description="这场考试还没有人交卷"/>
      </el-card>
    </template>
    <el-empty v-else description="请选择一场考试"/>

    <!-- 阅卷对话框：客观题只读，主观题给分 -->
    <el-dialog v-model="gradeVisible" :title="`阅卷：${gradeStudent.realName || gradeStudent.username}`" width="960px">
      <el-table :data="details" border max-height="420">
        <el-table-column prop="seq" label="题号" width="70"/>
        <el-table-column prop="typeName" label="题型" width="90"/>
        <el-table-column prop="stem" label="题干" min-width="180" show-overflow-tooltip/>
        <el-table-column prop="studentAnswer" label="学生答案" min-width="150" show-overflow-tooltip/>
        <el-table-column prop="correctAnswer" label="参考答案" min-width="150" show-overflow-tooltip/>
        <el-table-column prop="maxScore" label="满分" width="70"/>
        <el-table-column label="得分 / 给分" width="150">
          <template #default="{ row }">
            <span v-if="row.objective">{{ row.score ?? 0 }}</span>
            <el-input-number
                v-else
                v-model="gradeScores[row.questionId]"
                :min="0"
                :max="row.maxScore"
                size="small"
            />
          </template>
        </el-table-column>
      </el-table>
      <div class="dialog-tip">客观题（单选、多选、判断）由系统自动判分，不能手工给分；只需给填空题、简答题打分。</div>
      <template #footer>
        <el-button @click="gradeVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitGrade()">提交阅卷</el-button>
        <el-button :loading="saving" @click="submitGrade(true)">保存并批下一份</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import {
  pageExams,
  getExamResults,
  getAnswerDetail,
  gradeAnswers,
  getExamStatistics,
  exportExamResults,
} from '../../api/exam.js'

const exams = ref([])
const examId = ref(null)
const rows = ref([])
const stats = ref(null)
const loading = ref(false)

const gradeVisible = ref(false)
const gradeStudent = ref({})
const details = ref([])
const gradeScores = reactive({})
const saving = ref(false)

const barRef = ref(null)
const pieRef = ref(null)
let barChart = null
let pieChart = null

const selectedExam = computed(() => exams.value.find((e) => e.id === examId.value))

onMounted(async () => {
  const page = await pageExams({ pageNum: 1, pageSize: 100 })
  exams.value = page.records || []
  if (exams.value.length > 0) {
    examId.value = exams.value[0].id
    await loadAll()
  }
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  barChart?.dispose()
  pieChart?.dispose()
  barChart = null
  pieChart = null
})

async function loadAll() {
  if (!examId.value) return
  loading.value = true
  try {
    const [list, stat] = await Promise.all([
      getExamResults(examId.value),
      getExamStatistics(examId.value),
    ])
    rows.value = list || []
    stats.value = stat || {}
    await nextTick()
    renderCharts()
  } finally {
    loading.value = false
  }
}

/**
 * 画两张图：柱状图看分数段分布，饼图看及格占比。
 * 数据全部来自接口，分段口径改在后端，这里不需要动。
 */
function renderCharts() {
  if (!stats.value) return
  if (!barChart && barRef.value) barChart = echarts.init(barRef.value)
  if (!pieChart && pieRef.value) pieChart = echarts.init(pieRef.value)

  const segments = stats.value.segments || []
  barChart?.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 30, bottom: 30 },
    xAxis: { type: 'category', data: segments.map((s) => s.label) },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{
      type: 'bar',
      barWidth: '45%',
      itemStyle: { color: '#0d9488', borderRadius: [6, 6, 0, 0] },
      data: segments.map((s) => s.count),
    }],
  })

  const passCount = stats.value.passCount || 0
  const pendingCount = stats.value.pendingCount || 0
  // 未及格 = 交卷人数 - 及格人数 - 待阅卷人数：待阅卷的人不能算进「未及格」
  const failCount = Math.max(0, (stats.value.submittedCount || 0) - passCount - pendingCount)
  pieChart?.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} 人（{d}%）' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie',
      radius: ['45%', '70%'],
      data: [
        { name: '及格', value: passCount, itemStyle: { color: '#0d9488' } },
        { name: '未及格', value: failCount, itemStyle: { color: '#dc2626' } },
        { name: '待阅卷', value: pendingCount, itemStyle: { color: '#ea580c' } },
      ],
    }],
  })
}

function handleResize() {
  barChart?.resize()
  pieChart?.resize()
}

function formatTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 19) : ''
}

async function openGrade(row) {
  gradeStudent.value = row
  const list = await getAnswerDetail(examId.value, row.studentId)
  details.value = list || []
  Object.keys(gradeScores).forEach((key) => delete gradeScores[key])
  // 只回填「已经给过分」的主观题：0 分是有效分数，null 表示还没阅
  details.value.forEach((item) => {
    if (!item.objective && item.score !== null && item.score !== undefined) {
      gradeScores[item.questionId] = item.score
    }
  })
  gradeVisible.value = true
}

async function submitGrade(goNext = false) {
  const items = details.value
      .filter((item) => !item.objective && gradeScores[item.questionId] !== undefined
          && gradeScores[item.questionId] !== null)
      .map((item) => ({ questionId: item.questionId, score: gradeScores[item.questionId] }))
  if (items.length === 0) {
    ElMessage.warning('请至少给一道主观题打分')
    return
  }
  saving.value = true
  try {
    await gradeAnswers(examId.value, gradeStudent.value.studentId, { items })
    const currentStudentId = gradeStudent.value.studentId
    ElMessage.success(goNext ? '已保存，继续批阅下一份' : '阅卷已保存')
    gradeVisible.value = false
    await loadAll()
    if (goNext) {
      const next = rows.value.find((row) => row.pendingCount > 0 && row.studentId !== currentStudentId)
      if (next) {
        await openGrade(next)
      } else {
        ElMessage.info('本场已没有下一份待阅卷')
      }
    }
  } finally {
    saving.value = false
  }
}

async function handleExport() {
  if (!examId.value) return
  await exportExamResults(examId.value, selectedExam.value?.name || '考试')
  ElMessage.success('成绩单已开始下载')
}
</script>

<style scoped>
.result-page {
  padding: 4px;
}
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.cards {
  margin-bottom: 16px;
}
.metric-value {
  font-size: 24px;
  font-weight: 600;
  color: var(--app-ink);
  font-family: var(--app-font-heading);
}
.metric-label {
  margin-top: 6px;
  font-size: 13px;
  color: #909399;
}
.alert {
  margin-bottom: 16px;
}
.charts {
  margin-bottom: 16px;
}
.chart {
  height: 280px;
}
.pending {
  color: #e6a23c;
  font-weight: 600;
}
.muted {
  color: #a1b6b3;
}
.dialog-tip {
  margin-top: 10px;
  font-size: 12px;
  color: #909399;
}
</style>
