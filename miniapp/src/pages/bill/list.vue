<template>
  <view class="page-wrap bill-page">
    <!-- 状态筛选 -->
    <view class="filter-bar">
      <view
        v-for="tab in statusTabs"
        :key="tab.value"
        class="filter-item"
        :class="{ active: activeStatus === tab.value }"
        @tap="handleStatusChange(tab.value)"
      >
        <text>{{ tab.label }}</text>
      </view>
    </view>

    <!-- 汇总条 -->
    <view class="summary-strip">
      <text class="summary-text">共 {{ total }} 笔账单</text>
      <text class="summary-amount">待缴合计 ¥{{ formatAmount(pendingTotal) }}</text>
    </view>

    <view v-if="loading && !bills.length" class="skeleton-wrap">
      <view v-for="i in 3" :key="i" class="skeleton-card">
        <view class="skeleton-line w60"></view>
        <view class="skeleton-line w40"></view>
        <view class="skeleton-line w30"></view>
      </view>
    </view>

    <EmptyState
      v-else-if="!bills.length"
      text="暂无账单"
      desc="当前筛选条件下没有账单记录"
      icon-text="🧾"
      :action-text="activeStatus ? '查看全部账单' : ''"
      @action="handleStatusChange('')"
    />

    <template v-else>
      <view v-for="group in billGroups" :key="group.period || 'unknown'" class="period-group">
        <view class="period-head">
          <text class="period-label">{{ formatPeriod(group.period) }}</text>
          <text class="period-total">应缴 ¥{{ formatAmount(group.total) }}</text>
        </view>

        <view
          v-for="bill in group.bills"
          :key="bill.id"
          class="card bill-card"
          @tap="goDetail(bill.id)"
        >
          <view class="bill-top">
            <view class="bill-title-wrap">
              <text class="bill-title">{{ bill.feeItemName || '物业费' }}</text>
              <StatusTag
                :text="billStatusText(bill.status, bill.statusLabel)"
                :type="billStatusTagType(bill.status)"
                size="sm"
              />
            </view>
            <AmountText :value="bill.pendingAmount > 0 ? bill.pendingAmount : bill.receivableAmount" size="md" />
          </view>

          <view class="bill-meta">
            <text class="meta-item">{{ bill.houseNo }}</text>
            <text class="meta-item">账单号 {{ bill.billNo }}</text>
          </view>

          <view class="bill-bottom">
            <view class="bill-progress">
              <text class="progress-text">
                应缴 ¥{{ formatAmount(bill.receivableAmount) }} · 已缴 ¥{{ formatAmount(bill.paidAmount) }}
              </text>
              <text class="due-text">应缴截止 {{ formatDate(bill.dueDate) || '--' }}</text>
            </view>
            <view v-if="isPayable(bill)" class="pay-btn" @tap.stop="goPay(bill)">
              <text>去缴费</text>
            </view>
            <view v-else class="detail-btn" @tap.stop="goDetail(bill.id)">
              <text>查看详情</text>
            </view>
          </view>
        </view>
      </view>

      <view class="load-more">
        <text>{{ loadMoreText }}</text>
      </view>
    </template>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app'
import AmountText from '@/components/AmountText.vue'
import EmptyState from '@/components/EmptyState.vue'
import StatusTag from '@/components/StatusTag.vue'
import { getBillList } from '@/api/bill'
import { ensureLogin } from '@/store/user'
import { PAGE_SIZE } from '@/config'
import type { Bill } from '@/types'
import {
  billStatusTagType,
  billStatusText,
  formatAmount,
  formatDate,
  formatPeriod
} from '@/utils/format'

const statusTabs = [
  { label: '全部', value: '' },
  { label: '待缴费', value: 'UNPAID' },
  { label: '部分缴费', value: 'PARTIAL' },
  { label: '已缴费', value: 'PAID' }
]

