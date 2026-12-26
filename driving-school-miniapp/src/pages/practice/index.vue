<!--
  在线刷题页面
  功能：随机出题、答题、查看解析、统计正确率
-->
<template>
  <view class="container" :class="themeStore.themeClass">
    <!-- 统计卡片 -->
    <view class="stats-row">
      <view class="stats-card">
        <text class="stats-num">{{ stats.totalAnswered || 0 }}</text>
        <text class="stats-label">已答题</text>
      </view>
      <view class="stats-card">
        <text class="stats-num" style="color:var(--success)">{{ stats.correctCount || 0 }}</text>
        <text class="stats-label">答对</text>
      </view>
      <view class="stats-card">
        <text class="stats-num" style="color:var(--danger)">{{ stats.wrongCount || 0 }}</text>
        <text class="stats-label">答错</text>
      </view>
      <view class="stats-card">
        <text class="stats-num" style="color:var(--indigo)">{{ stats.accuracy || 0 }}%</text>
        <text class="stats-label">正确率</text>
      </view>
    </view>

    <!-- 科目选择 -->
    <view class="subject-tabs">
      <view class="tab-item" :class="{ active: subject === 1 }" @click="switchSubject(1)">
        <text class="tab-text">科目一</text>
      </view>
      <view class="tab-item" :class="{ active: subject === 4 }" @click="switchSubject(4)">
        <text class="tab-text">科目四</text>
      </view>
    </view>

    <!-- 题目卡片 -->
    <view v-if="currentQuestion" class="question-card">
      <view class="question-header">
        <text class="question-index">第 {{ currentIndex + 1 }} 题</text>
        <text class="question-type">{{ typeText(currentQuestion.questionType) }}</text>
      </view>
      <text class="question-title">{{ currentQuestion.content }}</text>

      <!-- 选项列表 -->
      <view class="options-list">
        <view
          v-for="(opt, idx) in currentQuestion.options"
          :key="idx"
          class="option-item"
          :class="optionClass(idx)"
          @click="toggleOption(idx)"
        >
          <view class="option-letter">{{ opt.label }}</view>
          <text class="option-text">{{ opt.content }}</text>
          <text v-if="showAnswer && isCorrectOption(idx)" class="option-icon">✓</text>
          <text v-if="showAnswer && isWrongOption(idx)" class="option-icon wrong">✗</text>
        </view>
      </view>

      <!-- 解析 -->
      <view v-if="showAnswer && currentQuestion.explanation" class="explanation">
        <text class="explanation-title">💡 解析</text>
        <text class="explanation-text">{{ currentQuestion.explanation }}</text>
      </view>

      <!-- 操作按钮 -->
      <view class="action-bar">
        <button v-if="!showAnswer" class="btn-primary" @click="submitAnswer" :disabled="!canSubmit">提交答案</button>
        <view v-else-if="isAnswerCorrect" class="auto-next-tip">
          <text class="auto-next-text">回答正确，自动进入下一题...</text>
        </view>
        <view v-else class="result-actions">
          <button class="btn-plain" @click="redoQuestion">重做本题</button>
          <button class="btn-primary" @click="nextQuestion">{{ currentIndex < questions.length - 1 ? '下一题' : '重新抽题' }}</button>
        </view>
      </view>
    </view>

    <!-- 空状态 -->
    <view v-else class="empty-state">
      <text class="empty-icon">📝</text>
      <text class="empty-text">点击下方按钮开始刷题</text>
      <button class="btn-primary" @click="loadQuestions">开始刷题</button>
    </view>

    <!-- 错题本入口 -->
    <view class="wrong-book" @click="goToWrongBook">
      <text class="wrong-icon">📕</text>
      <text class="wrong-text">错题本</text>
      <text class="wrong-count">{{ stats.wrongCount || 0 }} 题</text>
      <text class="wrong-arrow">▸</text>
    </view>
  </view>
</template>

<script setup>
import { useThemeStore } from '../../store/theme'
const themeStore = useThemeStore()
import { ref, computed, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore } from '../../store/user'
import { get, post } from '../../utils/request'

const userStore = useUserStore()

/** 当前选择的科目：1-科目一 4-科目四 */
const subject = ref(1)

/** 练习模式：sequential-顺序练习 random-随机练习 mock-模拟考试 */
const mode = ref('random')

/** 题目列表（已转换为前端展示格式） */
const questions = ref([])

/** 当前题目索引 */
const currentIndex = ref(0)

/** 用户选择的选项索引，-1表示未选择 */
const selectedIdx = ref(-1)

