<template>
  <view class="empty-state">
    <view class="empty-icon">
      <text class="empty-icon-text">{{ iconText }}</text>
    </view>
    <text class="empty-text">{{ text }}</text>
    <text v-if="desc" class="empty-desc">{{ desc }}</text>
    <view v-if="actionText" class="empty-action" @tap="handleAction">
      <text>{{ actionText }}</text>
    </view>
  </view>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    /** 主文案 */
    text?: string
    /** 辅助说明 */
    desc?: string
    /** 图标字符（用 emoji/符号代替图片，避免额外静态资源） */
    iconText?: string
    /** 操作按钮文案，为空时不展示 */
    actionText?: string
  }>(),
  {
    text: '暂无数据',
    desc: '',
    iconText: '📭',
    actionText: ''
  }
)

const emit = defineEmits<{ (e: 'action'): void }>()

function handleAction() {
  emit('action')
}
</script>

<style lang="scss" scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 100rpx 40rpx;

  .empty-icon {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 140rpx;
    height: 140rpx;
    border-radius: 50%;
    background-color: #f2f5fa;
    margin-bottom: 24rpx;

    .empty-icon-text {
      font-size: 56rpx;
      line-height: 1;
    }
  }

  .empty-text {
    font-size: 28rpx;
    color: #6b7688;
  }

  .empty-desc {
    margin-top: 12rpx;
    font-size: 24rpx;
    color: #9aa4b2;
    text-align: center;
    line-height: 1.6;
  }

  .empty-action {
    display: flex;
    align-items: center;
    justify-content: center;
    margin-top: 32rpx;
    padding: 0 40rpx;
    height: 68rpx;
    border-radius: 34rpx;
    background-color: rgba(47, 107, 255, 0.1);
    color: #2f6bff;
    font-size: 26rpx;
  }
}
</style>
