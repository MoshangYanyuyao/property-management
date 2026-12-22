<template>
  <view class="page-wrap pay-page">
    <view v-if="loading" class="loading-block">加载中...</view>

    <template v-else>
      <!-- 支付结果 -->
      <view v-if="payStatus === 'success'" class="result-card">
        <view class="result-icon">✓</view>
        <text class="result-title">支付成功</text>
        <AmountText :value="paidAmount" size="xl" color="#1F2733" />
        <text class="result-desc">支付时间：{{ paidTime }}</text>

        <view class="result-actions">
          <button class="btn-primary result-btn" @tap="goReceipt">查看电子收据</button>
          <button class="btn-ghost result-btn" @tap="goBillList">返回账单列表</button>
        </view>
      </view>

      <view v-else-if="payStatus === 'fail'" class="result-card">
        <view class="result-icon fail">!</view>
        <text class="result-title">支付失败</text>
        <text class="result-desc">{{ errorMessage || '支付过程中出现问题，请稍后重试' }}</text>
        <view class="result-actions">
          <button class="btn-primary result-btn" @tap="handlePay">重新支付</button>
          <button class="btn-ghost result-btn" @tap="goBillList">返回账单列表</button>
        </view>
      </view>

      <!-- 支付确认 -->
      <template v-else>
        <view class="amount-card">
          <text class="amount-label">支付金额（元）</text>
          <AmountText :value="payAmount" size="xl" color="#FFFFFF" />
          <text class="amount-tip">{{ bill ? `${bill.feeItemName} · ${formatPeriod(bill.period)}` : '在线缴费' }}</text>
        </view>

        <view class="card">
          <view class="card-title"><text>账单信息</text></view>
          <view class="info-row">
            <text class="info-label">房屋</text>
            <text class="info-value">{{ bill?.houseNo || '--' }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">账单编号</text>
            <text class="info-value">{{ bill?.billNo || '--' }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">账期</text>
            <text class="info-value">{{ formatPeriod(bill?.period) }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">应缴金额</text>
            <text class="info-value">¥{{ formatAmount(bill?.receivableAmount) }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">已缴金额</text>
            <text class="info-value">¥{{ formatAmount(bill?.paidAmount) }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">本次支付</text>
            <text class="info-value emphasis">¥{{ formatAmount(payAmount) }}</text>
          </view>
        </view>

        <view class="card">
          <view class="card-title"><text>支付方式</text></view>
          <view class="pay-method">
            <view class="method-left">
              <view class="method-icon">微</view>
              <view class="method-info">
                <text class="method-name">微信支付</text>
                <text class="method-desc">演示环境使用模拟支付回调</text>
              </view>
            </view>
            <view class="method-radio checked">
              <text class="radio-dot"></text>
            </view>
          </view>
        </view>

        <view class="pay-tip">
          <text>
            点击“确认支付”后将创建在线支付订单，并调用模拟微信支付回调完成缴费闭环，缴费成功后自动生成电子收据。
          </text>
        </view>

        <view class="bottom-placeholder"></view>
        <view class="bottom-bar">
          <view class="bottom-amount">
            <text class="bottom-label">支付</text>
            <AmountText :value="payAmount" size="md" color="#2F6BFF" />
          </view>
          <button class="btn-primary bottom-btn" :disabled="paying" @tap="handlePay">
            {{ paying ? '支付处理中...' : '确认支付' }}
          </button>
        </view>
      </template>
    </template>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import AmountText from '@/components/AmountText.vue'
import { getBillDetail } from '@/api/bill'
import { createOnlinePayment, mockPayCallback } from '@/api/payment'
import type { BillDetail } from '@/types'
import { formatAmount, formatDate, formatPeriod } from '@/utils/format'

const billId = ref('')
const payAmount = ref(0)
const paidAmount = ref(0)
const paidTime = ref('')
const receiptId = ref<number | null>(null)
const bill = ref<BillDetail | null>(null)
const loading = ref(true)
const paying = ref(false)
const payStatus = ref<'idle' | 'success' | 'fail'>('idle')
const errorMessage = ref('')

onLoad((options) => {
  billId.value = String(options?.billId || '')
  payAmount.value = Number(options?.amount || 0)
  loadBill()
})

async function loadBill() {
  if (!billId.value) {
    loading.value = false
    return
  }
  loading.value = true
  try {
    const detail = await getBillDetail(billId.value)
    bill.value = detail
    if (!payAmount.value && detail) {
      payAmount.value = Number(detail.pendingAmount || 0)
    }
  } catch (e) {
    bill.value = null
  } finally {
    loading.value = false
  }
}

function handlePay() {
  if (paying.value) return
  if (!billId.value || payAmount.value <= 0) {
    uni.showToast({ title: '支付金额异常', icon: 'none' })
    return
  }
  uni.showModal({
    title: '确认支付',
    content: `本次支付 ¥${formatAmount(payAmount.value)}，是否继续？`,
    confirmText: '确认支付',
    success: (res) => {
      if (res.confirm) doPay()
    }
  })
}

async function doPay() {
  paying.value = true
  payStatus.value = 'idle'
  errorMessage.value = ''
  try {
    // 1. 创建在线支付订单
    const order = await createOnlinePayment(Number(billId.value), payAmount.value)

    // 2. 模拟微信支付回调，完成支付闭环
    const callbackTime = formatDate(new Date(), 'YYYY-MM-DD HH:mm:ss')
    const result = await mockPayCallback(order.paymentNo, payAmount.value, callbackTime)

    paidAmount.value = Number(order.amount || payAmount.value)
    paidTime.value = callbackTime
    receiptId.value = result?.receiptId ?? null
    payStatus.value = 'success'
  } catch (e: any) {
    errorMessage.value = e?.message || '支付失败，请稍后重试'
    payStatus.value = 'fail'
  } finally {
    paying.value = false
  }
}

function goReceipt() {
  if (!receiptId.value) {
    uni.showToast({ title: '收据生成中，请稍后在账单详情查看', icon: 'none' })
    return
  }
  uni.redirectTo({ url: `/pages/receipt/receipt?id=${receiptId.value}` })
}

function goBillList() {
  uni.switchTab({ url: '/pages/bill/list' })
}
</script>

<style lang="scss" scoped>
.pay-page {
  padding-bottom: 40rpx;
}

.amount-card {
  padding: 44rpx 32rpx;
  border-radius: 28rpx;
  background: linear-gradient(140deg, #2f6bff 0%, #4d8bff 60%, #6fa3ff 100%);
  box-shadow: 0 12rpx 32rpx rgba(47, 107, 255, 0.24);
  color: #ffffff;
  display: flex;
  flex-direction: column;
  align-items: center;

  .amount-label {
    font-size: 24rpx;
    color: rgba(255, 255, 255, 0.8);
    margin-bottom: 16rpx;
  }

  .amount-tip {
    margin-top: 20rpx;
    font-size: 22rpx;
    color: rgba(255, 255, 255, 0.82);
  }
}

.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14rpx 0;

  .info-label {
    font-size: 26rpx;
    color: #6b7688;
  }

  .info-value {
    font-size: 26rpx;
    color: #1f2733;

    &.emphasis {
      color: #2f6bff;
      font-weight: 600;
    }
  }
}

.pay-method {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8rpx 0;

  .method-left {
    display: flex;
    align-items: center;

    .method-icon {
      width: 72rpx;
      height: 72rpx;
      border-radius: 20rpx;
      background-color: #e8f7ee;
      color: #07c160;
      font-size: 32rpx;
      font-weight: 700;
      display: flex;
      align-items: center;
      justify-content: center;
    }

    .method-info {
      margin-left: 20rpx;
      display: flex;
      flex-direction: column;

      .method-name {
        font-size: 28rpx;
        color: #1f2733;
        font-weight: 500;
      }

      .method-desc {
        margin-top: 6rpx;
        font-size: 22rpx;
        color: #9aa4b2;
      }
    }
  }

  .method-radio {
    width: 40rpx;
    height: 40rpx;
    border-radius: 50%;
    border: 2rpx solid #dfe5ef;
    display: flex;
    align-items: center;
    justify-content: center;

    &.checked {
      border-color: #2f6bff;
    }

    &.checked .radio-dot {
      width: 22rpx;
      height: 22rpx;
      border-radius: 50%;
      background-color: #2f6bff;
    }
  }
}

.pay-tip {
  margin-top: 24rpx;
  padding: 0 8rpx;
  font-size: 22rpx;
  color: #9aa4b2;
  line-height: 1.7;
}

.bottom-placeholder {
  height: 140rpx;
}

.bottom-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20rpx 32rpx calc(20rpx + env(safe-area-inset-bottom));
  background-color: #ffffff;
  box-shadow: 0 -6rpx 20rpx rgba(31, 39, 51, 0.06);

  .bottom-amount {
    display: flex;
    align-items: baseline;

    .bottom-label {
      font-size: 24rpx;
      color: #6b7688;
      margin-right: 10rpx;
    }
  }

  .bottom-btn {
    width: 320rpx;
    height: 80rpx;
  }
}

.result-card {
  margin-top: 40rpx;
  padding: 60rpx 40rpx;
  background-color: #ffffff;
  border-radius: 28rpx;
  box-shadow: 0 8rpx 24rpx rgba(31, 39, 51, 0.06);
  display: flex;
  flex-direction: column;
  align-items: center;

  .result-icon {
    width: 120rpx;
    height: 120rpx;
    border-radius: 50%;
    background-color: rgba(22, 163, 74, 0.12);
    color: #16a34a;
    font-size: 60rpx;
    font-weight: 700;
    display: flex;
    align-items: center;
    justify-content: center;
    margin-bottom: 28rpx;

    &.fail {
      background-color: rgba(239, 68, 68, 0.12);
      color: #ef4444;
    }
  }

  .result-title {
    font-size: 34rpx;
    font-weight: 700;
    color: #1f2733;
    margin-bottom: 20rpx;
  }

  .result-desc {
    margin-top: 20rpx;
    font-size: 24rpx;
    color: #9aa4b2;
    text-align: center;
    line-height: 1.6;
  }

  .result-actions {
    width: 100%;
    margin-top: 48rpx;

    .result-btn {
      width: 100%;
      height: 84rpx;
      margin-bottom: 20rpx;
    }
  }
}
</style>
