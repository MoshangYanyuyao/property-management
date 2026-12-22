<script setup lang="ts">
import { onLaunch, onShow } from '@dcloudio/uni-app'
import { initUserState } from '@/store/user'

onLaunch(() => {
  // 从本地存储恢复登录态（token / 用户信息 / 房屋缓存）
  initUserState()
})

onShow(() => {
  // 小程序回到前台时同步一次登录态，避免多端登录后 token 失效
  initUserState()
})
</script>

<style>
page {
  background-color: #f5f7fb;
  color: #1f2733;
  font-size: 28rpx;
  font-family: -apple-system, BlinkMacSystemFont, 'Helvetica Neue', 'PingFang SC', 'Microsoft YaHei', sans-serif;
}

view,
text,
button,
input,
textarea,
scroll-view {
  box-sizing: border-box;
}

/* 通用页面容器 */
.page-wrap {
  min-height: 100vh;
  padding: 24rpx;
}

/* 通用卡片 */
.card {
  background-color: #ffffff;
  border-radius: 24rpx;
  padding: 28rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 39, 51, 0.04);
}

.card + .card {
  margin-top: 24rpx;
}

.card-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 30rpx;
  font-weight: 600;
  color: #1f2733;
  margin-bottom: 20rpx;
}

.card-title .more {
  font-size: 24rpx;
  font-weight: 400;
  color: #9aa4b2;
}

/* 通用文本 */
.text-sub {
  font-size: 24rpx;
  color: #6b7688;
}

.text-light {
  font-size: 24rpx;
  color: #9aa4b2;
}

.divider {
  height: 1rpx;
  background-color: #eef1f6;
  margin: 20rpx 0;
}

/* 通用按钮 */
.btn-primary {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 88rpx;
  line-height: 1;
  border-radius: 44rpx;
  background: linear-gradient(135deg, #2f6bff, #4d8bff);
  color: #ffffff;
  font-size: 30rpx;
  font-weight: 600;
  border: none;
}

.btn-primary::after {
  border: none;
}

.btn-primary[disabled] {
  opacity: 0.55;
  background: linear-gradient(135deg, #2f6bff, #4d8bff);
  color: #ffffff;
}

.btn-ghost {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 80rpx;
  border-radius: 40rpx;
  border: 1rpx solid #2f6bff;
  color: #2f6bff;
  font-size: 28rpx;
  background-color: #ffffff;
}

/* 加载与空态占位 */
.loading-block {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 60rpx 0;
  font-size: 26rpx;
  color: #9aa4b2;
}

.safe-bottom {
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
}
</style>