/** 多选模式下已选中的选项 label 集合 */
const selectedLabels = ref([])

/** 当前题目是否回答正确（依据后端判定结果） */
const isAnswerCorrect = ref(false)

/** 是否显示答案和解析 */
const showAnswer = ref(false)

/** 刷题统计数据（已答题数、答对数、答错数、正确率） */
const stats = ref({})

/** 当前正在作答的题目（computed，从列表中按索引取） */
const currentQuestion = computed(() => questions.value[currentIndex.value])

/** 题型代码转中文文本（0-判断 1-单选 2-多选） */
const typeText = (t) => {
  if (t === 0) return '判断题'
  if (t === 1) return '单选题'
  if (t === 2) return '多选题'
  return '单选题'
}

/** 是否可以提交答案（已选择至少一个选项） */
const canSubmit = computed(() => selectedLabels.value.length > 0)

/**
 * 切换科目
 * @param {number} s - 科目编号：1-科目一 4-科目四
 * @description 重置所有答题状态并重新加载题目
 */
const switchSubject = (s) => {
  subject.value = s
  questions.value = []
  currentIndex.value = 0
  selectedIdx.value = -1
  selectedLabels.value = []
  showAnswer.value = false
  isAnswerCorrect.value = false
  loadQuestions()
}

/**
 * 加载随机题目
 * @description 从后端获取10道随机题目，并将后端数据格式转换为前端展示格式：
 * - 将optionA/B/C/D合并为options数组
 * - 将correctAnswer字母转换为correctIndex数字索引
 */
const loadQuestions = async () => {
  // 非学员不允许加载题目
  if (userStore.userInfo.role !== 'STUDENT') return
  try {
    const res = await get('/practice/questions', { subject: subject.value, count: 10 })
    // 数据归一化：后端 options 为 JSON 字符串需解析为数组，正确答案字段统一处理
    questions.value = (res.data || []).map(q => {
      let options = q.options
      if (typeof options === 'string') {
        try { options = JSON.parse(options) } catch { options = [] }
      }
      const correctAnswer = q.questionType === 2
        ? String(q.answer || '').split('')
        : String(q.answer || '')
      return { ...q, options: options || [], correctAnswer }
    })
    currentIndex.value = 0
    selectedIdx.value = -1
    selectedLabels.value = []
    showAnswer.value = false
    isAnswerCorrect.value = false
  } catch {}
}

/**
 * 切换选项（单选/判断直接选中，多选支持多选切换）
 * @param {number} idx - 选项索引
 * @description 答案已提交后不允许修改选择
 */
const toggleOption = (idx) => {
  if (showAnswer.value) return
  const opt = currentQuestion.value.options[idx]
  if (!opt) return
  if (currentQuestion.value.questionType === 2) {
    // 多选：切换选中状态
    const pos = selectedLabels.value.indexOf(opt.label)
    if (pos >= 0) selectedLabels.value.splice(pos, 1)
    else selectedLabels.value.push(opt.label)
  } else {
    // 单选/判断：唯一选中
    selectedIdx.value = idx
    selectedLabels.value = [opt.label]
  }
}

/**
 * 提交答案
 * @description 将用户选择的选项索引转换为字母（A/B/C/D）提交到后端，后端记录答题结果并返回是否正确
 */
const submitAnswer = async () => {
  if (!canSubmit.value || userStore.userInfo.role !== 'STUDENT') return
  try {
    // 多选按字母排序拼接，单选/判断直接取选中字母
    const studentAnswer = currentQuestion.value.questionType === 2
      ? [...selectedLabels.value].sort().join('')
      : (selectedLabels.value[0] || '')
    const res = await post('/practice/answer', {
      questionId: currentQuestion.value.id,
      studentAnswer
    })
    // 以服务端返回为准判定对错
    isAnswerCorrect.value = !!(res.data && res.data.correct)
    showAnswer.value = true
    // 提交后刷新统计数据
    loadStats()
    // 回答正确自动进入下一题
    if (isAnswerCorrect.value) {
      setTimeout(() => { nextQuestion() }, 1000)
    }
  } catch {
    uni.showToast({ title: '提交失败，请重试', icon: 'none' })
  }
}

/**
 * 重做本题
 * @description 回答错误时清空当前选择，保留本题重新作答
 */
const redoQuestion = () => {
  selectedIdx.value = -1
  selectedLabels.value = []
  showAnswer.value = false
  isAnswerCorrect.value = false
}

/**
 * 加载下一题
 * @description 如果还有未答题目则切换到下一题，否则重新加载一批新题目
 */
