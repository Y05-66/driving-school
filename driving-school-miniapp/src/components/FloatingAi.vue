<!--
  AI 助手浮动图标（可拖拽）
  放在任意页面中，显示一个悬浮的 AI 入口图标，支持手指 / 鼠标自由拖动，点击跳转 AI 助手页面
-->
<template>
  <view
    class="floating-ai"
    :class="{ dragging }"
    :style="{ left: x + 'px', top: y + 'px' }"
    @touchstart.stop="onTouchStart"
    @touchmove.stop.prevent="onTouchMove"
    @touchend.stop="onTouchEnd"
    @touchcancel.stop="onTouchEnd"
    @click.stop="goAi"
  >
    <image class="floating-ai-icon" src="data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHZpZXdCb3g9IjAgMCAyNCAyNCIgZmlsbD0iI2ZmZmZmZiI+PHBhdGggZD0iTTE4LjkyIDUuMDFDMTguNzIgNC40MiAxOC4xNiA0IDE3LjUgNGgtMTFjLS42NiAwLTEuMjEuNDItMS40MiAxLjAxTDMgMTF2OGMwIC41NS40NSAxIDEgMWgxYy41NSAwIDEtLjQ1IDEtMXYtMWgxMnYxYzAgLjU1LjQ1IDEgMSAxaDFjLjU1IDAgMS0uNDUgMS0xdi04bC0yLjA4LTUuOTl6TTYuNSAxNWMtLjgzIDAtMS41LS42Ny0xLjUtMS41UzUuNjcgMTIgNi41IDEyczEuNS42NyAxLjUgMS41UzcuMzMgMTUgNi41IDE1em0xMSAwYy0uODMgMC0xLjUtLjY3LTEuNS0xLjVzLjY3LTEuNSAxLjUtMS41IDEuNS42NyAxLjUgMS41LS42NyAxLjUtMS41IDEuNXpNNSAxMGwxLjUtNC41aDExTDE5IDEwSDV6Ii8+PC9zdmc+" mode="aspectFit"></image>
  </view>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'

const x = ref(0)
const y = ref(0)
const dragging = ref(false)

const BALL_SIZE = 68
const STORAGE_KEY = 'floating-ai-pos'

let viewWidth = 0
let viewHeight = 0
let startX = 0
let startY = 0
let moveX = 0
let moveY = 0
let moved = false

function syncViewSize() {
  const info = uni.getSystemInfoSync()
  viewWidth = info.windowWidth
  viewHeight = info.windowHeight
}

function clamp() {
  x.value = Math.min(Math.max(x.value, 0), Math.max(viewWidth - BALL_SIZE, 0))
  y.value = Math.min(Math.max(y.value, 0), Math.max(viewHeight - BALL_SIZE, 0))
}

onMounted(() => {
  syncViewSize()
  // 恢复上次拖动位置，否则默认右下角
  const saved = uni.getStorageSync(STORAGE_KEY)
  if (saved && typeof saved.x === 'number' && typeof saved.y === 'number') {
    x.value = saved.x
    y.value = saved.y
  } else {
    x.value = viewWidth - BALL_SIZE - 12
    y.value = viewHeight - BALL_SIZE - 160
  }
  clamp()
  // 窗口尺寸变化时校正位置
  if (typeof uni.onWindowResize === 'function') {
    uni.onWindowResize(() => {
      syncViewSize()
      clamp()
    })
  }
})

onBeforeUnmount(() => {
  if (typeof uni.offWindowResize === 'function') {
    uni.offWindowResize()
  }
})

function onStart(cx, cy) {
  startX = cx
  startY = cy
  moveX = x.value
  moveY = y.value
  moved = false
  dragging.value = true
}

function onMove(cx, cy) {
  const dx = cx - startX
  const dy = cy - startY
  // 移动超过 5px 才算拖拽
  if (!moved && (Math.abs(dx) > 5 || Math.abs(dy) > 5)) {
    moved = true
  }
  x.value = moveX + dx
  y.value = moveY + dy
  clamp()
}

function onEnd() {
  dragging.value = false
  if (moved) {
    // 记住拖动后的位置
    try {
      uni.setStorageSync(STORAGE_KEY, { x: x.value, y: y.value })
    } catch (e) {
      // 存储失败不影响使用
    }
  }
}

const onTouchStart = (e) => {
  const t = e.touches[0]
  onStart(t.clientX, t.clientY)
}

const onTouchMove = (e) => {
  const t = e.touches[0]
  onMove(t.clientX, t.clientY)
}

const onTouchEnd = () => {
  onEnd()
}

const goAi = () => {
  // 拖拽结束时忽略本次点击
  if (moved) {
    moved = false
    return
  }
  uni.navigateTo({ url: '/pages/ai/index' })
}
</script>

<style scoped>
.floating-ai {
  position: fixed;
  width: 68rpx;
  height: 68rpx;
  border-radius: 50%;
  background: var(--gradient-primary, linear-gradient(135deg, #4A7DFF, #6B9BFF));
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: var(--shadow-primary);
  z-index: 999;
  touch-action: none;
  transition: transform 0.15s ease;
}

.floating-ai.dragging {
  transform: scale(0.92);
}

.floating-ai-icon {
  font-size: 26rpx;
  font-weight: 700;
  letter-spacing: 1rpx;
  color: #ffffff;
}
</style>