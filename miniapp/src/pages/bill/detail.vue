<template>
  <view class="page-wrap detail-page">
    <view v-if="loading" class="loading-block">加载中...</view>

    <EmptyState
      v-else-if="!bill"
      text="账单不存在"
      desc="该账单可能已被删除或作废"
      icon-text="🧾"
      action-text="返回列表"
      @action="goBack"
    />

    <template v-else>
      <!-- 金额概览 -->
      <view class="amount-card">
        <view class="amount-head">
          <text class="fee-name">{{ bill.feeItemName || '物业费' }}</text>
          <StatusTag
            :text="billStatusText(bill.status, bill.statusLabel)"
            :type="billStatusTagType(bill.status)"
            size="sm"
          />
        </view>
        <text class="amount-label">待缴金额（元）</text>
        <AmountText :value="bill.pendingAmount" size="xl" color="#FFFFFF" />
        <view class="amount-meta">
          <text class="meta-text">账期 {{ formatPeriod(bill.period) }}</text>
          <text class="meta-text">应缴截止 {{ formatDate(bill.dueDate) || '--' }}</text>
        </view>
      </view>

      <!-- 账单信息 -->
      <view class="card">
        <view class="card-title"><text>账单信息</text></view>
        <view class="info-row">
          <text class="info-label">账单编号</text>
          <text class="info-value">{{ bill.billNo }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">房屋</text>
          <text class="info-value">{{ bill.houseNo }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">收费项目</text>
          <text class="info-value">{{ bill.feeItemName }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">应收金额</text>
          <text class="info-value">¥{{ formatAmount(bill.receivableAmount) }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">已缴金额</text>
          <text class="info-value">¥{{ formatAmount(bill.paidAmount) }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">滞纳金</text>
          <text class="info-value">¥{{ formatAmount(bill.lateFee) }}</text>
        </view>
        <view v-if="Number(bill.discountAmount) > 0" class="info-row">
          <text class="info-label">减免金额</text>
          <text class="info-value">-¥{{ formatAmount(bill.discountAmount) }}</text>
        </view>
        <view v-if="bill.remark" class="info-row">
          <text class="info-label">备注</text>
          <text class="info-value">{{ bill.remark }}</text>
        </view>
      </view>

      <!-- 收费项目明细 -->
      <view class="card">
        <view class="card-title">
          <text>收费明细</text>
          <text class="more">{{ details.length }} 项</text>
        </view>

        <view v-if="!details.length" class="empty-inline">暂无收费明细</view>
        <view v-for="(item, index) in details" :key="index" class="detail-item">
          <view class="detail-main">
            <view class="detail-head">
              <text class="detail-name">{{ item.itemName }}</text>
              <text class="detail-amount">¥{{ formatAmount(item.amount) }}</text>
            </view>
            <text class="detail-calc">
              {{ item.quantity }} × ¥{{ formatAmount(item.unitPrice) }}
              <text v-if="item.calcDesc"> · {{ item.calcDesc }}</text>
            </text>
            <view class="detail-tags">
              <text v-if="item.sourceLabel" class="source-tag">{{ item.sourceLabel }}</text>
              <text v-if="item.sourceNo" class="source-no">{{ item.sourceNo }}</text>
            </view>
          </view>
        </view>
      </view>

      <!-- 缴费记录 -->
      <view class="card">
        <view class="card-title">
          <text>缴费记录</text>
          <text class="more">{{ payments.length }} 笔</text>
        </view>

        <view v-if="!payments.length" class="empty-inline">暂无缴费记录</view>
        <view
          v-for="(item, index) in payments"
          :key="index"
          class="payment-item"
          @tap="goReceipt(item)"
        >
          <view class="payment-main">
            <text class="payment-no">{{ item.paymentNo }}</text>
            <text class="payment-sub">{{ item.payMethodLabel }} · {{ formatDate(item.payTime, 'YYYY-MM-DD HH:mm') }}</text>
          </view>
          <view class="payment-right">
            <text class="payment-amount">¥{{ formatAmount(item.amount) }}</text>
            <text v-if="item.receiptId" class="payment-link">查看收据 ›</text>
          </view>
        </view>
      </view>

      <!-- 关联工单 -->
      <view v-if="bill.repairOrderNo" class="card link-card" @tap="goRepair">
        <view class="link-left">
          <text class="link-label">关联报修工单</text>
          <text class="link-value">{{ bill.repairOrderNo }}</text>
        </view>
        <text class="link-arrow">›</text>
      </view>

      <view class="bottom-placeholder"></view>

      <!-- 底部操作栏 -->
      <view class="bottom-bar">
        <view class="bottom-amount">
          <text class="bottom-label">待缴</text>
          <AmountText :value="bill.pendingAmount" size="md" color="#2F6BFF" />
        </view>
        <button v-if="payable" class="btn-primary bottom-btn" @tap="goPay">去缴费</button>
        <button v-else class="btn-ghost bottom-btn" disabled>无需缴费</button>
      </view>
    </template>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import AmountText from '@/components/AmountText.vue'
import EmptyState from '@/components/EmptyState.vue'
import StatusTag from '@/components/StatusTag.vue'
import { getBillDetail } from '@/api/bill'
import type { BillDetail, BillPayment } from '@/types'
import {
  billStatusTagType,
  billStatusText,
  formatAmount,
  formatDate,
  formatPeriod
} from '@/utils/format'

const billId = ref('')
const bill = ref<BillDetail | null>(null)
const loading = ref(true)

const details = computed(() => bill.value?.details || [])
const payments = computed(() => bill.value?.payments || [])
const payable = computed(
  () =>
    !!bill.value &&
    (bill.value.status === 'UNPAID' || bill.value.status === 'PARTIAL') &&
    Number(bill.value.pendingAmount) > 0
)

onLoad((options) => {
  billId.value = String(options?.id || '')
  loadDetail()
})

async function loadDetail() {
  if (!billId.value) {
    loading.value = false
    return
  }
  loading.value = true
  try {
    bill.value = await getBillDetail(billId.value)
  } catch (e) {
    bill.value = null
  } finally {
    loading.value = false
  }
}

function goBack() {
  uni.navigateBack()
}

function goPay() {
  if (!bill.value) return
  uni.navigateTo({
    url: `/pages/pay/pay?billId=${bill.value.id}&amount=${bill.value.pendingAmount}`
  })
}

function goReceipt(payment: BillPayment) {
  if (!payment.receiptId) {
    uni.showToast({ title: '该笔缴费暂无收据', icon: 'none' })
    return
  }
  uni.navigateTo({ url: `/pages/receipt/receipt?id=${payment.receiptId}` })
}

function goRepair() {
  if (!bill.value?.repairOrderId) return
  uni.navigateTo({ url: `/pages/repair/detail?id=${bill.value.repairOrderId}` })
}
</script>

<style lang="scss" scoped>
.detail-page {
  padding-bottom: 40rpx;
}

.amount-card {
  padding: 32rpx;
  border-radius: 28rpx;
  background: linear-gradient(140deg, #2f6bff 0%, #4d8bff 60%, #6fa3ff 100%);
  box-shadow: 0 12rpx 32rpx rgba(47, 107, 255, 0.24);
  color: #ffffff;

  .amount-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 28rpx;

    .fee-name {
      font-size: 30rpx;
      font-weight: 600;
    }
  }

  .amount-label {
    display: block;
    font-size: 24rpx;
    color: rgba(255, 255, 255, 0.8);
    margin-bottom: 12rpx;
  }

  .amount-meta {
    margin-top: 28rpx;
    display: flex;
    align-items: center;
    justify-content: space-between;

    .meta-text {
      font-size: 22rpx;
      color: rgba(255, 255, 255, 0.82);
    }
  }
}

.info-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 14rpx 0;

  .info-label {
    font-size: 26rpx;
    color: #6b7688;
    flex-shrink: 0;
  }

  .info-value {
    font-size: 26rpx;
    color: #1f2733;
    text-align: right;
    margin-left: 24rpx;
    word-break: break-all;
  }
}

.empty-inline {
  padding: 32rpx 0;
  text-align: center;
  font-size: 24rpx;
  color: #b3bcc9;
}

.detail-item {
  padding: 20rpx 0;
  border-bottom: 1rpx dashed #eef1f6;

  &:last-child {
    border-bottom: none;
    padding-bottom: 0;
  }

  .detail-head {
    display: flex;
    align-items: center;
    justify-content: space-between;

    .detail-name {
      font-size: 26rpx;
      color: #1f2733;
      font-weight: 500;
    }

    .detail-amount {
      font-size: 26rpx;
      color: #1f2733;
      font-weight: 600;
    }
  }

  .detail-calc {
    display: block;
    margin-top: 8rpx;
    font-size: 22rpx;
    color: #9aa4b2;
  }

  .detail-tags {
    margin-top: 10rpx;
    display: flex;
    align-items: center;

    .source-tag {
      padding: 2rpx 12rpx;
      border-radius: 8rpx;
      background-color: #f2f6ff;
      color: #2f6bff;
      font-size: 20rpx;
      margin-right: 10rpx;
    }

    .source-no {
      font-size: 20rpx;
      color: #b3bcc9;
    }
  }
}

.payment-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18rpx 0;
  border-bottom: 1rpx solid #f2f5fa;

  &:last-child {
    border-bottom: none;
    padding-bottom: 0;
  }

  .payment-main {
    display: flex;
    flex-direction: column;
    flex: 1;
    min-width: 0;

    .payment-no {
      font-size: 24rpx;
      color: #1f2733;
    }

    .payment-sub {
      margin-top: 6rpx;
      font-size: 22rpx;
      color: #9aa4b2;
    }
  }

  .payment-right {
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    margin-left: 20rpx;

    .payment-amount {
      font-size: 26rpx;
      font-weight: 600;
      color: #16a34a;
    }

    .payment-link {
      margin-top: 6rpx;
      font-size: 20rpx;
      color: #2f6bff;
    }
  }
}

.link-card {
  display: flex;
  align-items: center;
  justify-content: space-between;

  .link-left {
    display: flex;
    flex-direction: column;

    .link-label {
      font-size: 24rpx;
      color: #9aa4b2;
    }

    .link-value {
      margin-top: 8rpx;
      font-size: 26rpx;
      color: #1f2733;
      font-weight: 500;
    }
  }

  .link-arrow {
    font-size: 32rpx;
    color: #c9d1de;
  }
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
</style>
