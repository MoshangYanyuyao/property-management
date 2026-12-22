<template>
  <text class="status-tag" :class="[`is-${tagType}`, `size-${size}`]">{{ text }}</text>
</template>

<script setup lang="ts">
import { computed } from 'vue'

type TagType = 'primary' | 'success' | 'warning' | 'danger' | 'info'

const props = withDefaults(
  defineProps<{
    /** 标签文案 */
    text?: string
    /** 主题色 */
    type?: TagType
    /** 尺寸 */
    size?: 'sm' | 'md'
  }>(),
  {
    text: '',
    type: 'info',
    size: 'md'
  }
)

const tagType = computed<TagType>(() => props.type || 'info')
</script>

<style lang="scss" scoped>
.status-tag {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 999rpx;
  padding: 0 16rpx;
  font-size: 22rpx;
  line-height: 36rpx;
  white-space: nowrap;

  &.size-md {
    padding: 0 20rpx;
    font-size: 24rpx;
    line-height: 44rpx;
  }

  &.is-primary {
    color: #2f6bff;
    background-color: rgba(47, 107, 255, 0.1);
  }

  &.is-success {
    color: #16a34a;
    background-color: rgba(22, 163, 74, 0.1);
  }

  &.is-warning {
    color: #d97706;
    background-color: rgba(245, 158, 11, 0.14);
  }

  &.is-danger {
    color: #ef4444;
    background-color: rgba(239, 68, 68, 0.1);
  }

  &.is-info {
    color: #6b7688;
    background-color: rgba(107, 118, 136, 0.1);
  }
}
</style>
