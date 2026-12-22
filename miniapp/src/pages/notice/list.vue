<template>
  <view class="page-wrap notice-page">
    <view class="top-bar">
      <view class="filter-group">
        <view
          v-for="tab in tabs"
          :key="tab.value"
          class="filter-item"
          :class="{ active: unreadOnly === tab.value }"
          @tap="handleTabChange(tab.value)"
        >
          <text>{{ tab.label }}</text>
        </view>
      </view>
      <text v-if="unreadCount > 0" class="read-all" @tap="handleReadAll">全部已读</text>
    </view>

    <view v-if="loading && !notices.length" class="skeleton-wrap">
      <view v-for="i in 4" :key="i" class="skeleton-card">
        <view class="skeleton-line w50"></view>
        <view class="skeleton-line w90"></view>
      </view>
    </view>

    <EmptyState
      v-else-if="!notices.length"
      text="暂无消息通知"
      desc="账单生成、缴费成功、工单进度等消息会展示在这里"
      icon-text="🔔"
    />

    <template v-else>
      <view
        v-for="notice in notices"
        :key="notice.id"
        class="card notice-card"
        :class="{ unread: !isRead(notice) }"
        @tap="handleTapNotice(notice)"
      >
        <view class="notice-head">
          <view class="notice-title-wrap">
            <view v-if="!isRead(notice)" class="unread-dot"></view>
            <text class="notice-title">{{ notice.title }}</text>
          </view>
          <text class="notice-time">{{ formatTimeAgo(notice.createdAt) }}</text>
        </view>
        <text
          class="notice-content"
          :class="{ expanded: expandedId === notice.id }"
        >{{ notice.content }}</text>
        <view class="notice-foot">
          <text v-if="notice.typeLabel" class="notice-type">{{ notice.typeLabel }}</text>
          <text class="notice-more">{{ expandedId === notice.id ? '收起' : '展开' }}</text>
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
import EmptyState from '@/components/EmptyState.vue'
import { getNotices, getUnreadCount, readNotice } from '@/api/notice'
import { ensureLogin } from '@/store/user'
import { PAGE_SIZE } from '@/config'
import type { Notice } from '@/types'
import { formatTimeAgo } from '@/utils/format'

const tabs = [
  { label: '全部', value: false },
  { label: '未读', value: true }
]

const unreadOnly = ref(false)
const notices = ref<Notice[]>([])
const unreadCount = ref(0)
const total = ref(0)
const page = ref(1)
const loading = ref(false)
const loadingMore = ref(false)
const finished = ref(false)
const expandedId = ref<number | null>(null)

const loadMoreText = computed(() => {
  if (loadingMore.value) return '加载中...'
  if (finished.value) return '没有更多消息了'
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
  loadUnreadCount()
}

async function loadList(reset: boolean) {
  if (reset) {
    loading.value = true
  } else {
    loadingMore.value = true
  }
  try {
    const result = await getNotices({
      unreadOnly: unreadOnly.value || undefined,
      page: page.value,
      size: PAGE_SIZE
    })
    const records = result?.records || []
    total.value = result?.total || 0
    notices.value = reset ? records : [...notices.value, ...records]
    finished.value = notices.value.length >= total.value || records.length === 0
    if (!finished.value) page.value += 1
  } catch (e) {
    // 请求层已提示
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

async function loadUnreadCount() {
  try {
    unreadCount.value = Number(await getUnreadCount()) || 0
  } catch (e) {
    unreadCount.value = 0
  }
}

function isRead(notice: Notice): boolean {
  return Number(notice.readFlag) === 1 || notice.readFlag === true
}

function handleTabChange(value: boolean) {
  if (unreadOnly.value === value) return
  unreadOnly.value = value
  notices.value = []
  refresh()
}

async function handleTapNotice(notice: Notice) {
  expandedId.value = expandedId.value === notice.id ? null : notice.id
  if (isRead(notice)) return
  try {
    await readNotice(notice.id)
    notice.readFlag = 1
    unreadCount.value = Math.max(0, unreadCount.value - 1)
  } catch (e) {
    // 请求层不提示，静默失败
  }
}

async function handleReadAll() {
  const unreadList = notices.value.filter((item) => !isRead(item))
  if (!unreadList.length) {
    uni.showToast({ title: '没有未读消息', icon: 'none' })
    return
  }
  uni.showLoading({ title: '处理中', mask: true })
  try {
    await Promise.all(unreadList.map((item) => readNotice(item.id).catch(() => null)))
    unreadList.forEach((item) => {
      item.readFlag = 1
    })
    unreadCount.value = Math.max(0, unreadCount.value - unreadList.length)
    uni.showToast({ title: '已全部标记为已读', icon: 'none' })
  } finally {
    uni.hideLoading()
  }
}
</script>

<style lang="scss" scoped>
.notice-page {
  padding-bottom: 40rpx;
}

.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;

  .filter-group {
    display: flex;
    padding: 8rpx;
    background-color: #ffffff;
    border-radius: 20rpx;
    box-shadow: 0 6rpx 20rpx rgba(31, 39, 51, 0.04);

    .filter-item {
      padding: 0 32rpx;
      height: 60rpx;
      display: flex;
      align-items: center;
      justify-content: center;
      border-radius: 14rpx;
      font-size: 26rpx;
      color: #6b7688;

      &.active {
        background-color: rgba(47, 107, 255, 0.1);
        color: #2f6bff;
        font-weight: 600;
      }
    }
  }

  .read-all {
    font-size: 24rpx;
    color: #2f6bff;
  }
}

.notice-card {
  margin-top: 20rpx;
  padding: 26rpx 28rpx;

  &.unread {
    border-left: 6rpx solid #2f6bff;
  }

  .notice-head {
    display: flex;
    align-items: center;
    justify-content: space-between;

    .notice-title-wrap {
      display: flex;
      align-items: center;
      flex: 1;
      min-width: 0;

      .unread-dot {
        width: 12rpx;
        height: 12rpx;
        border-radius: 50%;
        background-color: #ff5a5f;
        margin-right: 12rpx;
        flex-shrink: 0;
      }

      .notice-title {
        font-size: 28rpx;
        font-weight: 600;
        color: #1f2733;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
    }

    .notice-time {
      font-size: 20rpx;
      color: #b3bcc9;
      margin-left: 16rpx;
      flex-shrink: 0;
    }
  }

  .notice-content {
    display: -webkit-box;
    margin-top: 14rpx;
    font-size: 26rpx;
    color: #6b7688;
    line-height: 1.7;
    overflow: hidden;
    text-overflow: ellipsis;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;

    &.expanded {
      -webkit-line-clamp: unset;
      display: block;
      white-space: pre-wrap;
    }
  }

  .notice-foot {
    margin-top: 16rpx;
    display: flex;
    align-items: center;
    justify-content: space-between;

    .notice-type {
      padding: 2rpx 12rpx;
      border-radius: 8rpx;
      background-color: #f2f6ff;
      color: #2f6bff;
      font-size: 20rpx;
    }

    .notice-more {
      font-size: 22rpx;
      color: #2f6bff;
      margin-left: auto;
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
    margin-top: 20rpx;

    .skeleton-line {
      height: 24rpx;
      border-radius: 12rpx;
      background-color: #f0f3f9;
      margin-bottom: 18rpx;

      &.w50 {
        width: 50%;
      }

      &.w90 {
        width: 90%;
        margin-bottom: 0;
      }
    }
  }
}
</style>
