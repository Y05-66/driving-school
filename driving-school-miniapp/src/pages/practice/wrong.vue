<!--
  错题本页面
  功能：查看做错的题目，支持重新练习
-->
<template>
  <view class="container" :class="themeStore.themeClass">
    <view v-if="wrongList.length === 0" class="empty">
      <text class="empty-icon">🎉</text>
      <text class="empty-text">暂无错题，继续保持！</text>
    </view>
    <view v-for="(q, idx) in wrongList" :key="q.id" class="question-card">
      <view class="q-header">
        <text class="q-index">{{ idx + 1 }}</text>
        <text class="q-type">{{ typeOf(q.questionType) }}</text>
      </view>
      <text class="q-title">{{ q.content }}</text>
      <view v-if="q.options && q.options.length" class="q-options">
        <view v-for="opt in q.options" :key="opt.label" class="q-option" :class="{ 'is-answer': q.correctAnswer.includes(opt.label) }">
          <text class="option-label">{{ opt.label }}.</text>
          <text class="option-content">{{ opt.content }}</text>
          <text v-if="q.correctAnswer.includes(opt.label)" class="option-correct">✓</text>
        </view>
      </view>
      <view class="q-answer">
        <text class="answer-label">正确答案：</text>
        <text class="answer-value">{{ q.correctAnswer.split('').join('、') }}</text>
      </view>
      <view v-if="q.explanation" class="q-explain">
        <text class="explain-text">{{ q.explanation }}</text>
      </view>
    </view>
  </view>
</template>
<script setup>
import { useThemeStore } from '../../store/theme'
const themeStore = useThemeStore()
import { ref, onMounted } from 'vue'
import { useUserStore } from '../../store/user'
import { get } from '../../utils/request'

const userStore = useUserStore()

// ========== 状态变量 ==========

/** 错题列表 */
const wrongList = ref([])

// ========== 生命周期 ==========

/** 页面挂载：校验登录状态和角色，加载错题列表 */
onMounted(async () => {
  // 未登录或非学员，返回上一页
  if (!userStore.token || userStore.userInfo.role !== 'STUDENT') {
    uni.navigateBack({ fail: () => uni.switchTab({ url: '/pages/index/index' }) })
    return
  }
  try {
    const res = await get('/practice/wrong-questions')
    // 数据归一化：后端 options 为 JSON 字符串需解析为数组
    wrongList.value = (res.data || []).map(q => {
      let options = q.options
      if (typeof options === 'string') {
        try { options = JSON.parse(options) } catch { options = [] }
      }
      return { ...q, options: options || [], correctAnswer: String(q.correctAnswer || '') }
    })
  } catch {}
})

/** 题型代码转中文文本（0-判断 1-单选 2-多选） */
const typeOf = (t) => {
  if (t === 0) return '判断题'
  if (t === 1) return '单选题'
  if (t === 2) return '多选题'
  return '单选题'
}
</script>
<style scoped>
.container { padding: 24rpx; min-height: 100vh; background: var(--bg-page); }
.empty { text-align: center; padding: 120rpx 0; }
.empty-icon { font-size: 80rpx; display: block; margin-bottom: 16rpx; }
.empty-text { font-size: 28rpx; color: var(--text-muted); }
.question-card { background: var(--bg-card); border-radius: 16rpx; padding: 28rpx; margin-bottom: 20rpx; box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.04); }
.q-header { display: flex; justify-content: space-between; margin-bottom: 16rpx; }
.q-index { font-size: 24rpx; color: var(--indigo); font-weight: 700; }
.q-type { font-size: 22rpx; color: var(--text-muted); background: var(--info-bg); padding: 4rpx 12rpx; border-radius: 8rpx; }
.q-title { font-size: 28rpx; color: var(--text-primary); line-height: 1.6; display: block; margin-bottom: 16rpx; }
.q-options { margin-bottom: 16rpx; }
.q-option { display: flex; align-items: center; gap: 8rpx; padding: 12rpx 16rpx; border-radius: 8rpx; background: var(--bg-page); margin-bottom: 8rpx; }
.option-label { font-size: 26rpx; color: var(--text-secondary); font-weight: 600; }
.option-content { font-size: 26rpx; color: var(--text-primary); flex: 1; }
.option-correct { font-size: 26rpx; color: var(--success); font-weight: 700; }
.q-option.is-answer { background: var(--success-bg); }
.q-option.is-answer .option-label { color: var(--success); }
.q-answer { display: flex; align-items: center; gap: 8rpx; margin-bottom: 12rpx; }
.answer-label { font-size: 24rpx; color: var(--text-secondary); }
.answer-value { font-size: 28rpx; color: var(--success); font-weight: 700; }
.q-explain { background: var(--warning-bg); border-radius: 8rpx; padding: 16rpx; border-left: 4rpx solid var(--warning); }
.explain-text { font-size: 24rpx; color: var(--warning); line-height: 1.5; }
</style>