const nextQuestion = () => {
  if (currentIndex.value < questions.value.length - 1) {
    // 切换到下一题，重置选择状态
    currentIndex.value++
    selectedIdx.value = -1
    selectedLabels.value = []
    showAnswer.value = false
    isAnswerCorrect.value = false
  } else {
    // 所有题目已答完，加载新一批题目
    loadQuestions()
  }
}

/**
 * 计算选项的CSS类名
 * @param {number} idx - 选项索引
 * @returns {string} CSS类名：'selected'-已选中 'correct'-正确答案 'wrong'-选择错误 ''-默认
 * @description 状态机逻辑：未提交时高亮已选项；提交后高亮正确答案和错误选择
 */
const optionClass = (idx) => {
  if (!showAnswer.value) return isSelected(idx) ? 'selected' : ''
  if (isCorrectOption(idx)) return 'correct'
  if (isWrongOption(idx)) return 'wrong'
  return ''
}

/** 当前选项是否被选中 */
const isSelected = (idx) => {
  const label = currentQuestion.value.options[idx] && currentQuestion.value.options[idx].label
  return selectedLabels.value.includes(label)
}

/** 当前选项是否为正确答案（多选支持多标签） */
const isCorrectOption = (idx) => {
  if (!showAnswer.value) return false
  const label = currentQuestion.value.options[idx] && currentQuestion.value.options[idx].label
  const correct = currentQuestion.value.correctAnswer
  if (Array.isArray(correct)) return correct.includes(label)
  return label === correct
}

/** 当前选项是否为错误选择（选中但非正确答案） */
const isWrongOption = (idx) => {
  if (!showAnswer.value) return false
  const label = currentQuestion.value.options[idx] && currentQuestion.value.options[idx].label
  const correct = currentQuestion.value.correctAnswer
  if (Array.isArray(correct)) {
    return selectedLabels.value.includes(label) && !correct.includes(label)
  }
  return label !== correct && selectedLabels.value[0] === label
}

/**
 * 加载刷题统计数据
 * @description 获取当前学员的答题统计，包括已答题数、答对数、答错数、正确率
 */
const loadStats = async () => {
  // 只有学员才加载统计
  if (userStore.userInfo.role !== 'STUDENT') return
  try {
    const res = await get('/practice/stats')
    const d = res.data || {}
    // 后端返回 total/correct/accuracy，前端字段映射
    stats.value = {
      totalAnswered: Number(d.totalAnswered ?? d.total ?? 0),
      correctCount: Number(d.correctCount ?? d.correct ?? 0),
      wrongCount: Number(d.wrongCount ?? ((d.total ?? 0) - (d.correct ?? 0))),
      accuracy: Number(d.accuracy ?? 0)
    }
  } catch {}
}

/**
 * 跳转错题本页面
 */
const goToWrongBook = () => {
  uni.navigateTo({ url: '/pages/practice/wrong' })
}

/**
 * 页面加载（读取 URL 参数）
 * @description 从页面路径参数中读取 subject 和 mode，支持从学车页面跳转时传入
 */
onLoad((options) => {
  if (options.subject) subject.value = Number(options.subject)
  if (options.mode) mode.value = options.mode
})

/** 页面挂载
 * @description 校验登录状态和角色，未登录或非学员则返回上一页；否则加载统计数据和题目
 */
onMounted(() => {
  // 未登录或非学员，返回上一页
  if (!userStore.token || userStore.userInfo.role !== 'STUDENT') {
    uni.navigateBack({ fail: () => uni.switchTab({ url: '/pages/index/index' }) })
    return
  }
  loadStats()
  loadQuestions()
})
</script>

<style scoped>
/* 页面容器 */
.container { padding: 24rpx; background: var(--bg-page); min-height: 100vh; }

/* 统计卡片行 */
.stats-row { display: flex; gap: 16rpx; margin-bottom: 24rpx; }
.stats-card {
  flex: 1; background: var(--bg-card); border-radius: 16rpx; padding: 20rpx 12rpx;
  text-align: center; box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.04);
}
.stats-num { display: block; font-size: 36rpx; font-weight: 800; color: var(--text-primary); }
.stats-label { display: block; font-size: 22rpx; color: var(--text-muted); margin-top: 4rpx; }

/* 科目选择标签 */
.subject-tabs { display: flex; gap: 16rpx; margin-bottom: 24rpx; }
.tab-item {
  flex: 1; background: var(--bg-card); border-radius: 12rpx; padding: 20rpx;
  text-align: center; border: 2rpx solid var(--border);
}
.tab-item.active { background: var(--indigo); border-color: var(--indigo); }
.tab-item.active .tab-text { color: var(--text-inverse); }
.tab-text { font-size: 28rpx; font-weight: 600; color: var(--text-secondary); }

