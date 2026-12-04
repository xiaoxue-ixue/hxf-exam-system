<template>
  <div>
    <!-- 搜索栏 -->
    <el-card class="search-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="试卷名称">
          <el-input v-model="query.keyword" placeholder="搜索试卷名称" clearable style="width: 220px"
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
        <el-button type="primary" @click="openDialog()">新增试卷</el-button>
      </div>
      <el-table :data="list" v-loading="loading" border>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="name" label="试卷名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="questionCount" label="题目数" width="80" />
        <el-table-column prop="totalScore" label="总分" width="80" />
        <el-table-column prop="duration" label="时长(分)" width="90" />
        <el-table-column prop="creatorName" label="创建人" width="90" />
        <el-table-column label="操作" width="190">
          <template #default="{ row }">
            <el-button size="small" @click="handlePreview(row)">预览</el-button>
            <el-button size="small" @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="query.pageNum"
                     v-model:page-size="query.pageSize" :total="total" :page-sizes="[10, 20, 50]"
                     layout="total, sizes, prev, pager, next" @change="loadData" />
    </el-card>

    <!-- 新增/编辑试卷对话框 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑试卷' : '新增试卷'" width="860px" top="5vh">
      <el-form :model="form" label-width="80px">
        <el-form-item label="试卷名称">
          <el-input v-model="form.name" maxlength="100" show-word-limit placeholder="请输入试卷名称"
                    style="width: 300px" />
        </el-form-item>
        <el-form-item label="考试时长">
          <el-input-number v-model="form.duration" :min="1" :max="240" /> 分钟
        </el-form-item>
      </el-form>
      <div class="question-toolbar">
        <el-button type="primary" @click="openPickDialog">手动选题</el-button>
        <el-button type="success" @click="openRandomDialog">随机组卷</el-button>
        <span class="question-summary">共 {{ form.questions.length }} 题，总分 {{ totalScore }} 分</span>
      </div>
      <el-table :data="form.questions" border max-height="360">
        <el-table-column label="序号" width="60">
          <template #default="{ $index }">{{ $index + 1 }}</template>
        </el-table-column>
        <el-table-column label="题型" width="90">
          <template #default="{ row }">
            <el-tag :type="typeTagMap[row.type]" size="small">{{ row.typeName || typeNameMap[row.type] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="题干" min-width="260" show-overflow-tooltip>
          <template #default="{ row }">{{ row.stem }}</template>
        </el-table-column>
        <el-table-column label="分值" width="120">
          <template #default="{ row }">
            <el-input-number v-model="row.score" :min="1" :max="100" size="small" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150">
          <template #default="{ $index }">
            <el-button size="small" :disabled="$index === 0" @click="moveQuestion($index, -1)">上移</el-button>
            <el-button size="small" :disabled="$index === form.questions.length - 1"
                       @click="moveQuestion($index, 1)">下移</el-button>
            <el-button size="small" type="danger" @click="form.questions.splice($index, 1)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">确定</el-button>
      </template>
    </el-dialog>

    <!-- 手动选题对话框 -->
    <el-dialog v-model="pickVisible" title="从题库选题" width="760px" top="5vh">
      <el-form :inline="true" :model="pickQuery">
        <el-form-item label="题型">
          <el-select v-model="pickQuery.type" clearable placeholder="全部" style="width: 110px">
            <el-option v-for="t in typeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度">
          <el-select v-model="pickQuery.difficulty" clearable placeholder="全部" style="width: 110px">
            <el-option v-for="d in difficultyOptions" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="pickQuery.keyword" placeholder="搜索题干" clearable style="width: 180px"
                    @keyup.enter="handlePickSearch" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handlePickSearch">搜索</el-button>
        </el-form-item>
      </el-form>
      <el-form inline>
        <el-form-item label="每题分值">
          <el-input-number v-model="pickScore" :min="1" :max="100" />
        </el-form-item>
      </el-form>
      <el-table ref="pickTableRef" :data="pickList" row-key="id" border max-height="320"
                @selection-change="onPickSelectionChange">
        <el-table-column type="selection" reserve-selection width="50" />
        <el-table-column label="题型" width="90">
          <template #default="{ row }">
            <el-tag :type="typeTagMap[row.type]" size="small">{{ row.typeName || typeNameMap[row.type] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="题干" min-width="300" show-overflow-tooltip>
          <template #default="{ row }">{{ row.stem }}</template>
        </el-table-column>
        <el-table-column label="难度" width="80">
          <template #default="{ row }">{{ difficultyMap[row.difficulty] }}</template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="pickQuery.pageNum"
                     v-model:page-size="pickQuery.pageSize" :total="pickTotal" :page-sizes="[10, 20, 50]"
                     layout="total, sizes, prev, pager, next" @change="loadPickData" />
      <template #footer>
        <el-button @click="pickVisible = false">取消</el-button>
        <el-button type="primary" @click="handlePickConfirm">确定添加（已选 {{ pickSelection.length }} 道）</el-button>
      </template>
    </el-dialog>

    <!-- 随机组卷对话框 -->
    <el-dialog v-model="randomVisible" title="随机组卷" width="720px" top="5vh">
      <el-form inline>
        <el-form-item label="限定分类">
          <el-select v-model="randomCategoryId" clearable placeholder="全部分类" style="width: 160px">
            <el-option v-for="c in flatCategories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="限定难度">
          <el-select v-model="randomDifficulty" clearable placeholder="全部难度" style="width: 130px">
            <el-option v-for="d in difficultyOptions" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
      </el-form>
      <div v-for="(rule, idx) in randomRules" :key="idx" class="rule-row">
        <el-select v-model="rule.type" style="width: 120px">
          <el-option v-for="t in typeOptions" :key="t.value" :label="t.label" :value="t.value" />
        </el-select>
        <el-input-number v-model="rule.count" :min="1" :max="100" /> 道
        <el-input-number v-model="rule.score" :min="1" :max="100" /> 分/题
        <el-button type="danger" size="small" @click="randomRules.splice(idx, 1)">删除</el-button>
      </div>
      <el-button size="small" @click="randomRules.push({ type: 'SINGLE', count: 5, score: 5 })">+ 添加规则</el-button>
      <div style="margin-top: 16px">
        <el-button type="primary" @click="handleGenerateRandom">生成题目</el-button>
      </div>
      <el-table v-if="randomPreview.length" :data="randomPreview" border max-height="300" style="margin-top: 12px">
        <el-table-column label="序号" width="60">
          <template #default="{ $index }">{{ $index + 1 }}</template>
        </el-table-column>
        <el-table-column label="题型" width="90">
          <template #default="{ row }">
            <el-tag :type="typeTagMap[row.type]" size="small">{{ row.typeName || typeNameMap[row.type] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="题干" min-width="300" show-overflow-tooltip>
          <template #default="{ row }">{{ row.stem }}</template>
        </el-table-column>
        <el-table-column prop="score" label="分值" width="70" />
      </el-table>
      <template #footer>
        <el-button @click="randomVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!randomPreview.length" @click="handleRandomConfirm">确定加入</el-button>
      </template>
    </el-dialog>

    <!-- 试卷预览对话框 -->
    <el-dialog v-model="previewVisible" title="试卷预览" width="760px" top="5vh">
      <template v-if="previewData">
        <el-descriptions :column="3" border>
          <el-descriptions-item label="试卷名称">{{ previewData.name }}</el-descriptions-item>
          <el-descriptions-item label="时长">{{ previewData.duration }} 分钟</el-descriptions-item>
          <el-descriptions-item label="总分">{{ previewData.totalScore }} 分</el-descriptions-item>
        </el-descriptions>
        <el-table :data="previewData.questions" border style="margin-top: 12px">
          <el-table-column label="序号" width="60">
            <template #default="{ $index }">{{ $index + 1 }}</template>
          </el-table-column>
          <el-table-column label="题型" width="90">
            <template #default="{ row }">
              <el-tag :type="typeTagMap[row.type]" size="small">{{ row.typeName || typeNameMap[row.type] }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="题干" min-width="280" show-overflow-tooltip>
            <template #default="{ row }">{{ row.stem }}</template>
          </el-table-column>
          <el-table-column prop="score" label="分值" width="70" />
          <el-table-column label="难度" width="80">
            <template #default="{ row }">{{ difficultyMap[row.difficulty] }}</template>
          </el-table-column>
        </el-table>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageQuestions, listCategoryTree } from '../../api/question'
import {
  pagePapers, getPaperDetail, addPaper, updatePaper, deletePaper, randomPaper,
} from '../../api/paper'

// 题型：后端以整数存储/返回
const typeNameMap = { 1: '单选题', 2: '多选题', 3: '判断题', 4: '填空题', 5: '简答题' }
const typeTagMap = { 1: 'primary', 2: 'warning', 3: 'success', 4: 'danger', 5: 'info' }
const typeOptions = [
  { label: '单选题', value: 'SINGLE' }, { label: '多选题', value: 'MULTI' }, { label: '判断题', value: 'JUDGE' },
  { label: '填空题', value: 'FILL' }, { label: '简答题', value: 'SHORT' },
]
const difficultyMap = { 1: '简单', 2: '中等', 3: '困难' }
const difficultyOptions = [
  { label: '简单', value: 1 }, { label: '中等', value: 2 }, { label: '困难', value: 3 },
]

// 列表
const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, keyword: null })

// 新增/编辑
const dialogVisible = ref(false)
const form = reactive({ id: null, name: '', duration: 60, questions: [] })
const totalScore = computed(() => form.questions.reduce((sum, q) => sum + (q.score || 0), 0))

// 手动选题
const pickVisible = ref(false)
const pickQuery = reactive({ pageNum: 1, pageSize: 10, type: null, difficulty: null, keyword: null })
const pickList = ref([])
const pickTotal = ref(0)
const pickSelection = ref([])
const pickScore = ref(5)
const pickTableRef = ref(null)

// 随机组卷
const randomVisible = ref(false)
const randomRules = ref([{ type: 'SINGLE', count: 10, score: 2 }])
const randomCategoryId = ref(null)
const randomDifficulty = ref(null)
const randomPreview = ref([])
const flatCategories = ref([])

// 预览
const previewVisible = ref(false)
const previewData = ref(null)

async function loadData() {
  loading.value = true
  try {
    const data = await pagePapers(query)
    list.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  const tree = await listCategoryTree()
  flatCategories.value = flatten(tree)
}

function flatten(nodes) {
  const result = []
  for (const node of nodes) {
    result.push({ id: node.id, name: node.name })
    if (node.children?.length) result.push(...flatten(node.children))
  }
  return result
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

// ===== 新增/编辑 =====
async function openDialog(row) {
  if (row) {
    const detail = await getPaperDetail(row.id)
    form.id = detail.id
    form.name = detail.name
    form.duration = detail.duration
    // 只留界面用得着的 5 个字段，划清"表单"与"接口返回"的边界
    form.questions = (detail.questions || []).map(q => ({
      questionId: q.questionId,
      stem: q.stem,
      type: q.type,
      typeName: q.typeName,
      score: q.score,
    }))
  } else {
    form.id = null
    form.name = ''
    form.duration = 60
    form.questions = []
  }
  dialogVisible.value = true
}

function moveQuestion(index, offset) {
  const target = index + offset
  if (target < 0 || target >= form.questions.length) return
  const arr = form.questions
  const tmp = arr[index]
  arr[index] = arr[target]
  arr[target] = tmp
}

async function handleSave() {
  if (!form.name) {
    ElMessage.warning('请输入试卷名称')
    return
  }
  if (!form.questions.length) {
    ElMessage.warning('试卷至少需要一道题')
    return
  }
  // 只提交 questionId / score / seq，顺序用数组下标生成
  const data = {
    id: form.id,
    name: form.name,
    duration: form.duration,
    questions: form.questions.map((q, i) => ({ questionId: q.questionId, score: q.score, seq: i + 1 })),
  }
  if (form.id) {
    await updatePaper(data)
    ElMessage.success('修改成功')
  } else {
    await addPaper(data)
    ElMessage.success('新增成功')
  }
  dialogVisible.value = false
  loadData()
}

// ===== 手动选题 =====
function openPickDialog() {
  pickSelection.value = []
  pickScore.value = 5
  Object.assign(pickQuery, { pageNum: 1, pageSize: 10, type: null, difficulty: null, keyword: null })
  pickVisible.value = true
  loadPickData()
  // 清空上一次的勾选（第一次打开时组件还没渲染，用 ?. 兜住）
  pickTableRef.value?.clearSelection()
}

async function loadPickData() {
  const data = await pageQuestions(pickQuery)
  pickList.value = data.records
  pickTotal.value = data.total
}

function handlePickSearch() {
  pickQuery.pageNum = 1
  loadPickData()
}

function onPickSelectionChange(rows) {
  pickSelection.value = rows
}

function handlePickConfirm() {
  if (!pickSelection.value.length) {
    ElMessage.warning('请先勾选题目')
    return
  }
  const existing = new Set(form.questions.map(q => q.questionId))
  let added = 0
  for (const row of pickSelection.value) {
    if (existing.has(row.id)) continue
    form.questions.push({
      questionId: row.id,
      stem: row.stem,
      type: row.type,
      typeName: row.typeName || typeNameMap[row.type],
      score: pickScore.value,
    })
    existing.add(row.id)
    added++
  }
  pickVisible.value = false
  ElMessage.success(`已添加 ${added} 道题`)
}

// ===== 随机组卷 =====
function openRandomDialog() {
  randomRules.value = [{ type: 'SINGLE', count: 10, score: 2 }]
  randomCategoryId.value = null
  randomDifficulty.value = null
  // 每次打开都清掉上一次的抽题结果
  randomPreview.value = []
  randomVisible.value = true
}

async function handleGenerateRandom() {
  const rules = randomRules.value.filter(r => r.type && r.count > 0)
  if (!rules.length) {
    ElMessage.warning('请至少设置一条有效规则')
    return
  }
  const data = {
    rules,
    categoryId: randomCategoryId.value,
    difficulty: randomDifficulty.value,
  }
  randomPreview.value = await randomPaper(data)
  ElMessage.success(`共生成 ${randomPreview.value.length} 道题`)
}

function handleRandomConfirm() {
  const existing = new Set(form.questions.map(q => q.questionId))
  let added = 0
  for (const q of randomPreview.value) {
    if (existing.has(q.questionId)) continue
    form.questions.push({
      questionId: q.questionId,
      stem: q.stem,
      type: q.type,
      typeName: q.typeName,
      score: q.score,
    })
    existing.add(q.questionId)
    added++
  }
  randomVisible.value = false
  ElMessage.success(`已加入 ${added} 道题`)
}

// ===== 预览与删除 =====
async function handlePreview(row) {
  previewData.value = await getPaperDetail(row.id)
  previewVisible.value = true
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除试卷「${row.name}」吗？`, '提示', { type: 'warning' })
  await deletePaper(row.id)
  ElMessage.success('删除成功')
  loadData()
}

onMounted(() => {
  loadData()
  loadCategories()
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

.question-toolbar {
  margin: 12px 0;
}

.question-summary {
  margin-left: 16px;
  color: #666;
  font-size: 14px;
}

.rule-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
</style>
