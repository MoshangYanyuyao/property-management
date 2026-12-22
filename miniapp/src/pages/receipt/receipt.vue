<template>
  <view class="page-wrap receipt-page">
    <view v-if="loading" class="loading-block">加载中...</view>

    <EmptyState
      v-else-if="!receipt"
      text="收据不存在"
      desc="收据可能已被作废，请返回账单查看"
      icon-text="🧾"
      action-text="返回账单"
      @action="goBillList"
    />

    <template v-else>
      <view class="receipt-paper">
        <view class="receipt-header">
          <text class="receipt-title">电子收据</text>
          <text class="receipt-en">ELECTRONIC RECEIPT</text>
          <StatusTag text="已缴费" type="success" size="sm" class="receipt-tag" />
        </view>

        <view class="receipt-amount">
          <AmountText :value="receipt.amount" size="xl" color="#1F2733" />
          <text class="amount-cn">{{ receipt.amountCn }}</text>
        </view>

        <view class="dashed-line"></view>

        <view class="receipt-rows">
          <view class="receipt-row">
            <text class="row-label">收据编号</text>
            <text class="row-value">{{ receipt.receiptNo }}</text>
          </view>
          <view class="receipt-row">
            <text class="row-label">业主姓名</text>
            <text class="row-value">{{ receipt.ownerName }}</text>
          </view>
          <view class="receipt-row">
            <text class="row-label">房屋信息</text>
            <text class="row-value">{{ receipt.houseNo }}</text>
          </view>
          <view class="receipt-row">
            <text class="row-label">收费项目</text>
            <text class="row-value">{{ receipt.feeItemName }}</text>
          </view>
          <view class="receipt-row">
            <text class="row-label">账期</text>
            <text class="row-value">{{ formatPeriod(receipt.period) }}</text>
          </view>
          <view class="receipt-row">
            <text class="row-label">收款方式</text>
            <text class="row-value">{{ receipt.payMethodLabel }}</text>
          </view>
          <view class="receipt-row">
            <text class="row-label">收款人</text>
            <text class="row-value">{{ receipt.payee }}</text>
          </view>
          <view class="receipt-row">
            <text class="row-label">缴费时间</text>
            <text class="row-value">{{ formatDate(receipt.payTime, 'YYYY-MM-DD HH:mm:ss') }}</text>
          </view>
          <view class="receipt-row">
            <text class="row-label">支付流水号</text>
            <text class="row-value small">{{ receipt.paymentNo }}</text>
          </view>
        </view>

        <view class="dashed-line"></view>

        <view class="receipt-footer">
          <text class="footer-text">本收据由智慧社区物业管理系统生成，与纸质收据具有同等效力</text>
          <text class="footer-text">打印次数：{{ receipt.printCount || 0 }} 次</text>
        </view>

        <view class="stamp">
          <text class="stamp-text">财务专用章</text>
        </view>
      </view>

      <view class="receipt-tip">
        <text>如需纸质收据，可前往物业服务中心凭收据编号打印。</text>
      </view>

      <view class="action-group">
        <button class="btn-primary action-btn" @tap="handleSave">保存收据</button>
        <button class="btn-ghost action-btn" @tap="handlePrint">打印收据</button>
      </view>
    </template>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import AmountText from '@/components/AmountText.vue'
import EmptyState from '@/components/EmptyState.vue'
import StatusTag from '@/components/StatusTag.vue'
import { getReceipt } from '@/api/receipt'
import type { Receipt } from '@/types'
import { formatDate, formatPeriod } from '@/utils/format'

const receiptId = ref('')
const receipt = ref<Receipt | null>(null)
const loading = ref(true)

onLoad((options) => {
  receiptId.value = String(options?.id || '')
  loadReceipt()
})

async function loadReceipt() {
  if (!receiptId.value) {
    loading.value = false
    return
  }
  loading.value = true
  try {
    receipt.value = await getReceipt(receiptId.value)
  } catch (e) {
    receipt.value = null
  } finally {
    loading.value = false
  }
}

function handleSave() {
  // 演示环境不落本地图片，仅给出保存指引
  uni.showModal({
    title: '保存收据',
    content: '收据已生成，可使用系统截图保存，或在物业服务中心打印纸质收据。',
    showCancel: false,
    confirmText: '我知道了'
  })
}

function handlePrint() {
  uni.showModal({
    title: '打印收据',
    content: '演示环境暂不支持直接连接打印机，请前往物业服务中心凭收据编号打印。',
    showCancel: false,
    confirmText: '我知道了'
  })
}

function goBillList() {
  uni.switchTab({ url: '/pages/bill/list' })
}
</script>

<style lang="scss" scoped>
.receipt-paper {
  position: relative;
  padding: 40rpx 36rpx 56rpx;
  background-color: #ffffff;
  border-radius: 20rpx;
  box-shadow: 0 10rpx 30rpx rgba(31, 39, 51, 0.08);
  overflow: hidden;

  .receipt-header {
    display: flex;
    flex-direction: column;
    align-items: center;

    .receipt-title {
      font-size: 36rpx;
      font-weight: 700;
      color: #1f2733;
      letter-spacing: 4rpx;
    }

    .receipt-en {
      margin-top: 8rpx;
      font-size: 18rpx;
      color: #b3bcc9;
      letter-spacing: 2rpx;
    }

    .receipt-tag {
      margin-top: 16rpx;
    }
  }

  .receipt-amount {
    margin: 36rpx 0 28rpx;
    display: flex;
    flex-direction: column;
    align-items: center;

    .amount-cn {
      margin-top: 12rpx;
      font-size: 22rpx;
      color: #6b7688;
    }
  }

  .dashed-line {
    height: 0;
    border-top: 1rpx dashed #dfe5ef;
    margin: 8rpx 0;
  }

  .receipt-rows {
    padding: 16rpx 0;

    .receipt-row {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      padding: 12rpx 0;

      .row-label {
        font-size: 24rpx;
        color: #9aa4b2;
        flex-shrink: 0;
      }

      .row-value {
        font-size: 24rpx;
        color: #1f2733;
        text-align: right;
        margin-left: 24rpx;
        word-break: break-all;

        &.small {
          font-size: 22rpx;
          color: #6b7688;
        }
      }
    }
  }

  .receipt-footer {
    padding-top: 20rpx;
    display: flex;
    flex-direction: column;
    align-items: center;

    .footer-text {
      font-size: 20rpx;
      color: #b3bcc9;
      line-height: 1.8;
      text-align: center;
    }
  }

  .stamp {
    position: absolute;
    right: 40rpx;
    bottom: 48rpx;
    width: 150rpx;
    height: 150rpx;
    border-radius: 50%;
    border: 3rpx solid rgba(239, 68, 68, 0.35);
    display: flex;
    align-items: center;
    justify-content: center;
    transform: rotate(-12deg);

    .stamp-text {
      font-size: 22rpx;
      color: rgba(239, 68, 68, 0.55);
      font-weight: 600;
      letter-spacing: 2rpx;
    }
  }
}

.receipt-tip {
  margin-top: 24rpx;
  padding: 0 8rpx;
  font-size: 22rpx;
  color: #9aa4b2;
  line-height: 1.7;
}

.action-group {
  margin-top: 48rpx;

  .action-btn {
    width: 100%;
    height: 84rpx;
    margin-bottom: 20rpx;
  }
}
</style>
