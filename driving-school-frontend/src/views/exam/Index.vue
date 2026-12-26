<!--
  考试管理页面（角色化视角）
  功能说明：
  - 学员（STUDENT）：默认展示"我的预约"（本人考试预约记录 + 成绩），"可约场次"仅展示未来考试，
    支持预约考试；已预约场次显示"已预约"，已通过科目不再显示预约入口
  - 教练（COACH）：默认展示"学员考试安排"（名下学员考试报名记录），可切到"考试场次"为名下学员代报名
  - 管理员/前台（ADMIN/STAFF）：可查看全部考试场次、创建考试安排、为学员代报名
-->
<template>
  <div class="page-container">
    <!-- 主内容卡片 -->
    <el-card shadow="never" class="main-card">
      <template #header>
        <!-- 卡片头部：标题 + 创建考试按钮（仅管理员/前台可见） -->
        <div class="card-header">
          <div class="card-title"><el-icon><EditPen /></el-icon><span>{{ pageTitle }}</span></div>
          <el-button type="primary" @click="showAdd" v-if="['ADMIN','STAFF'].includes(role)"><el-icon><Plus /></el-icon>创建考试</el-button>
        </div>
      </template>

      <!-- 角色化页签：学员查看本人预约记录，教练查看名下学员安排，其余角色查看考试场次 -->
      <el-tabs v-model="activeTab" class="exam-tabs">
        <!-- 学员页签：我的考试预约记录（后端已按当前学员行级过滤） -->
        <el-tab-pane label="我的预约" name="myEnroll" v-if="role === 'STUDENT'">
          <el-table :data="myEnrollData" stripe v-loading="loading" class="data-table">
            <el-table-column label="考试类型" width="110" align="center">
              <template #default="{ row }">
                <el-tag :type="examTypeColor(row.examType)" size="small" effect="light">{{ examTypeText(row.examType) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="examDate" label="考试日期" width="120" />
            <el-table-column prop="examLocation" label="考试地点" min-width="140" />
            <el-table-column label="报名时间" width="170">
              <template #default="{ row }">{{ row.applyTime || '-' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="enrollStatusColor(row.status)" size="small" effect="light">{{ enrollStatusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="score" label="成绩" width="80" align="center">
              <template #default="{ row }">{{ row.score ?? '-' }}</template>
            </el-table-column>
          </el-table>
          <div class="pagination-bar">
            <span class="total-text">共 {{ myEnrollTotal }} 条记录</span>
            <el-pagination v-model:current-page="myEnrollQuery.pageNum" v-model:page-size="myEnrollQuery.pageSize"
              :total="myEnrollTotal" layout="prev, pager, next" @change="fetchMyEnrollments" />
          </div>
        </el-tab-pane>

        <!-- 教练页签：名下学员考试安排（后端已按教练行级过滤） -->
        <el-tab-pane label="学员考试安排" name="coachEnroll" v-if="role === 'COACH'">
          <el-table :data="coachEnrollData" stripe v-loading="loading" class="data-table">
            <el-table-column label="学员" min-width="150">
              <template #default="{ row }">
                <span>{{ row.studentName || row.studentId }}</span>
                <span style="color:var(--text-secondary,#94a3b8);font-size:12px;margin-left:6px">ID:{{ row.studentId }}</span>
              </template>
            </el-table-column>
            <el-table-column label="考试类型" width="110" align="center">
              <template #default="{ row }">
                <el-tag :type="examTypeColor(row.examType)" size="small" effect="light">{{ examTypeText(row.examType) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="examDate" label="考试日期" width="120" />
            <el-table-column prop="examLocation" label="考试地点" min-width="140" />
            <el-table-column label="报名时间" width="170">
              <template #default="{ row }">{{ row.applyTime || '-' }}</template>
            </el-table-column>
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="enrollStatusColor(row.status)" size="small" effect="light">{{ enrollStatusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="score" label="成绩" width="80" align="center">
              <template #default="{ row }">{{ row.score ?? '-' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" size="small" @click="handleEnrollById(row)">代报名</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-bar">
            <span class="total-text">共 {{ coachEnrollTotal }} 条记录</span>
            <el-pagination v-model:current-page="coachEnrollQuery.pageNum" v-model:page-size="coachEnrollQuery.pageSize"
              :total="coachEnrollTotal" layout="prev, pager, next" @change="fetchCoachEnrollments" />
          </div>
        </el-tab-pane>

        <!-- 考试场次页签：学员可预约，教练/前台/管理员可代报名 -->
        <el-tab-pane :label="examTabLabel" name="exams">
          <el-table :data="tableData" stripe v-loading="loading" class="data-table">
            <el-table-column label="考试类型" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="examTypeColor(row.examType)" size="small" effect="light">{{ examTypeText(row.examType) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="examDate" label="考试日期" width="120" />
            <el-table-column prop="examLocation" label="考试地点" min-width="150" />
            <el-table-column prop="maxCandidates" label="最大人数" width="90" align="center" />
            <el-table-column prop="applyType" label="适用车型" width="90" align="center">
              <template #default="{ row }"><el-tag size="small" effect="plain">{{ row.applyType || '-' }}</el-tag></template>
            </el-table-column>
            <el-table-column label="操作" width="130" fixed="right">
              <template #default="{ row }">
                <!-- 学员视角：已通过科目置灰、已预约标记、未预约可预约 -->
                <template v-if="role === 'STUDENT'">
                  <el-button v-if="subjectPassed(row.examType) && !myEnrollExamIds.has(row.id)" link disabled size="small">该科目已合格</el-button>
                  <el-tag v-else-if="myEnrollExamIds.has(row.id)" type="success" size="small" effect="light">已预约</el-tag>
                  <el-button v-else link type="primary" size="small" @click="handleEnroll(row)">预约考试</el-button>
                </template>
                <!-- 教练/前台/管理员：代报名 -->
                <el-button v-else link type="primary" size="small" @click="handleEnroll(row)">代报名</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pagination-bar">
            <span class="total-text">共 {{ total }} 条记录</span>
            <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize"
              :total="total" layout="prev, pager, next" @change="fetchData" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <!-- 创建考试对话框：填写考试类型、日期、最大人数、地点、车型等信息 -->
    <el-dialog v-model="addVisible" title="创建考试" width="500" destroy-on-close>
      <el-form ref="addFormRef" :model="addForm" :rules="addRules" label-width="80px">
        <el-form-item label="考试类型">
          <el-select v-model="addForm.examType" style="width:100%">
            <el-option label="科目一" value="SUBJECT_1" /><el-option label="科目二" value="SUBJECT_2" />
            <el-option label="科目三" value="SUBJECT_3" /><el-option label="科目四" value="SUBJECT_4" />
          </el-select>
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="考试日期"><el-date-picker v-model="addForm.examDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="最大人数"><el-input-number v-model="addForm.maxCandidates" :min="1" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="考试地点"><el-input v-model="addForm.examLocation" placeholder="请输入考试地点" /></el-form-item>
        <el-form-item label="适用车型">
          <el-select v-model="addForm.applyType" style="width:100%"><el-option label="C1" value="C1" /><el-option label="C2" value="C2" /></el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addVisible=false">取消</el-button>
        <el-button type="primary" @click="submitAdd">确认创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useUserStore } from '../../store/user'
import { getExams, createExam, enrollExam, getExamEnrollments } from '../../api'
import { getMenuTitle } from '../../utils/menuTitles'
import { ElMessage, ElMessageBox } from 'element-plus'

// ========== 用户状态与权限 ==========
/** 用户状态存储，用于获取当前用户信息和角色 */
const userStore = useUserStore()
/** 当前登录用户的角色（ADMIN/STAFF/COACH/STUDENT） */
const role = computed(() => userStore.userInfo.role)

/** 页面标题按角色动态解析（教练看到约考报名、学员看到我的考试、管理员/前台看到考试管理） */
const pageTitle = computed(() => getMenuTitle('exams', role.value))

/** 考试场次页签标题按角色区分 */
const examTabLabel = computed(() => role.value === 'STUDENT' ? '可约场次' : (role.value === 'COACH' ? '考试场次' : '考试安排'))

// ========== 角色化视图状态 ==========
/** 当前激活页签：学员默认我的预约、教练默认学员考试安排、其余默认考试场次 */
const activeTab = ref(role.value === 'STUDENT' ? 'myEnroll' : (role.value === 'COACH' ? 'coachEnroll' : 'exams'))

/** 学员本人的考试预约记录列表 */
const myEnrollData = ref([])
/** 学员预约记录总条数 */
const myEnrollTotal = ref(0)
/** 学员预约记录分页查询参数 */
const myEnrollQuery = reactive({ pageNum: 1, pageSize: 20 })

/** 教练名下学员的考试报名记录列表 */
const coachEnrollData = ref([])
/** 报名记录总条数，用于分页 */
const coachEnrollTotal = ref(0)
/** 报名记录分页查询参数 */
const coachEnrollQuery = reactive({ pageNum: 1, pageSize: 10 })

// ========== 列表数据状态 ==========
/** 表格数据加载状态，控制加载动画的显示/隐藏 */
const loading = ref(false)
/** 考试列表数据数组 */
const tableData = ref([])
/** 总记录数，用于分页组件 */
const total = ref(0)
/** 分页查询参数：当前页码和每页条数 */
const query = reactive({ pageNum: 1, pageSize: 20 })

// ========== 创建考试表单状态 ==========
/** 控制创建考试对话框的显示/隐藏 */
const addVisible = ref(false)
/** 创建考试表单引用 */
const addFormRef = ref(null)
/** 创建考试的表单数据：考试类型、日期、地点、最大人数、适用车型 */
const addForm = reactive({ examType: 'SUBJECT_1', examDate: '', examLocation: '', maxCandidates: 50, applyType: 'C1' })
/** 创建考试表单验证规则 */
const addRules = {
  examType: [{ required: true, message: '请选择考试类型', trigger: 'change' }],
  examDate: [{ required: true, message: '请选择考试日期', trigger: 'change' }],
  examLocation: [{ required: true, message: '请输入考试地点', trigger: 'blur' }],
  applyType: [{ required: true, message: '请选择适用车型', trigger: 'change' }]
}

// ========== 工具函数 ==========
/** 学员已预约的考试ID集合（用于可约场次页签标记） */
const myEnrollExamIds = ref(new Set())
/** 学员已合格（status=1）的考试类型集合（已合格科目不再显示预约入口） */
const passedExamTypes = ref(new Set())

/**
 * 判断某场考试是否属于当前学员已合格的科目
 * @param {string} examType - 考试类型代码（SUBJECT_1/...）
 * @returns {boolean} true 表示该科目已合格
 */
const subjectPassed = (examType) => passedExamTypes.value.has(examType)

/**
 * 将考试类型代码转换为中文文本
 * @param {string} t - 考试类型代码（SUBJECT_1/SUBJECT_2/SUBJECT_3/SUBJECT_4）
 * @returns {string} 中文考试类型名称
 */
const examTypeText = (t) => ({ SUBJECT_1: '科目一', SUBJECT_2: '科目二', SUBJECT_3: '科目三', SUBJECT_4: '科目四' }[t] || t)

/**
 * 根据考试类型返回对应的标签颜色类型
 * @param {string} t - 考试类型代码
 * @returns {string} Element Plus 标签颜色类型（primary/success/warning/danger）
 */
const examTypeColor = (t) => ({ SUBJECT_1: 'primary', SUBJECT_2: 'success', SUBJECT_3: 'warning', SUBJECT_4: 'danger' }[t] || 'info')

// ========== 数据请求函数 ==========
/**
 * 获取考试场次列表数据
 * 学员视角后端已自动过滤仅展示未来场次
 */
const fetchData = async () => {
  loading.value = true
  try {
    const res = await getExams(query)
    tableData.value = res.data.records || []
    total.value = Number(res.data.total)
  } catch {} finally { loading.value = false }
}

/**
 * 学员：加载本人考试预约记录
 * 后端已按当前学员做行级过滤，仅返回本人报名记录
 */
const fetchMyEnrollments = async () => {
  loading.value = true
  try {
    const res = await getExamEnrollments(myEnrollQuery)
    myEnrollData.value = res.data.records || []
    myEnrollTotal.value = Number(res.data.total)
    // 汇总裁员视角标记：已预约场次ID + 已合格科目
    myEnrollExamIds.value = new Set((res.data.records || []).map(r => r.examId))
    passedExamTypes.value = new Set((res.data.records || []).filter(r => r.status === 1).map(r => r.examType))
  } catch {} finally { loading.value = false }
}

/**
 * 教练：加载名下学员的考试报名记录
 * 后端已按当前教练名下学员做行级过滤，仅返回该教练学员的考试安排
 */
const fetchCoachEnrollments = async () => {
  loading.value = true
  try {
    const res = await getExamEnrollments(coachEnrollQuery)
    coachEnrollData.value = res.data.records || []
    coachEnrollTotal.value = Number(res.data.total)
  } catch {} finally { loading.value = false }
}

/**
 * 报名状态中文映射（0-待审核 1-已通过 2-未通过）
 * @param {number} s - 报名状态数字
 * @returns {string} 状态中文描述
 */
const enrollStatusText = (s) => ({ 0: '待审核', 1: '已通过', 2: '未通过' }[s] ?? '-' )

/**
 * 报名状态对应的标签颜色
 * @param {number} s - 报名状态数字
 * @returns {string} Element Plus 标签颜色类型
 */
const enrollStatusColor = (s) => ({ 0: 'warning', 1: 'success', 2: 'danger' }[s] || 'info')

/**
 * 打开创建考试对话框
 */
const showAdd = () => {
  addForm.examType = 'SUBJECT_1'
  addForm.examDate = ''
  addForm.examLocation = ''
  addForm.maxCandidates = 50
  addForm.applyType = 'C1'
  addVisible.value = true
}

/**
 * 提交创建考试表单
 * 调用接口创建考试，成功后关闭对话框并刷新列表
 */
const submitAdd = async () => {
  if (!addFormRef.value) return
  try {
    await addFormRef.value.validate()
    await createExam(addForm)
    ElMessage.success('创建成功')
    addVisible.value = false
    fetchData()
  } catch {}
}

/**
 * 处理考试预约/报名操作
 * 学员角色：直接为自己预约，后端自动关联当前学员；成功后刷新本人预约记录
 * 教练/前台/管理员：为指定学员代报名（教练只能报名名下学员，后端已校验）
 * @param {Object} row - 当前考试行数据，包含考试id等信息
 */
const handleEnroll = async (row) => {
  if (role === 'STUDENT') {
    try {
      await enrollExam(row.id)
      ElMessage.success('预约成功')
      fetchMyEnrollments()
    } catch {}
    return
  }
  try {
    const { value } = await ElMessageBox.prompt(role === 'COACH' ? '请输入名下学员ID' : '请输入学员ID', '考试报名', {
      inputPlaceholder: '学员ID',
      inputValidator: (val) => val && val.trim() ? true : '请输入学员ID'
    })
    await enrollExam(row.id, value.trim())
    ElMessage.success('报名成功')
  } catch {}
}

/**
 * 教练视图代报名操作：为名下学员代报名
 * 教练页签中的row为报名记录VO，直接携带examId与studentId
 * @param {Object} row - 报名记录行数据
 */
const handleEnrollById = async (row) => {
  try {
    await enrollExam(row.examId, row.studentId)
    ElMessage.success('报名成功')
    fetchCoachEnrollments()
  } catch {}
}

// ========== 生命周期 ==========
/** 组件挂载后加载对应角色所需数据 */
onMounted(() => {
  if (role.value === 'COACH') {
    fetchCoachEnrollments()
  } else if (role.value === 'STUDENT') {
    fetchMyEnrollments()
  }
  fetchData()
})
</script>

<style scoped>
.page-container { display: flex; flex-direction: column; gap: 16px; }
.main-card { border-radius: 12px; }
.main-card :deep(.el-card__header) { padding: 16px 20px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.card-title { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 600; color: var(--text-color, #1e293b); }
.data-table { border-radius: 8px; }
.pagination-bar { display: flex; justify-content: space-between; align-items: center; margin-top: 16px; }
.total-text { font-size: 13px; color: var(--text-secondary, #94a3b8); }
</style>