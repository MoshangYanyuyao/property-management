<template>
  <view class="amount-text" :class="[`size-${size}`, { 'is-bold': bold }]" :style="{ color }">
    <text v-if="showPrefix" class="amount-symbol">{{ symbol }}</text>
    <text class="amount-int">{{ amountParts.int }}</text>
    <text class="amount-decimal">.{{ amountParts.decimal }}</text>
    <text v-if="suffix" class="amount-suffix">{{ suffix }}</text>
  </view>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { splitAmount } from '@/utils/format'

const props = withDefaults(
  defineProps<{
    /** 金额数值 */
    value?: number | string | null
    /** 尺寸 */
    size?: 'sm' | 'md' | 'lg' | 'xl'
    /** 颜色 */
    color?: string
    /** 货币符号 */
    symbol?: string
    showPrefix?: boolean
    /** 后缀，如 "元" */
    suffix?: string
    bold?: boolean
  }>(),
  {
    value: 0,
    size: 'md',
    color: '#1F2733',
    symbol: '¥',
    showPrefix: true,
    suffix: '',
    bold: true
  }
)

const amountParts = computed(() => splitAmount(props.value))
</script>

<style lang="scss" scoped>
.amount-text {
  display: inline-flex;
  align-items: baseline;
  font-weight: 500;
  line-height: 1.1;

  &.is-bold {
    font-weight: 700;
  }

  .amount-symbol {
    font-size: 0.7em;
    margin-right: 4rpx;
  }

  .amount-decimal {
    font-size: 0.72em;
    margin-left: 2rpx;
  }

  .amount-suffix {
    font-size: 0.55em;
    margin-left: 6rpx;
    font-weight: 400;
  }

  &.size-sm {
    font-size: 30rpx;
  }

  &.size-md {
    font-size: 40rpx;
  }

  &.size-lg {
    font-size: 52rpx;
  }

  &.size-xl {
    font-size: 68rpx;
  }
}
</style>
