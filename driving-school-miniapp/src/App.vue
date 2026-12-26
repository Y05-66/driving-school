<!--
  应用根组件
  功能：全局生命周期管理 + 全局样式定义 + 主题模式初始化
  优化：统一设计语言、圆角、阴影、动画
  主题：支持浅色/深色/跟随系统三种模式，通过 CSS 变量体系切换
-->
<script setup>
import { onLaunch } from '@dcloudio/uni-app'
import { useUserStore } from './store/user'
import { useThemeStore } from './store/theme'

onLaunch(() => {
  // 初始化主题模式（恢复存储模式 + 监听系统主题变化 + 同步原生 UI）
  const themeStore = useThemeStore()
  themeStore.init()

  // 拉取用户信息
  const userStore = useUserStore()
  if (userStore.token) {
    userStore.fetchUserInfo().catch(() => {
      // handleUnauthorized 已在请求拦截器中处理清除存储和重定向
    })
  }
})
</script>

<style>
/* ===============================================================
   主题变量体系（浅色为默认，深色在 .theme-dark 下覆盖）
   页面根节点绑定 themeClass（theme-light / theme-dark）实现切换
   =============================================================== */
page {
  /* 基础色板 */
  --primary: #4a7dff;
  --primary-light: #6b9bff;
  --primary-bg: #e8f0fe;
  --indigo: #6366f1;
  --indigo-light: #818cf8;
  --indigo-bg: #eef2ff;

  /* 背景 */
  --bg-page: #f5f7fa;
  --bg-card: #ffffff;
  --bg-muted: #f5f5f5;
  --bg-input: #f8fafc;

  /* 文字 */
  --text-primary: #1a1a2e;
  --text-secondary: #475569;
  --text-muted: #94a3b8;
  --text-inverse: #ffffff;

  /* 边框与分割线 */
  --border: #e8ecf1;
  --border-light: #f0f0f0;

  /* 语义色 */
  --success: #10b981;
  --success-bg: #ecfdf5;
  --warning: #f59e0b;
  --warning-bg: #fffbeb;
  --danger: #ef4444;
  --danger-bg: #fef2f2;
  --info: #64748b;
  --info-bg: #f1f5f9;

  /* 阴影与渐变 */
  --shadow-card: 0 4rpx 16rpx rgba(0, 0, 0, 0.04);
  --shadow-primary: 0 8rpx 24rpx rgba(74, 125, 255, 0.4);
  --gradient-primary: linear-gradient(135deg, #4a7dff 0%, #6b9bff 100%);

  background-color: var(--bg-page);
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Helvetica Neue', Arial, sans-serif;
  font-size: 28rpx;
  color: var(--text-primary);
  line-height: 1.6;
}

/* 深色主题变量覆盖 */
.theme-dark {
  --primary: #6b9bff;
  --primary-light: #8cb0ff;
  --primary-bg: #1a2440;
  --indigo: #818cf8;
  --indigo-light: #a5b4fc;
  --indigo-bg: #20263a;

  --bg-page: #11151c;
  --bg-card: #1e2430;
  --bg-muted: #232a38;
  --bg-input: #151a24;

  --text-primary: #e5e9f0;
  --text-secondary: #94a3b8;
  --text-muted: #64748b;
  --text-inverse: #ffffff;

  --border: #2a3240;
  --border-light: #232a38;

  --success: #34d399;
  --success-bg: #0f2922;
  --warning: #fbbf24;
  --warning-bg: #2b2416;
  --danger: #f87171;
  --danger-bg: #2b1717;
  --info: #94a3b8;
  --info-bg: #232a38;

  --shadow-card: 0 4rpx 16rpx rgba(0, 0, 0, 0.3);
  --shadow-primary: 0 8rpx 24rpx rgba(0, 0, 0, 0.4);
  --gradient-primary: linear-gradient(135deg, #4a7dff 0%, #6b9bff 100%);
}

/* ====== 全局基础样式 ====== */
.container {
  padding: 24rpx;
  min-height: 100vh;
  box-sizing: border-box;
}

/* ====== 卡片系统 ====== */
.card {
  background: var(--bg-card);
  border-radius: 20rpx;
  padding: 28rpx;
  margin-bottom: 20rpx;
  box-shadow: var(--shadow-card);
  border: 1rpx solid var(--border-light);
}

.card-title {
  font-size: 30rpx;
  font-weight: 700;
  color: var(--text-primary);
  margin-bottom: 24rpx;
  display: flex;
  align-items: center;
  gap: 12rpx;
}

/* ====== 按钮系统 ====== */
.btn-primary {
  background: var(--gradient-primary);
  color: var(--text-inverse);
  border: none;
  border-radius: 16rpx;
  font-size: 28rpx;
  font-weight: 600;
  height: 88rpx;
  line-height: 88rpx;
  letter-spacing: 2rpx;
  box-shadow: 0 8rpx 24rpx rgba(99, 102, 241, 0.3);
}
.btn-primary::after { border: none; }
.btn-primary:active {
  transform: scale(0.98);
  box-shadow: 0 4rpx 12rpx rgba(99, 102, 241, 0.2);
}

/* ====== 标签系统 ====== */
.tag {
  display: inline-block;
  padding: 6rpx 20rpx;
  border-radius: 24rpx;
  font-size: 22rpx;
  font-weight: 500;
}
.tag-primary { background: var(--indigo-bg); color: var(--indigo); }
.tag-success { background: var(--success-bg); color: var(--success); }
.tag-warning { background: var(--warning-bg); color: var(--warning); }
.tag-danger { background: var(--danger-bg); color: var(--danger); }
.tag-info { background: var(--info-bg); color: var(--info); }

/* ====== 空状态 ====== */
.empty {
  text-align: center;
  padding: 120rpx 60rpx;
}
.empty-icon {
  display: block;
  font-size: 100rpx;
  margin-bottom: 24rpx;
  opacity: 0.6;
}
.empty-text {
  font-size: 28rpx;
  color: var(--text-muted);
  line-height: 1.5;
}

/* ====== 加载动画 ====== */
@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}
.loading-pulse {
  animation: pulse 1.5s ease-in-out infinite;
}
</style>