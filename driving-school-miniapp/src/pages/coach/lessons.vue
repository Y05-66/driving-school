<!--
  我的课程页面（教练端）
  功能：教练查看自己的课程安排
  - 显示课程日期、时间段、学员ID、状态
  - 待确认：可确认或确认并完成
  - 已确认：可完成课时
-->
<template>
  <view class="container" :class="themeStore.themeClass">
    <!-- 空状态 -->
    <view v-if="lessonList.length === 0" class="empty">
      <text class="empty-icon">📅</text>
      <text class="empty-text">暂无课程</text>
    </view>

    <!-- 课程卡片列表 -->
    <view v-for="item in lessonList" :key="item.id" class="card lesson-card">
      <!-- 头部：日期 + 状态标签 -->
      <view class="lesson-header">
        <text class="lesson-date">{{ item.lessonDate }}</text>
        <text class="lesson-status" :class="'status-' + item.status">
          {{ statusTextMap[item.status] || '未知' }}
        </text>
      </view>

      <!-- 信息：时间段 + 学员ID -->
      <view class="lesson-info">
        <text class="lesson-time">🕐 {{ item.startTime }} - {{ item.endTime }}</text>
        <text class="lesson-student">👤 学员ID: {{ item.studentId }}</text>
      </view>

      <!-- 待确认状态：确认 + 确认并完成 -->
      <view class="lesson-actions" v-if="item.status === 0">
        <button class="btn-action btn-confirm" @click="handleConfirm(item)">确认</button>
        <button class="btn-action btn-complete" @click="handleConfirmComplete(item)">确认并完成</button>
      </view>

      <!-- 已确认状态：完成课时 -->
      <view class="lesson-actions" v-else-if="item.status === 1">
        <button class="btn-action btn-complete" @click="handleComplete(item)">完成课时</button>
      </view>
    </view>
  </view>
</template>

<script setup>
import { useThemeStore } from '../../store/theme'
const themeStore = useThemeStore()
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { get, put } from '../../utils/request'

// 课程列表
const lessonList = ref([])

// 状态文本映射
const statusTextMap = { 0: '待确认', 1: '已确认', 2: '进行中', 3: '已完成', 4: '已取消' }

/**
 * 获取课程列表
 */
const fetchLessons = async () => {
  try {
    const res = await get('/lessons', { pageNum: 1, pageSize: 50 })
    lessonList.value = res.data?.records || []
  } catch (e) {
    console.error('获取课程列表失败', e)
  }
}

/**
 * 确认预约
 * @param {Object} item - 课程记录
 */
const handleConfirm = async (item) => {
  try {
    await put(`/lessons/${item.id}/confirm`)
    uni.showToast({ title: '已确认', icon: 'success' })
    fetchLessons()
  } catch {}
}

/**
 * 完成课时（弹窗输入实际学时）
 * @param {Object} item - 课程记录
 */
const handleComplete = async (item) => {
  // #ifdef MP-WEIXIN
  // 微信小程序支持 editable 输入实际学时
  uni.showModal({
    title: '完成课时',
    content: '请输入实际学时',
    editable: true,
    placeholderText: '如: 1.5',
    success: async (res) => {
      if (res.confirm && res.content) {
        try {
          await put(`/lessons/${item.id}/complete`, { actualHours: parseFloat(res.content) })
          uni.showToast({ title: '已完成', icon: 'success' })
          fetchLessons()
        } catch {}
      } else if (res.confirm && !res.content) {
        uni.showToast({ title: '请输入实际学时', icon: 'none' })
      }
    }
  })
  // #endif
  // #ifndef MP-WEIXIN
  // 非微信平台不支持 editable，直接完成课时（后端根据起止时间计算学时）
  uni.showModal({
    title: '完成课时',
    content: '确定完成该课时？',
    success: async (res) => {
      if (res.confirm) {
        try {
          await put(`/lessons/${item.id}/complete`)
          uni.showToast({ title: '已完成', icon: 'success' })
          fetchLessons()
        } catch {}
      }
    }
  })
  // #endif
}

/**
 * 确认并完成（一步到位）
 * @param {Object} item - 课程记录
 */
const handleConfirmComplete = async (item) => {
  // #ifdef MP-WEIXIN
  // 微信小程序支持 editable 输入实际学时
  uni.showModal({
    title: '确认并完成',
    content: '请输入实际学时',
    editable: true,
    placeholderText: '如: 1.5',
    success: async (res) => {
      if (res.confirm && res.content) {
        try {
          await put(`/lessons/${item.id}/confirm-complete`, { actualHours: parseFloat(res.content) })
          uni.showToast({ title: '已完成', icon: 'success' })
          fetchLessons()
        } catch {}
      } else if (res.confirm && !res.content) {
        uni.showToast({ title: '请输入实际学时', icon: 'none' })
      }
    }
  })
  // #endif
  // #ifndef MP-WEIXIN
  // 非微信平台不支持 editable，直接确认并完成（后端根据起止时间计算学时）
  uni.showModal({
    title: '确认并完成',
    content: '确定确认并完成该课时？',
    success: async (res) => {
      if (res.confirm) {
        try {
          await put(`/lessons/${item.id}/confirm-complete`)
          uni.showToast({ title: '已完成', icon: 'success' })
          fetchLessons()
        } catch {}
      }
    }
  })
  // #endif
}

// 每次显示页面时刷新数据（navigateBack回来时也会触发，首次也会触发）
onShow(fetchLessons)
</script>

<style scoped>
.lesson-card { margin-bottom: 16rpx; }

/* 头部布局 */
.lesson-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16rpx; }
.lesson-date { font-size: 30rpx; font-weight: 600; color: var(--text-primary); }

/* 状态标签 */
.lesson-status { font-size: 22rpx; padding: 6rpx 16rpx; border-radius: 20rpx; }
.status-0 { background: var(--warning-bg); color: var(--warning); }  /* 待确认：黄色 */
.status-1 { background: var(--indigo-bg); color: var(--indigo); }  /* 已确认：紫色 */
.status-2 { background: var(--primary-bg); color: var(--primary); }  /* 进行中：蓝色 */
.status-3 { background: var(--success-bg); color: var(--success); }  /* 已完成：绿色 */
.status-4 { background: var(--info-bg); color: var(--text-muted); }  /* 已取消：灰色 */

/* 信息区域 */
.lesson-info { margin-bottom: 16rpx; }
.lesson-time { display: block; font-size: 26rpx; color: var(--text-secondary); }
.lesson-student { display: block; font-size: 26rpx; color: var(--text-secondary); margin-top: 8rpx; }

/* 操作按钮 */
.lesson-actions { display: flex; gap: 16rpx; }
.btn-action { flex: 1; height: 64rpx; line-height: 64rpx; font-size: 26rpx; border-radius: 12rpx; border: none; }
.btn-confirm { background: var(--indigo-bg); color: var(--indigo); }
.btn-complete { background: var(--success-bg); color: var(--success); }
.btn-action::after { border: none; }

/* 空状态 */
.empty { text-align: center; padding: 120rpx 0; }
.empty-icon { display: block; font-size: 80rpx; margin-bottom: 16rpx; }
.empty-text { font-size: 28rpx; color: var(--text-muted); }
</style>
