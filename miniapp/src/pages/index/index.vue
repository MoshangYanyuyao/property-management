<template>
  <view class="page-wrap index-page">
    <!-- 顶部待缴金额卡片 -->
    <view class="summary-card">
      <view class="summary-top">
        <view class="house-info" @tap="goProfile">
          <text class="house-name">{{ currentHouse ? currentHouse.houseNo : '未绑定房屋' }}</text>
          <text class="house-area" v-if="currentHouse">
            {{ currentHouse.communityName || '智慧社区' }}{{ currentHouse.area ? ` · ${currentHouse.area}㎡` : '' }}
          </text>
          <text class="house-area" v-else>请先完成房屋绑定</text>
        </view>
        <view class="notice-entry" @tap="goNotice">
          <text class="notice-icon">🔔</text>
          <text v-if="unreadCount > 0" class="notice-badge">{{ unreadCount > 99 ? '99+' : unreadCount }}</text>
        </view>
      </view>

      <view class="summary-amount">
        <text class="amount-label">待缴金额（元）</text>
        <AmountText :value="pendingTotal" size="xl" color="#FFFFFF" :show-prefix="true" />
      </view>

      <view class="summary-footer">
        <text class="summary-tip">共 {{ pendingCount }} 笔待缴账单</text>
        <view class="pay-btn" @tap="goBillList">
          <text>去缴费</text>
        </view>
      </view>
    </view>

    <!-- 快捷入口 -->
    <view class="quick-grid">
      <view v-for="item in quickActions" :key="item.key" class="quick-item" @tap="handleQuickAction(item.key)">
        <view class="quick-icon">{{ item.icon }}</view>
        <text class="quick-text">{{ item.text }}</text>
      </view>
    </view>

    <!-- 最近账单 -->
    <view class="card">
      <view class="card-title">
        <text>最近账单</text>
        <text class="more" @tap="goBillList">全部账单 ›</text>
      </view>

      <view v-if="loading" class="loading-block">加载中...</view>
      <EmptyState
        v-else-if="!recentBills.length"
        text="暂无账单记录"
        desc="房屋账单生成后会展示在这里"
        action-text="查看全部账单"
        @action="goBillList"
      />
      <view v-else class="bill-list">
        <view v-for="bill in recentBills" :key="bill.id" class="bill-item" @tap="goBillDetail(bill.id)">
          <view class="bill-main">
            <view class="bill-head">
              <text class="bill-name">{{ bill.feeItemName || '物业费' }}</text>
              <StatusTag
                :text="billStatusText(bill.status, bill.statusLabel)"
                :type="billStatusTagType(bill.status)"
                size="sm"
              />
            </view>
            <text class="bill-sub">{{ formatPeriod(bill.period) }} · {{ bill.houseNo }}</text>
            <text class="bill-due">应缴截止：{{ formatDate(bill.dueDate) || '--' }}</text>
          </view>
          <view class="bill-amount">
            <AmountText :value="bill.pendingAmount ?? bill.receivableAmount" size="md" />
            <text class="bill-amount-tip">待缴</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 工单进度 -->
    <view class="card">
      <view class="card-title">
        <text>我的工单</text>
        <text class="more" @tap="goRepairList">全部工单 ›</text>
      </view>

      <view v-if="loading" class="loading-block">加载中...</view>
      <EmptyState
        v-else-if="!recentRepairs.length"
        text="暂无进行中的工单"
        desc="遇到问题可一键提交报修"
        action-text="立即报修"
        @action="goRepairCreate"
      />
      <view v-else class="repair-list">
        <view v-for="order in recentRepairs" :key="order.id" class="repair-item" @tap="goRepairDetail(order.id)">
          <view class="repair-head">
            <text class="repair-type">{{ order.repairTypeLabel || order.repairType || '报修' }}</text>
            <StatusTag
              :text="repairStatusText(order.status, order.statusLabel)"
              :type="repairStatusTagType(order.status)"
              size="sm"
            />
          </view>
          <text class="repair-desc">{{ order.description }}</text>
          <view class="repair-foot">
            <text class="repair-sub">{{ order.orderNo }} · {{ formatDate(order.createdAt) }}</text>
            <text class="repair-link">查看进度 ›</text>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import AmountText from '@/components/AmountText.vue'