/* 题目卡片 */
.question-card {
  background: var(--bg-card); border-radius: 20rpx; padding: 32rpx;
  box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.04);
}
.question-header { display: flex; justify-content: space-between; margin-bottom: 20rpx; }
.question-index { font-size: 24rpx; color: var(--indigo); font-weight: 600; }
.question-type { font-size: 22rpx; color: var(--text-muted); background: var(--info-bg); padding: 4rpx 12rpx; border-radius: 8rpx; }
.question-title { font-size: 30rpx; font-weight: 600; color: var(--text-primary); line-height: 1.6; margin-bottom: 28rpx; }

/* 选项列表 */
.options-list { margin-bottom: 24rpx; }
.option-item {
  display: flex; align-items: center; gap: 16rpx;
  padding: 24rpx; margin-bottom: 16rpx;
  background: var(--bg-input); border-radius: 12rpx;
  border: 2rpx solid var(--border); transition: all 0.2s;
}
.option-item.selected { border-color: var(--indigo); background: var(--indigo-bg); }
.option-item.correct { border-color: var(--success); background: var(--success-bg); }
.option-item.wrong { border-color: var(--danger); background: var(--danger-bg); }
.option-letter {
  width: 48rpx; height: 48rpx; border-radius: 50%;
  background: var(--bg-muted); display: flex; align-items: center; justify-content: center;
  font-size: 24rpx; font-weight: 700; color: var(--text-secondary); flex-shrink: 0;
}
.option-item.selected .option-letter { background: var(--indigo); color: var(--text-inverse); }
.option-item.correct .option-letter { background: var(--success); color: var(--text-inverse); }
.option-item.wrong .option-letter { background: var(--danger); color: var(--text-inverse); }
.option-text { flex: 1; font-size: 28rpx; color: var(--text-primary); }
.option-icon { font-size: 28rpx; color: var(--success); font-weight: 700; }
.option-icon.wrong { color: var(--danger); }

/* 解析区域 */
.explanation {
  background: var(--warning-bg); border-radius: 12rpx; padding: 24rpx;
  margin-bottom: 24rpx; border-left: 6rpx solid var(--warning);
}
.explanation-title { display: block; font-size: 26rpx; font-weight: 600; color: var(--warning); margin-bottom: 8rpx; }
.explanation-text { font-size: 26rpx; color: var(--warning); line-height: 1.6; }

/* 操作按钮 */
.action-bar { margin-top: 16rpx; }
.btn-primary {
  width: 100%; height: 88rpx; line-height: 88rpx;
  background: linear-gradient(135deg, var(--indigo), var(--indigo-light));
  color: var(--text-inverse); font-size: 30rpx; font-weight: 600;
  border-radius: 16rpx; border: none;
}
.btn-primary[disabled] { opacity: 0.5; }
.auto-next-tip { text-align: center; padding: 20rpx 0; }
.auto-next-text { font-size: 26rpx; color: var(--success); font-weight: 600; }
.result-actions { display: flex; gap: 16rpx; }
.result-actions .btn-primary, .result-actions .btn-plain { flex: 1; }
.btn-plain {
  height: 88rpx; line-height: 88rpx; text-align: center;
  background: transparent; border: 2rpx solid var(--border); border-radius: 16rpx;
  color: var(--text-primary); font-size: 30rpx; font-weight: 600;
}
.btn-plain::after { border: none; }

/* 空状态 */
.empty-state {
  background: var(--bg-card); border-radius: 20rpx; padding: 80rpx 40rpx;
  text-align: center; box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.04);
}
.empty-icon { font-size: 80rpx; display: block; margin-bottom: 20rpx; }
.empty-text { font-size: 28rpx; color: var(--text-muted); display: block; margin-bottom: 40rpx; }

/* 错题本入口 */
.wrong-book {
  display: flex; align-items: center; gap: 16rpx;
  background: var(--bg-card); border-radius: 16rpx; padding: 28rpx 24rpx;
  margin-top: 24rpx; box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.04);
}
.wrong-icon { font-size: 40rpx; }
.wrong-text { flex: 1; font-size: 28rpx; font-weight: 600; color: var(--text-primary); }
.wrong-count { font-size: 24rpx; color: var(--danger); }
.wrong-arrow { font-size: 28rpx; color: var(--text-muted); }
</style>
