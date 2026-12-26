<!--
  @description 主题模式选择器组件
  以弹出气泡（Popover）的形式展示可选主题模式列表
  用户点击任一模式即可实时切换系统主题

  组件结构：
  - 触发按钮：画笔图标，显示在顶栏右侧
  - 弹出面板：3列网格展示全部主题模式（浅色 / 深色 / 跟随系统）
  - 每个模式以缩略预览图 + 名称展示，当前选中项高亮边框和加粗名称
-->

<template>
  <!-- 使用 el-popover 实现点击弹出效果，定位在右下角 -->
  <el-popover placement="bottom-end" :width="280" trigger="click">
    <!-- 弹出层触发器：画笔图标按钮 -->
    <template #reference>
      <div class="theme-btn">
        <el-icon size="18"><Brush /></el-icon>
      </div>
    </template>
    <!-- 弹出面板内容 -->
    <div class="theme-panel">
      <div class="theme-title">主题模式</div>
      <!-- 主题网格：3列布局，遍历所有主题模式 -->
      <div class="theme-grid">
        <div
          v-for="(mode, key) in themeStore.modes"
          :key="key"
          class="theme-item"
          :class="{ active: themeStore.currentTheme === key }"
          @click="themeStore.setTheme(key)"
        >
          <!-- 跟随系统：半亮半暗分屏预览 -->
          <div v-if="key === 'system'" class="theme-preview">
            <div class="preview-sidebar" :style="{ background: mode.themes[0].sidebar }"></div>
            <div class="preview-main split-main">
              <div class="preview-card" :style="{ background: mode.themes[0].mainBg, borderColor: mode.themes[0].borderColor }">
                <div class="preview-btn" :style="{ background: mode.themes[0].primary }"></div>
              </div>
              <div class="preview-card" :style="{ background: mode.themes[1].cardBg, borderColor: mode.themes[1].borderColor }">
                <div class="preview-btn" :style="{ background: mode.themes[1].primary }"></div>
              </div>
            </div>
          </div>
          <!-- 普通模式：完整预览图 -->
          <div v-else class="theme-preview">
            <div class="preview-sidebar" :style="{ background: mode.theme.sidebar }"></div>
            <div class="preview-main" :style="{ background: mode.theme.mainBg }">
              <div class="preview-card" :style="{ background: mode.theme.cardBg, borderColor: mode.theme.borderColor }">
                <div class="preview-btn" :style="{ background: mode.theme.primary }"></div>
              </div>
            </div>
          </div>
          <!-- 主题模式名称 -->
          <div class="theme-name">{{ mode.label }}</div>
        </div>
      </div>
    </div>
  </el-popover>
</template>

<script setup>
import { useThemeStore } from '../store/theme'
/** @description 主题状态 Store，包含所有主题模式配置和切换方法 */
const themeStore = useThemeStore()
</script>

<style scoped>
/* 触发按钮样式：与顶栏其他操作按钮保持一致 */
.theme-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
  color: var(--text-secondary, #64748b);
}
.theme-btn:hover {
  background: var(--primary-bg, #f1f5f9);
  color: var(--primary, #6366f1);
}

/* 弹出面板容器 */
.theme-panel { padding: 4px 0; }
.theme-title { font-size: 14px; font-weight: 600; color: var(--text-color, #1e293b); margin-bottom: 14px; }

/* 主题网格：3列等宽布局 */
.theme-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }

/* 单个主题模式项 */
.theme-item {
  cursor: pointer;
  text-align: center;
  transition: transform 0.2s;
}
.theme-item:hover { transform: translateY(-2px); }
/* 选中状态：名称加粗变色，预览图高亮边框 */
.theme-item.active .theme-name { color: var(--primary, #6366f1); font-weight: 600; }
.theme-item.active .theme-preview { box-shadow: 0 0 0 2px var(--primary, #6366f1); }

/* 主题预览缩略图：模拟完整页面布局 */
.theme-preview {
  width: 72px;
  height: 52px;
  border-radius: 8px;
  overflow: hidden;
  display: flex;
  border: 1px solid var(--border-color, #e2e8f0);
  margin: 0 auto 6px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.08);
}

/* 预览图左侧：模拟侧边栏 */
.preview-sidebar { width: 22px; flex-shrink: 0; }
/* 预览图右侧：模拟主内容区 */
.preview-main { flex: 1; padding: 6px; display: flex; flex-direction: column; gap: 4px; }
/* 跟随系统模式：上下分屏各自展示明暗风格 */
.split-main { gap: 3px; padding: 4px; }
.split-main .preview-card { border-radius: 3px; }
/* 预览图内嵌卡片 */
.preview-card {
  flex: 1;
  border-radius: 3px;
  border: 1px solid;
  padding: 4px;
  display: flex;
  align-items: flex-end;
  justify-content: flex-end;
}
/* 预览图内嵌按钮色块 */
.preview-btn { width: 14px; height: 6px; border-radius: 2px; }

/* 主题模式名称 */
.theme-name { font-size: 11px; color: var(--text-secondary, #64748b); }
</style>