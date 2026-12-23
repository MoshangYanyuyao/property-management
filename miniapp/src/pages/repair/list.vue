<template>
  <view class="page-wrap repair-list-page">
    <!-- 状态筛选 -->
    <scroll-view class="filter-scroll" scroll-x :show-scrollbar="false">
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
    </scroll-view>

    <view v-if="loading && !orders.length" class="skeleton-wrap">
      <view v-for="i in 3" :key="i" class="skeleton-card">
        <view class="skeleton-line w60"></view>
        <view class="skeleton-line w80"></view>
        <view class="skeleton-line w40"></view>
      </view>
    </view>

    <EmptyState
      v-else-if="!orders.length"
      text="暂无报修工单"
      desc="遇到设施故障可以随时提交报修，物业会尽快处理"
      icon-text="🔧"
      action-text="立即报修"
      @action="goCreate"
    />

    <template v-else>
      <view v-for="order in orders" :key="order.id" class="card order-card" @tap="goDetail(order.id)">
        <view class="order-top">
          <view class="order-type-wrap">
            <text class="order-type">{{ order.repairTypeLabel || order.repairType }}</text>
            <StatusTag
              :text="urgencyText(order.urgency, order.urgencyLabel)"
              :type="urgencyTagType(order.urgency)"
              size="sm"
            />
          </view>
          <StatusTag
            :text="repairStatusText(order.status, order.statusLabel)"
            :type="repairStatusTagType(order.status)"
            size="sm"
          />
        </view>

        <text class="order-desc">{{ order.description }}</text>

        <view class="order-meta">
          <text class="meta-item">{{ order.houseNo }}</text>
          <text class="meta-item">工单号 {{ order.orderNo }}</text>
        </view>

        <view class="order-foot">
          <view class="foot-left">
            <text class="foot-text">提交时间 {{ formatDate(order.createdAt, 'YYYY-MM-DD HH:mm') }}</text>
            <text v-if="order.assigneeName" class="foot-text">维修人员：{{ order.assigneeName }}</text>
          </view>
          <view class="foot-right">
            <text v-if="Number(order.totalFee) > 0" class="foot-fee">¥{{ formatAmount(order.totalFee) }}</text>
            <text class="foot-link">详情 ›</text>
          </view>
        </view>
      </view>

      <view class="load-more">
        <text>{{ loadMoreText }}</text>
      </view>
    </template>

    <view class="bottom-placeholder"></view>
    <view class="float-bar">
      <button class="btn-primary float-btn" @tap="goCreate">提交报修</button>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app'
import EmptyState from '@/components/EmptyState.vue'
import StatusTag from '@/components/StatusTag.vue'
import { getRepairOrders } from '@/api/repair'
import { ensureLogin, userState } from '@/store/user'
import { PAGE_SIZE } from '@/config'
import type { RepairOrder } from '@/types'
import {
  formatAmount,
  formatDate,
  repairStatusTagType,
  repairStatusText,
  urgencyTagType,
  urgencyText
} from '@/utils/format'

const statusTabs = [
  { label: '全部', value: '' },
  { label: '待受理', value: 'PENDING' },
  { label: '处理中', value: 'PROCESSING' },
  { label: '待验收', value: 'PENDING_ACCEPT' },
  { label: '已完成', value: 'COMPLETED' }
]

const activeStatus = ref('')
const orders = ref<RepairOrder[]>([])
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const loadingMore = ref(false)
const finished = ref(false)

const loadMoreText = computed(() => {
  if (loadingMore.value) return '加载中...'
  if (finished.value) return '没有更多工单了'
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
    const result = await getRepairOrders({
      status: activeStatus.value || undefined,
      page: page.value,
      size: PAGE_SIZE
    })
    const records = result?.records || []
    total.value = result?.total || 0
    orders.value = reset ? records : [...orders.value, ...records]
    finished.value = orders.value.length >= total.value || records.length === 0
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
  orders.value = []
  refresh()
}

function goDetail(id: number) {
  uni.navigateTo({ url: `/pages/repair/detail?id=${id}` })
}

function goCreate() {
  if (!userState.houses.length) {
    uni.showToast({ title: '请先绑定房屋', icon: 'none' })
    return
  }
  uni.navigateTo({ url: '/pages/repair/create' })
}
</script>

<style lang="scss" scoped>
.repair-list-page {
  padding-bottom: 40rpx;
}

.filter-scroll {
  white-space: nowrap;
  width: 100%;
}

.filter-bar {
  display: inline-flex;
  padding: 8rpx;
  background-color: #ffffff;
  border-radius: 20rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 39, 51, 0.04);

  .filter-item {
    padding: 0 28rpx;
    height: 64rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 16rpx;
    font-size: 26rpx;
    color: #6b7688;
    margin-right: 6rpx;

    &:last-child {
      margin-right: 0;
    }

    &.active {
      background-color: rgba(47, 107, 255, 0.1);
      color: #2f6bff;
      font-weight: 600;
    }
  }
}

.order-card {
  margin-top: 20rpx;
  padding: 26rpx 28rpx;

  .order-top {
    display: flex;
    align-items: center;
    justify-content: space-between;

    .order-type-wrap {
      display: flex;
      align-items: center;

      .order-type {
        font-size: 28rpx;
        font-weight: 600;
        color: #1f2733;
        margin-right: 12rpx;
      }
    }
  }

  .order-desc {
    display: -webkit-box;
    margin-top: 16rpx;
    font-size: 26rpx;
    color: #4b5563;
    line-height: 1.6;
    overflow: hidden;
    text-overflow: ellipsis;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
  }

  .order-meta {
    margin-top: 16rpx;
    display: flex;
    flex-direction: column;

    .meta-item {
      font-size: 22rpx;
      color: #9aa4b2;
      line-height: 1.7;
    }
  }

  .order-foot {
    margin-top: 18rpx;
    padding-top: 18rpx;
    border-top: 1rpx dashed #eef1f6;
    display: flex;
    align-items: flex-end;
    justify-content: space-between;

    .foot-left {
      display: flex;
      flex-direction: column;
      flex: 1;
      min-width: 0;

      .foot-text {
        font-size: 22rpx;
        color: #9aa4b2;
        line-height: 1.7;
      }
    }

    .foot-right {
      display: flex;
      align-items: center;

      .foot-fee {
        font-size: 26rpx;
        font-weight: 600;
        color: #2f6bff;
        margin-right: 16rpx;
      }

      .foot-link {
        font-size: 22rpx;
        color: #2f6bff;
      }
    }
  }
}

.load-more {
  padding: 24rpx 0;
  text-align: center;
  font-size: 22rpx;
  color: #b3bcc9;
}

.bottom-placeholder {
  height: 140rpx;
}

.float-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 16rpx 32rpx calc(16rpx + env(safe-area-inset-bottom));
  background-color: #ffffff;
  box-shadow: 0 -6rpx 20rpx rgba(31, 39, 51, 0.06);

  .float-btn {
    height: 84rpx;
  }
}

.skeleton-wrap {
  .skeleton-card {
    background-color: #ffffff;
    border-radius: 24rpx;
    padding: 32rpx 28rpx;
    margin-top: 20rpx;

    .skeleton-line {
      height: 24rpx;
      border-radius: 12rpx;
      background-color: #f0f3f9;
      margin-bottom: 18rpx;

      &.w60 {
        width: 60%;
      }

      &.w80 {
        width: 80%;
      }

      &.w40 {
        width: 40%;
        margin-bottom: 0;
      }
    }
  }
}
</style>