import EmptyState from '@/components/EmptyState.vue'
import StatusTag from '@/components/StatusTag.vue'
import { getBillList } from '@/api/bill'
import { getRepairOrders } from '@/api/repair'
import { getUnreadCount } from '@/api/notice'
import { currentHouse, ensureLogin, userState } from '@/store/user'
import type { Bill, RepairOrder } from '@/types'
import {
  billStatusTagType,
  billStatusText,
  formatDate,
  formatPeriod,
  repairStatusTagType,
  repairStatusText
} from '@/utils/format'

const bills = ref<Bill[]>([])
const recentRepairs = ref<RepairOrder[]>([])
const unreadCount = ref(0)
const loading = ref(true)

const pendingBills = computed(() =>
  bills.value.filter((bill) => Number(bill.pendingAmount) > 0 && bill.status !== 'PAID')
)
const pendingTotal = computed(() =>
  pendingBills.value.reduce((sum, bill) => sum + Number(bill.pendingAmount || 0), 0)
)
const pendingCount = computed(() => pendingBills.value.length)
const recentBills = computed(() => bills.value.slice(0, 5))

const quickActions = [
  { key: 'pay', icon: '💰', text: '在线缴费' },
  { key: 'repair', icon: '🔧', text: '一键报修' },
  { key: 'notice', icon: '📢', text: '消息通知' },
  { key: 'profile', icon: '🏠', text: '我的房屋' }
] as const

onShow(() => {
  if (!ensureLogin()) return
  loadData()
})

onPullDownRefresh(async () => {
  await loadData()
  uni.stopPullDownRefresh()
})

async function loadData() {
  loading.value = true
  try {
    // 一次拉取较多账单用于首页汇总待缴金额
    const [billPage, repairPage, unread] = await Promise.all([
      getBillList({ page: 1, size: 50 }),
      getRepairOrders({ page: 1, size: 3 }),
      getUnreadCount().catch(() => 0)
    ])
    bills.value = billPage?.records || []
    recentRepairs.value = repairPage?.records || []
    unreadCount.value = Number(unread || 0)
  } catch (e) {
    // 请求层已提示
  } finally {
    loading.value = false
  }
}

function handleQuickAction(key: string) {
  if (key === 'pay') {
    goBillList()
  } else if (key === 'repair') {
    goRepairCreate()
  } else if (key === 'notice') {
    goNotice()
  } else {
    goProfile()
  }
}

function goBillList() {
  uni.switchTab({ url: '/pages/bill/list' })
}

function goRepairList() {
  uni.switchTab({ url: '/pages/repair/list' })
}

function goProfile() {
  uni.switchTab({ url: '/pages/profile/profile' })
}

function goBillDetail(id: number) {
  uni.navigateTo({ url: `/pages/bill/detail?id=${id}` })
}

function goRepairDetail(id: number) {
  uni.navigateTo({ url: `/pages/repair/detail?id=${id}` })
}

function goRepairCreate() {
  if (!userState.houses.length) {
    uni.showToast({ title: '请先绑定房屋', icon: 'none' })
    return
  }
  uni.navigateTo({ url: '/pages/repair/create' })
}

function goNotice() {
  uni.navigateTo({ url: '/pages/notice/list' })
}
</script>

<style lang="scss" scoped>
.index-page {
  padding-top: 24rpx;
}