const activeStatus = ref('')
const bills = ref<Bill[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const loadingMore = ref(false)
const finished = ref(false)

const pendingTotal = computed(() =>
  bills.value
    .filter((item) => Number(item.pendingAmount) > 0)
    .reduce((sum, item) => sum + Number(item.pendingAmount || 0), 0)
)

/** 按账期分组展示 */
const billGroups = computed(() => {
  const map = new Map<string, Bill[]>()
  bills.value.forEach((bill) => {
    const key = bill.period || ''
    if (!map.has(key)) map.set(key, [])
    map.get(key)!.push(bill)
  })
  return Array.from(map.entries())
    .sort((a, b) => (a[0] < b[0] ? 1 : -1))
    .map(([period, list]) => ({
      period,
      bills: list,
      total: list.reduce((sum, item) => sum + Number(item.receivableAmount || 0), 0)
    }))
})

const loadMoreText = computed(() => {
  if (loadingMore.value) return '加载中...'
  if (finished.value) return '没有更多账单了'
  return '上拉加载更多'
})

onShow(() => {
  if (!ensureLogin()) return
  refresh()
})

onPullDownRefresh(async () => {
  await refresh()
  uni.stopPullDownRefresh()
})

onReachBottom(() => {
  if (finished.value || loadingMore.value) return
  loadList(false)
})

async function refresh() {
  page.value = 1
  finished.value = false
  await loadList(true)
}

async function loadList(reset: boolean) {
  if (reset) {
    loading.value = true
  } else {
    loadingMore.value = true
  }
  try {
    const result = await getBillList({
      status: activeStatus.value || undefined,
      page: page.value,
      size: PAGE_SIZE
    })
    const records = result?.records || []
    total.value = result?.total || 0
    bills.value = reset ? records : [...bills.value, ...records]
    finished.value = bills.value.length >= total.value || records.length === 0
    if (!finished.value) page.value += 1
  } catch (e) {
    // 请求层已提示
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

function handleStatusChange(value: string) {
  if (activeStatus.value === value) return
  activeStatus.value = value
  bills.value = []
  refresh()
}

function isPayable(bill: Bill): boolean {
  return (bill.status === 'UNPAID' || bill.status === 'PARTIAL') && Number(bill.pendingAmount) > 0
}

function goDetail(id: number) {
  uni.navigateTo({ url: `/pages/bill/detail?id=${id}` })
}

function goPay(bill: Bill) {
  uni.navigateTo({
    url: `/pages/pay/pay?billId=${bill.id}&amount=${bill.pendingAmount}`
  })
}
</script>

<style lang="scss" scoped>
.bill-page {
  padding-bottom: 40rpx;
}

.filter-bar {
  display: flex;
  padding: 8rpx;
  background-color: #ffffff;
  border-radius: 20rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 39, 51, 0.04);

  .filter-item {
    flex: 1;
    height: 68rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 16rpx;
    font-size: 26rpx;
    color: #6b7688;
    transition: all 0.2s;

    &.active {
      background-color: rgba(47, 107, 255, 0.1);
      color: #2f6bff;
      font-weight: 600;
    }
  }
}

.summary-strip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20rpx 8rpx 8rpx;

  .summary-text {
    font-size: 24rpx;
    color: #9aa4b2;
  }

  .summary-amount {
    font-size: 24rpx;
    color: #2f6bff;
    font-weight: 600;
  }
}

.period-group {
  margin-top: 24rpx;

  .period-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 0 8rpx 12rpx;

    .period-label {
      font-size: 28rpx;
      font-weight: 600;
      color: #1f2733;
    }

    .period-total {
      font-size: 22rpx;
      color: #9aa4b2;
    }
  }
}

.bill-card {
  margin-bottom: 20rpx;
  padding: 24rpx 28rpx;

  .bill-top {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;

    .bill-title-wrap {
      display: flex;
      align-items: center;

      .bill-title {
        font-size: 28rpx;
        font-weight: 600;
        color: #1f2733;
        margin-right: 12rpx;
      }
    }
  }

  .bill-meta {
    margin-top: 12rpx;
    display: flex;
    flex-direction: column;

    .meta-item {
      font-size: 22rpx;
      color: #9aa4b2;
      line-height: 1.7;
    }
  }

  .bill-bottom {
    margin-top: 18rpx;
    padding-top: 18rpx;
    border-top: 1rpx dashed #eef1f6;
    display: flex;
    align-items: center;
    justify-content: space-between;

    .bill-progress {
      display: flex;
      flex-direction: column;
      flex: 1;
      min-width: 0;

      .progress-text {
        font-size: 22rpx;
        color: #6b7688;
      }

      .due-text {
        margin-top: 6rpx;
        font-size: 22rpx;
        color: #9aa4b2;
      }
    }

    .pay-btn {
      flex-shrink: 0;
      margin-left: 20rpx;
      padding: 0 32rpx;
      height: 60rpx;
      border-radius: 30rpx;
      background: linear-gradient(135deg, #2f6bff, #4d8bff);
      color: #ffffff;
      font-size: 24rpx;
      font-weight: 600;
      display: flex;
      align-items: center;
      justify-content: center;
    }

    .detail-btn {
      flex-shrink: 0;
      margin-left: 20rpx;
      padding: 0 28rpx;
      height: 60rpx;
      border-radius: 30rpx;
      border: 1rpx solid #dfe5ef;
      color: #6b7688;
      font-size: 24rpx;
      display: flex;
      align-items: center;
      justify-content: center;
    }
  }
}

.load-more {
  padding: 24rpx 0;
  text-align: center;
  font-size: 22rpx;
  color: #b3bcc9;
}

.skeleton-wrap {
  .skeleton-card {
    background-color: #ffffff;
    border-radius: 24rpx;
    padding: 32rpx 28rpx;
    margin-bottom: 20rpx;

    .skeleton-line {
      height: 24rpx;
      border-radius: 12rpx;
      background-color: #f0f3f9;
      margin-bottom: 18rpx;

      &.w60 {
        width: 60%;
      }

      &.w40 {
        width: 40%;
      }

      &.w30 {
        width: 30%;
        margin-bottom: 0;
      }
    }
  }
}
</style>
