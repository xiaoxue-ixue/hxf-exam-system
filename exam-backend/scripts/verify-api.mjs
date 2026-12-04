/**
 * 接口自检脚本
 * 用途：Apifox 调不通时，先用它判断「是客户端配置问题，还是服务端问题」
 *
 * 覆盖：
 *   - 第 4 周 用户管理基础用例
 *   - 第 11 周 学生在线答题 U1~U12（/exam/my、POST /exam/{id}/start）
 *   - 第 13 周 成绩列表 / 逐题明细 / 统计 / 导出 / 阅卷负向用例
 *
 * 运行：node exam-backend01/scripts/verify-api.mjs
 * 前提：
 *   1. 后端已在 http://localhost:8080 启动；
 *   2. 已执行过第 11 周种子数据：
 *      mysql -uroot -p --default-character-set=utf8mb4 hxf_exam < exam-backend01/sql/seed-week11.sql
 *
 * 说明：脚本不写业务表；唯一可能的写入是首次登录时把明文密码自动升级为 BCrypt
 *       （seed-week11.sql 每次执行都会把 student1 密码还原为明文 123456）。
 *       第 13 周会以 student1 身份交一份空卷（生成「待阅卷」成绩），用于验证阅卷负向用例；
 *       重跑前请重新执行 seed-week11.sql，否则 [7] 的「未参加」基线断言会失败。
 */

const BASE = process.env.API_BASE || 'http://localhost:8080'

let pass = 0
let fail = 0

function check(name, ok, detail) {
  if (ok) {
    pass++
    console.log(`  [PASS] ${name}${detail ? ' -> ' + detail : ''}`)
  } else {
    fail++
    console.log(`  [FAIL] ${name}${detail ? ' -> ' + detail : ''}`)
  }
}