.summary-card {
  padding: 32rpx;
  border-radius: 28rpx;
  background: linear-gradient(140deg, #2f6bff 0%, #4d8bff 60%, #6fa3ff 100%);
  box-shadow: 0 12rpx 32rpx rgba(47, 107, 255, 0.28);
  color: #ffffff;

  .summary-top {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;

    .house-info {
      display: flex;
      flex-direction: column;

      .house-name {
        font-size: 32rpx;
        font-weight: 700;
      }

      .house-area {
        margin-top: 8rpx;
        font-size: 22rpx;
        color: rgba(255, 255, 255, 0.78);
      }
    }

    .notice-entry {
      position: relative;
      width: 64rpx;
      height: 64rpx;
      border-radius: 50%;
      background-color: rgba(255, 255, 255, 0.18);
      display: flex;
      align-items: center;
      justify-content: center;

      .notice-icon {
        font-size: 30rpx;
      }

      .notice-badge {
        position: absolute;
        top: -6rpx;
        right: -8rpx;
        min-width: 32rpx;
        height: 32rpx;
        padding: 0 8rpx;
        border-radius: 16rpx;
        background-color: #ff5a5f;
        color: #ffffff;
        font-size: 20rpx;
        line-height: 32rpx;
        text-align: center;
      }
    }
  }

  .summary-amount {
    margin-top: 36rpx;
    display: flex;
    flex-direction: column;

    .amount-label {
      font-size: 24rpx;
      color: rgba(255, 255, 255, 0.8);
      margin-bottom: 12rpx;
    }
  }

  .summary-footer {
    margin-top: 32rpx;
    display: flex;
    align-items: center;
    justify-content: space-between;

    .summary-tip {
      font-size: 24rpx;
      color: rgba(255, 255, 255, 0.82);
    }

    .pay-btn {
      padding: 0 36rpx;
      height: 64rpx;
      border-radius: 32rpx;
      background-color: #ffffff;
      color: #2f6bff;
      font-size: 26rpx;
      font-weight: 600;
      display: flex;
      align-items: center;
      justify-content: center;
    }
  }
}

.quick-grid {
  margin-top: 24rpx;
  display: flex;
  padding: 28rpx 8rpx;
  background-color: #ffffff;
  border-radius: 24rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 39, 51, 0.04);

  .quick-item {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;

    .quick-icon {
      width: 84rpx;
      height: 84rpx;
      border-radius: 24rpx;
      background-color: #f2f6ff;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 38rpx;
    }

    .quick-text {
      margin-top: 14rpx;
      font-size: 24rpx;
      color: #4b5563;
    }
  }
}

.bill-list {
  .bill-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 24rpx 0;
    border-bottom: 1rpx solid #f2f5fa;

    &:last-child {
      border-bottom: none;
      padding-bottom: 0;
    }

    &:first-child {
      padding-top: 4rpx;
    }

    .bill-main {
      flex: 1;
      min-width: 0;
      display: flex;
      flex-direction: column;

      .bill-head {
        display: flex;
        align-items: center;

        .bill-name {
          font-size: 28rpx;
          font-weight: 600;
          color: #1f2733;
          margin-right: 12rpx;
        }
      }

      .bill-sub {
        margin-top: 10rpx;
        font-size: 24rpx;
        color: #6b7688;
      }

      .bill-due {
        margin-top: 6rpx;
        font-size: 22rpx;
        color: #9aa4b2;
      }
    }

    .bill-amount {
      display: flex;
      flex-direction: column;
      align-items: flex-end;
      margin-left: 20rpx;

      .bill-amount-tip {
        margin-top: 4rpx;
        font-size: 20rpx;
        color: #9aa4b2;
      }
    }
  }
}

.repair-list {
  .repair-item {
    padding: 22rpx 0;
    border-bottom: 1rpx solid #f2f5fa;

    &:last-child {
      border-bottom: none;
      padding-bottom: 0;
    }

    &:first-child {
      padding-top: 4rpx;
    }

    .repair-head {
      display: flex;
      align-items: center;
      justify-content: space-between;

      .repair-type {
        font-size: 28rpx;
        font-weight: 600;
        color: #1f2733;
      }
    }

    .repair-desc {
      display: -webkit-box;
      margin-top: 10rpx;
      font-size: 24rpx;
      color: #6b7688;
      line-height: 1.6;
      overflow: hidden;
      text-overflow: ellipsis;
      -webkit-line-clamp: 2;
      -webkit-box-orient: vertical;
    }

    .repair-foot {
      margin-top: 12rpx;
      display: flex;
      align-items: center;
      justify-content: space-between;

      .repair-sub {
        font-size: 22rpx;
        color: #9aa4b2;
      }

      .repair-link {
        font-size: 22rpx;
        color: #2f6bff;
      }
    }
  }
}
</style>