async function main() {
  console.log(`目标后端: ${BASE}\n`)

  // 0. 探活
  console.log('[0] 探活')
  try {
    const r = await fetch(`${BASE}/hello`)
    check('/hello 可访问', r.status === 200, `HTTP ${r.status}`)
  } catch (e) {
    console.log(`  [FAIL] 后端连不上：${e.message}`)
    console.log('  => 后端没启动，或端口不是 8080')
    process.exit(1)
  }

  // 1. 登录
  console.log('\n[1] 登录 POST /auth/login')
  const lr = await fetch(`${BASE}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: 'admin', password: '123456' }),
  })
  const lj = await lr.json()
  check('HTTP 200', lr.status === 200, `HTTP ${lr.status}`)
  check('biz code == 200', lj.code === 200, `code=${lj.code}`)
  const token = lj?.data?.token
  check('返回 data.token', !!token, token ? `长度 ${token.length}` : '缺失')
  if (!token) {
    console.log('\n登录失败，后续接口无法测试。请确认 admin 密码为 123456')
    process.exit(1)
  }
  console.log(`  token 前 30 位: ${token.slice(0, 30)}...`)
  const auth = { Authorization: `Bearer ${token}` }

  // 2. 鉴权对照实验（这是 Apifox 失败最可能的原因）
  console.log('\n[2] 鉴权对照')
  const noAuth = await fetch(`${BASE}/user/page?pageNum=1&pageSize=10`)
  const noAuthBody = await noAuth.text()
  check(
    '不带 token 应被拒绝',
    noAuth.status === 401 || noAuth.status === 403,
    `HTTP ${noAuth.status}，响应体长度 ${noAuthBody.length}`
  )
  if (noAuth.status === 403 && noAuthBody.length === 0) {
    console.log('  => 这就是 Apifox 里「接口失败、返回空白」的原因：缺 Authorization 头')
  }

  const badAuth = await fetch(`${BASE}/user/page?pageNum=1&pageSize=10`, {
    headers: { Authorization: 'Bearer abc.def.ghi' },
  })
  check('错误 token 应被拒绝', badAuth.status === 401 || badAuth.status === 403, `HTTP ${badAuth.status}`)

  // 3. U1 分页
  console.log('\n[3] U1 分页查询 GET /user/page')
  const p1 = await (await fetch(`${BASE}/user/page?pageNum=1&pageSize=10`, { headers: auth })).json()
  check('code == 200', p1.code === 200, `code=${p1.code}`)
  console.log(`  total=${p1.data.total} pages=${p1.data.pages} records=${p1.data.records.length}`)

  const p2 = await (await fetch(`${BASE}/user/page?pageNum=1&pageSize=2`, { headers: auth })).json()
  check('pageSize=2 生效', p2.data.records.length === 2, `records=${p2.data.records.length}`)
  check('total 不随 pageSize 变', p2.data.total === p1.data.total, `total=${p2.data.total}`)
  check('pages 计算正确', p2.data.pages === Math.ceil(p2.data.total / 2), `pages=${p2.data.pages}`)

  // 4. U2 条件搜索
  console.log('\n[4] U2 条件搜索 GET /user/page?username=teach')
  const s = await (await fetch(`${BASE}/user/page?pageNum=1&pageSize=10&username=teach`, { headers: auth })).json()
  const names = s.data.records.map((u) => u.username)
  check('按用户名模糊匹配', names.length > 0 && names.every((n) => n.includes('teach')), JSON.stringify(names))

  // 5. 角色列表
  console.log('\n[5] 角色列表 GET /user/roles')
  const ro = await (await fetch(`${BASE}/user/roles`, { headers: auth })).json()
  check('返回 3 个角色', ro.data.length === 3, JSON.stringify(ro.data.map((x) => x.roleCode)))

  // 5.5 基线清单（做增删改用例前先抄一份）
  console.log('\n[5.5] 基线用户清单（跑增删改用例前先抄下来，方便事后核对）')
  const all = await (await fetch(`${BASE}/user/page?pageNum=1&pageSize=100`, { headers: auth })).json()
  for (const u of all.data.records) {
    console.log(
      `  id=${u.id}  username=${u.username}  realName=${u.realName}  status=${u.status}  role=${u.roleCode || '(无关联)'}`
    )
  }
  console.log(`  合计 ${all.data.total} 条`)
  const maxId = all.data.records.length ? Math.max(...all.data.records.map((u) => u.id)) : 0
  console.log(`  当前最大 id = ${maxId}`)
  console.log(`  注意：新增用户后返回的 data 是 null，拿不到 id；请去列表第一行看实际主键，不要假设就是 ${maxId + 1}`)

  // 6. 数据体检
  console.log('\n[6] 数据体检（常见视觉异常）')
  const nulls = p1.data.records.filter((u) => !u.roleCode).map((u) => u.username)
  if (nulls.length) {
    console.log(`  注意：以下用户没有角色关联，前端「角色」列会显示空白：${nulls.join(', ')}`)
    console.log('  原因：sys_user_role 表里没有这些 user_id 的记录，不是代码 bug')
  } else {
    console.log('  所有用户都有角色关联')
  }

  // ==========================================================
  // 7. 第 11 周学生在线答题：U1~U12
  //    前置：已执行 sql/seed-week11.sql
  // ==========================================================
  console.log('\n[7] 第 11 周 U1~U12（GET /exam/my 与 POST /exam/{id}/start）')

  async function getJson(path, headers = {}) {
    const r = await fetch(`${BASE}${path}`, { headers })
    const text = await r.text()
    let body = null
    try {
      body = JSON.parse(text)
    } catch (e) {
      body = null
    }
    return { status: r.status, body, text }
  }

  // 开考是写操作，第 12 周起用 POST；这里补一个 POST 版请求器
  async function postJson(path, headers = {}) {
    const r = await fetch(`${BASE}${path}`, { method: 'POST', headers })
    const text = await r.text()
    let body = null
    try {
      body = JSON.parse(text)
    } catch (e) {
      body = null
    }
    return { status: r.status, body, text }
  }

  async function loginAs(username, password) {
    const r = await fetch(`${BASE}/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username, password }),
    })
    return r.json()
  }

  // 7.0 student1 登录
  const sl = await loginAs('student1', '123456')
  const studentToken = sl?.data?.token
  const studentAuth = studentToken ? { Authorization: `Bearer ${studentToken}` } : null
  check('student1 登录', !!studentToken, `code=${sl?.code} role=${sl?.data?.role || '-'}`)
  if (!studentAuth) {
    console.log('  => 请先执行种子数据：')
    console.log('     mysql -uroot -p --default-character-set=utf8mb4 hxf_exam < exam-backend01/sql/seed-week11.sql')
  }

  if (studentAuth) {
    // U1 列表内容：只返回分配给我的 3 场已发布考试
    const myResp = await getJson('/exam/my', studentAuth)
    const mine = Array.isArray(myResp.body?.data) ? myResp.body.data : null
    check('U1 /exam/my 返回 200', myResp.body?.code === 200, `code=${myResp.body?.code}`)
    check('U1 返回 3 场考试', !!mine && mine.length === 3, `实际 ${mine ? mine.length : 'null'} 条`)

    const myNames = (mine || []).map((x) => x.name)
    check('U1 未发布考试不可见', !myNames.some((n) => n.includes('未发布')), myNames.join(' | '))
    check('U1 未分配考试不可见', !myNames.some((n) => n.includes('未分配')), '')
    const sortedOk = (mine || []).every(
      (x, i) => i === 0 || new Date(mine[i - 1].startTime) <= new Date(x.startTime)
    )
    check('R2 按开始时间升序', sortedOk, (mine || []).map((x) => x.startTime).join(' < '))

    // U2 状态名：前端不计算，直接信任后端
    const statusList = (mine || []).map((x) => x.statusName)
    const statusOk = (mine || []).every((x) => {
      const now = Date.now()
      const start = new Date(x.startTime).getTime()
      const end = new Date(x.endTime).getTime()
      const expected = now < start
        ? '未参加未开始'
        : now > end
          ? (x.submitted ? '已参加已结束' : '未参加已结束')
          : (x.submitted ? '已参加正在进行' : '未参加正在进行')
      return x.statusName === expected
    })
    check('U2 状态名与起止时间一致', statusOk, statusList.join(' | '))
    check(
      'U2 覆盖 待考/进行中/已结束',
      ['未参加未开始', '未参加正在进行', '未参加已结束'].every((s) => statusList.includes(s)),
      statusList.join(' | ')
    )

    // U3 可进入判断
    const enterable = (mine || []).filter((x) => x.canEnter)
    check(
      'U3 只有进行中的考试可进入',
      enterable.length === 1 && enterable[0].statusName === '未参加正在进行',
      `可进入 ${enterable.length} 场`
    )
    const blocked = (mine || []).filter((x) => !x.canEnter)
    check(
      'U3 不可进入均返回 enterHint（含开始/结束）',
      blocked.length === 2 && blocked.every((x) => typeof x.enterHint === 'string' && /开始|结束|未参加/.test(x.enterHint)),
      blocked.map((x) => `${x.statusName}:${x.enterHint}`).join(' | ')
    )

    // U4 试卷基本信息
    const ongoing = (mine || []).find((x) => x.statusName === '未参加正在进行')
    check('U4 列表中找到进行中考试', !!ongoing, ongoing ? `id=${ongoing.id}` : '未找到')
    let paper = null
    if (ongoing) {
      const pr = await postJson(`/exam/${ongoing.id}/start`, studentAuth)
      paper = pr.body?.data
      check('U4 /start 返回 200', pr.body?.code === 200, `code=${pr.body?.code} msg=${pr.body?.message || ''}`)
      check(
        'U4 考试信息与列表一致',
        !!paper && paper.examId === ongoing.id && paper.examName === ongoing.name,
        paper ? `examId=${paper.examId}` : 'data=null'
      )
      check(
        'U4 题数/分值/时长一致',
        !!paper && paper.questionCount === 6 && paper.questions?.length === 6 &&
          paper.totalScore === 40 && paper.passScore === 24 && paper.duration === 60,
        paper ? `${paper.questionCount} 题 / ${paper.totalScore} 分 / ${paper.duration} 分钟` : ''
      )
      check('U4 remainingSeconds > 0', !!paper && paper.remainingSeconds > 0, `${paper?.remainingSeconds}s`)
      const drift = paper ? Math.abs(paper.remainingSeconds - (new Date(paper.endTime).getTime() - Date.now()) / 1000) : 999
      check('U4 剩余秒数与 endTime 吻合', drift < 180, `偏差 ${Math.round(drift)}s`)

      // U5 题目脱敏：每道题只能有 6 个字段
      const keys = Object.keys(paper?.questions?.[0] || {}).sort().join(',')
      const noAnswer = (paper?.questions || []).every((q) => q.answer === undefined && q.analysis === undefined)
      check(
        'U5 题目字段白名单（无 answer/analysis）',
        keys === 'options,questionId,score,seq,stem,type' && noAnswer,
        keys
      )

      // U6 五种题型结构
      const types = [...new Set((paper?.questions || []).map((q) => q.type))].sort((a, b) => a - b)
      check('U6 覆盖 5 种题型', [1, 2, 3, 4, 5].every((t) => types.includes(t)), `types=${types.join(',')}`)
      const choiceOk = (paper?.questions || [])
        .filter((q) => q.type === 1 || q.type === 2)
        .every((q) => {
          try {
            const arr = JSON.parse(q.options)
            return Array.isArray(arr) && arr.length > 0 && !!arr[0].label && !!arr[0].text
          } catch (e) {
            return false
          }
        })
      check('U6 选择题 options 是可解析的 JSON 数组', choiceOk, '')
      const judge = (paper?.questions || []).find((q) => q.type === 3)
      check('U6 判断题 options 为 null', !!judge && judge.options === null, judge ? String(judge.options) : '无判断题')
      check(
        'U6 seq 从 1 连续到 6',
        (paper?.questions || []).map((q) => q.seq).join(',') === '1,2,3,4,5,6',
        (paper?.questions || []).map((q) => q.seq).join(',')
      )
    }

    // U7 待考硬拦截
    const future = (mine || []).find((x) => x.statusName === '未参加未开始')
    if (future) {
      const r = await postJson(`/exam/${future.id}/start`, studentAuth)
      check(
        'U7 待考 → 500 考试尚未开始',
        r.body?.code === 500 && r.body?.message === '考试尚未开始',
        `code=${r.body?.code} msg=${r.body?.message}`
      )
    } else {
      check('U7 待考 → 500 考试尚未开始', false, '列表中没有待考考试')
    }

    // U8 已结束硬拦截
    const past = (mine || []).find((x) => x.statusName === '未参加已结束')
    if (past) {
      const r = await postJson(`/exam/${past.id}/start`, studentAuth)
      check(
        'U8 已结束 → 500 考试已结束',
        r.body?.code === 500 && r.body?.message === '考试已结束',
        `code=${r.body?.code} msg=${r.body?.message}`
      )
    } else {
      check('U8 已结束 → 500 考试已结束', false, '列表中没有已结束考试')
    }

    // U9 / U10 需要拿「未发布」「未分配」的 id，走教师端分页查
    const adminPage = await getJson('/exam/page?pageNum=1&pageSize=100', auth)
    const examRows = adminPage.body?.data?.records || []
    const unpublished = examRows.find((e) => e.name === 'Java 基础月考（未发布）')
    const unassigned = examRows.find((e) => e.name === 'Java 基础月考（未分配）')
    check('U9 教师端能查到未发布考试', !!unpublished, unpublished ? `id=${unpublished.id}` : '未找到')
    check('U10 教师端能查到未分配考试', !!unassigned, unassigned ? `id=${unassigned.id}` : '未找到')

    if (unpublished) {
      const r = await postJson(`/exam/${unpublished.id}/start`, studentAuth)
      check(
        'U9 未发布 → 500 考试尚未发布',
        r.body?.code === 500 && r.body?.message === '考试尚未发布',
        `code=${r.body?.code} msg=${r.body?.message}`
      )
    }
    if (unassigned) {
      const r = await postJson(`/exam/${unassigned.id}/start`, studentAuth)
      check(
        'U10 未分配 → 500 你没有被分配到这场考试',
        r.body?.code === 500 && r.body?.message === '你没有被分配到这场考试',
        `code=${r.body?.code} msg=${r.body?.message}`
      )
    }

    // U11 角色级 vs 数据级：admin 调 /exam/my 不报错，只是没有数据
    const adminMy = await getJson('/exam/my', auth)
    check(
      'U11 admin /exam/my 返回空数组（不报错）',
      adminMy.body?.code === 200 && Array.isArray(adminMy.body?.data) && adminMy.body.data.length === 0,
      `code=${adminMy.body?.code} data=${JSON.stringify(adminMy.body?.data)}`
    )

    // U12 未登录在过滤前就被拦截
    const noTokenMy = await fetch(`${BASE}/exam/my`)
    check('U12 未登录 /exam/my 返回 401/403', noTokenMy.status === 401 || noTokenMy.status === 403, `HTTP ${noTokenMy.status}`)
    const noTokenPaper = await fetch(`${BASE}/exam/${ongoing?.id || 1}/start`, { method: 'POST' })
    check(
      'U12 未登录 /exam/{id}/start 返回 401/403',
      noTokenPaper.status === 401 || noTokenPaper.status === 403,
      `HTTP ${noTokenPaper.status}`
    )
  }

  // ==========================================================
  // 8. 第 13 周：成绩列表 / 逐题明细 / 统计 / 导出 / 阅卷负向
  //    只读为主；阅卷用例只发必然失败的请求，不改库
  // ==========================================================
  console.log('\n[8] 第 13 周 成绩统计与导出')

  async function putJson(path, headers = {}, payload = null) {
    const init = { method: 'PUT', headers: { ...headers } }
    if (payload !== null) {
      init.headers['Content-Type'] = 'application/json'
      init.body = JSON.stringify(payload)
    }
    const r = await fetch(`${BASE}${path}`, init)
    const text = await r.text()
    let body = null
    try {
      body = JSON.parse(text)
    } catch (e) {
      body = null
    }
    return { status: r.status, body, text }
  }

  // 8.0 teacher01 补了 TEACHER 角色后应能登录
  const teacherLogin = await loginAs('teacher01', '123456')
  check(
    'teacher01 可登录（已补 TEACHER 角色）',
    teacherLogin.code === 200 && !!teacherLogin.data?.token,
    `code=${teacherLogin.code} msg=${teacherLogin.message}`
  )
  const teacherAuth = teacherLogin.data?.token
    ? { Authorization: `Bearer ${teacherLogin.data.token}` }
    : auth

  // 8.1 用 student1 交一份空卷，制造「待阅卷」数据
  //     放在 [7] 之后执行，不影响 [7] 对「未参加/可进入」的基线断言
  if (studentAuth) {
    const myExams = (await getJson('/exam/my', studentAuth)).body?.data || []
    const ongoingExam = myExams.find((x) => x.statusName === '未参加正在进行' && x.canEnter)
    if (ongoingExam) {
      const started = await postJson(`/exam/${ongoingExam.id}/start`, studentAuth)
      const submitRes = await fetch(`${BASE}/exam/${ongoingExam.id}/submit`, {
        method: 'POST',
        headers: { ...studentAuth, 'Content-Type': 'application/json' },
        body: JSON.stringify({ answers: [] }),
      })
      const submitBody = await submitRes.json().catch(() => null)
      check(
        'U4 交卷生成待阅卷成绩',
        started.body?.code === 200 && submitBody?.code === 200,
        `start=${started.body?.code} submit=${submitBody?.code} msg=${submitBody?.message || ''}`
      )
    } else {
      console.log('  [SKIP] 没有可进入的进行中考试，跳过交卷')
    }
  }

  // 8.2 找一场有成绩的考试；没有就退回任意一场只校验结构
  const examPage = await getJson('/exam/page?pageNum=1&pageSize=100', teacherAuth)
  const examList = examPage.body?.data?.records || []
  let targetExam = null
  let targetResults = []
  for (const exam of examList) {
    const r = await getJson(`/exam/${exam.id}/results`, teacherAuth)
    if (r.body?.code === 200 && Array.isArray(r.body.data) && r.body.data.length > 0) {
      targetExam = exam
      targetResults = r.body.data
      break
    }
  }
  if (!targetExam && examList.length > 0) {
    targetExam = examList[0]
    targetResults = (await getJson(`/exam/${targetExam.id}/results`, teacherAuth)).body?.data || []
  }
  check(
    'U1 成绩列表接口可用',
    !!targetExam,
    targetExam ? `exam=${targetExam.id} ${targetExam.name} 成绩 ${targetResults.length} 条` : '没有考试'
  )

  if (targetExam) {
    const sorted = targetResults.every(
      (r, i) => i === 0 || (targetResults[i - 1].totalScore ?? 0) >= (r.totalScore ?? 0)
    )
    check('U1 成绩按总分降序', sorted, targetResults.map((r) => `${r.studentId}:${r.totalScore}`).join(','))
    check(
      'U1 每行含待阅题数与状态',
      targetResults.every((r) => r.pendingCount !== undefined && !!r.statusName),
      JSON.stringify(targetResults.slice(0, 2))
    )

    const triStateOk = targetResults.every((r) =>
      r.status === 1 ? typeof r.isPass === 'boolean' : r.isPass === null
    )
    check(
      'U2 待阅卷 isPass 为 null、已完成才有布尔值',
      triStateOk,
      JSON.stringify(targetResults.map((r) => `${r.studentId}:${r.status}/${r.isPass}`))
    )

    if (targetResults.length > 0) {
      const sid = targetResults[0].studentId
      const detail = await getJson(`/exam/${targetExam.id}/results/${sid}`, teacherAuth)
      const detailRows = detail.body?.data || []
      check('U3 逐题明细返回题目', detail.body?.code === 200 && detailRows.length > 0, `rows=${detailRows.length}`)
      check(
        'U3 明细含参考答案与 objective 标记',
        detailRows.length > 0 &&
          detailRows.every((x) => x.correctAnswer !== undefined && typeof x.objective === 'boolean'),
        `objective=${detailRows.map((x) => x.objective).join(',')}`
      )
    }

    const st = await getJson(`/exam/${targetExam.id}/statistics`, teacherAuth)
    const statData = st.body?.data
    check('U5 统计接口可用', st.body?.code === 200 && !!statData, `code=${st.body?.code}`)
    if (statData) {
      const keys = ['assignedCount', 'submittedCount', 'pendingCount', 'avgScore', 'maxScore', 'minScore', 'passCount', 'passRate']
      check(
        'U5 含应考/交卷/待阅/平均/最高最低/及格率',
        keys.every((k) => k in statData),
        keys.filter((k) => !(k in statData)).join(',') || '字段齐全'
      )
      check(
        'U5 分数段固定 5 段',
        Array.isArray(statData.segments) && statData.segments.length === 5,
        JSON.stringify((statData.segments || []).map((x) => `${x.label}:${x.count}`))
      )
      check(
        'U5 交卷人数与成绩列表一致',
        statData.submittedCount === targetResults.length,
        `stat=${statData.submittedCount} list=${targetResults.length}`
      )
    }

    const exportRes = await fetch(`${BASE}/exam/${targetExam.id}/results/export`, { headers: teacherAuth })
    const exportBuf = await exportRes.arrayBuffer()
    check(
      'U6 导出返回 xlsx 字节流',
      exportRes.status === 200 &&
        (exportRes.headers.get('content-type') || '').includes('spreadsheet') &&
        exportBuf.byteLength > 0,
      `HTTP ${exportRes.status} bytes=${exportBuf.byteLength}`
    )

    const stuList = (await getJson(`/exam/${targetExam.id}/students`, teacherAuth)).body?.data || []
    const submittedIds = new Set(targetResults.map((r) => r.studentId))
    let missing = stuList.find((x) => !submittedIds.has(x.userId))
    if (!missing) {
      // 该场考生都交卷时，换一个「没有成绩」的学生验证同一段校验
      const fallback = (all.data.records || []).find((u) => u.roleCode === 'STUDENT' && !submittedIds.has(u.id))
      if (fallback) missing = { userId: fallback.id }
    }
    if (missing) {
      const nd = await getJson(`/exam/${targetExam.id}/results/${missing.userId}`, teacherAuth)
      check(
        'U9 未交卷看明细 → 该考生还没有交卷',
        nd.body?.code === 500 && nd.body?.message === '该考生还没有交卷',
        `code=${nd.body?.code} msg=${nd.body?.message}`
      )
      const ng = await putJson(`/exam/${targetExam.id}/results/${missing.userId}/grade`, teacherAuth, {
        items: [{ questionId: 1, score: 0 }],
      })
      check(
        'U9 未交卷阅卷 → 该考生还没有交卷',
        ng.body?.code === 500 && ng.body?.message === '该考生还没有交卷',
        `code=${ng.body?.code} msg=${ng.body?.message}`
      )
    } else {
      console.log('  [SKIP] U9 未交卷用例：该场全部考生都已交卷')
    }

    // U7 / U8：必然失败的阅卷请求，不会改库
    if (targetResults.length > 0) {
      const sid = targetResults[0].studentId
      const detailRows = (await getJson(`/exam/${targetExam.id}/results/${sid}`, teacherAuth)).body?.data || []
      const objective = detailRows.find((x) => x.objective)
      const subjective = detailRows.find((x) => !x.objective)
      if (objective) {
        const r = await putJson(`/exam/${targetExam.id}/results/${sid}/grade`, teacherAuth, {
          items: [{ questionId: objective.questionId, score: 0 }],
        })
        check(
          'U7 给客观题打分被拒',
          r.body?.code === 500 && (r.body?.message || '').includes('客观题'),
          `code=${r.body?.code} msg=${r.body?.message}`
        )
      }
      if (subjective) {
        const r = await putJson(`/exam/${targetExam.id}/results/${sid}/grade`, teacherAuth, {
          items: [{ questionId: subjective.questionId, score: (subjective.maxScore || 0) + 1 }],
        })
        check(
          'U8 给分超过满分被拒',
          r.body?.code === 500 && (r.body?.message || '').includes('之间'),
          `code=${r.body?.code} msg=${r.body?.message}`
        )
      }
      if (!objective && !subjective) {
        console.log('  [SKIP] U7/U8：该考生答卷里没有可用的题目')
      }
    } else {
      console.log('  [SKIP] U7/U8：还没有已交卷的成绩，先交一份卷子再跑本节')
    }
  }

  console.log(`\n===== 结果：${pass} 通过 / ${fail} 失败 =====`)
  process.exit(fail ? 1 : 0)
}

main().catch((e) => {
  console.error('脚本异常：', e)
  process.exit(1)
})