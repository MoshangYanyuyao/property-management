<template>
  <view class="page-wrap repair-detail-page">
    <view v-if="loading" class="loading-block">加载中...</view>

    <EmptyState
      v-else-if="!order"
      text="工单不存在"
      desc="该工单可能已被删除"
      icon-text="🔧"
      action-text="返回列表"
      @action="goList"
    />

    <template v-else>
      <!-- 工单状态概览 -->
      <view class="status-card">
        <view class="status-head">
          <view class="status-left">
            <text class="status-label">{{ repairStatusText(order.status, order.statusLabel) }}</text>
            <text class="status-no">工单号 {{ order.orderNo }}</text>
          </view>
          <StatusTag
            :text="urgencyText(order.urgency, order.urgencyLabel)"
            :type="urgencyTagType(order.urgency)"
          />
        </view>

        <!-- 进度条 -->
        <view v-if="stepIndex >= 0" class="steps">
          <view v-for="(step, index) in steps" :key="step" class="step-item">
            <view class="step-dot-wrap">
              <view class="step-dot" :class="{ done: index <= stepIndex }">
                <text v-if="index < stepIndex" class="dot-icon">✓</text>
                <text v-else class="dot-index">{{ index + 1 }}</text>
              </view>
              <view v-if="index < steps.length - 1" class="step-line" :class="{ done: index < stepIndex }"></view>
            </view>
            <text class="step-text" :class="{ done: index <= stepIndex }">{{ step }}</text>
          </view>
        </view>
        <view v-else class="status-tip">
          <text>{{ order.status === 'REJECTED' ? '工单已被驳回，如有疑问请联系物业' : '工单已取消' }}</text>
        </view>
      </view>

      <!-- 报修信息 -->
      <view class="card">
        <view class="card-title"><text>报修信息</text></view>
        <view class="info-row">
          <text class="info-label">报修类型</text>
          <text class="info-value">{{ order.repairTypeLabel || order.repairType }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">报修房屋</text>
          <text class="info-value">{{ order.houseNo }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">联系人</text>
          <text class="info-value">{{ order.contactName || '--' }} {{ order.contactPhone || '' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">期望上门</text>
          <text class="info-value">{{ formatDate(order.expectTime, 'YYYY-MM-DD HH:mm') || '未指定' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">提交时间</text>
          <text class="info-value">{{ formatDate(order.createdAt, 'YYYY-MM-DD HH:mm') }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">维修人员</text>
          <text class="info-value">{{ order.assigneeName || '待派单' }}</text>
        </view>

        <view class="desc-block">
          <text class="desc-label">问题描述</text>
          <text class="desc-text">{{ order.description }}</text>
        </view>

        <view v-if="gallery.length" class="image-group">
          <image
            v-for="(img, index) in gallery"
            :key="img"
            class="gallery-image"
            :src="resolveImageUrl(img)"
            mode="aspectFill"
            @tap="previewImage(index)"
          />
        </view>
      </view>

      <!-- 费用信息 -->
      <view v-if="order.fee" class="card">
        <view class="card-title">
          <text>维修费用</text>
          <StatusTag
            :text="Number(order.fee.confirmed) === 1 ? '已确认' : '待确认'"
            :type="Number(order.fee.confirmed) === 1 ? 'success' : 'warning'"
            size="sm"
          />
        </view>
        <view class="info-row">
          <text class="info-label">材料费</text>
          <text class="info-value">¥{{ formatAmount(order.fee.materialFee) }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">人工费</text>
          <text class="info-value">¥{{ formatAmount(order.fee.laborFee) }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">其他费用</text>
          <text class="info-value">¥{{ formatAmount(order.fee.otherFee) }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">费用说明</text>
          <text class="info-value">{{ order.fee.itemDesc || '--' }}</text>
        </view>
        <view class="fee-total">
          <text class="fee-total-label">合计</text>
          <AmountText :value="order.fee.totalFee" size="md" color="#2F6BFF" />
        </view>
        <view v-if="order.billNo" class="bill-link">
          <text class="bill-link-text">已生成费用账单：{{ order.billNo }}</text>
          <text class="bill-link-go" @tap="goBillList">去缴费 ›</text>
        </view>
      </view>

      <!-- 处理记录 -->
      <view class="card">
        <view class="card-title">
          <text>处理记录</text>
          <text class="more">{{ logs.length }} 条</text>
        </view>

        <view v-if="!logs.length" class="empty-inline">暂无处理记录</view>
        <view v-else class="timeline">
          <view v-for="(log, index) in logs" :key="index" class="timeline-item">
            <view class="timeline-axis">
              <view class="timeline-dot" :class="{ first: index === 0 }"></view>
              <view v-if="index < logs.length - 1" class="timeline-line"></view>
            </view>
            <view class="timeline-content">
              <view class="timeline-head">
                <text class="timeline-action">{{ log.action }}</text>
                <text class="timeline-time">{{ formatDate(log.createdAt, 'MM-DD HH:mm') }}</text>
              </view>
              <text class="timeline-desc">
                {{ log.operatorName || '系统' }}
                <text v-if="log.toStatus"> · {{ repairStatusText(log.toStatus) }}</text>
              </text>
              <text v-if="log.remark" class="timeline-remark">{{ log.remark }}</text>
            </view>
          </view>
        </view>
      </view>

      <!-- 验收与评价 -->
      <view v-if="order.canAccept" class="card">
        <view class="card-title"><text>工单验收</text></view>
        <text class="accept-tip">请确认维修结果，验收通过后可对本次服务进行评价</text>

        <view class="rating-row">
          <text class="rating-label">服务评分</text>
          <view class="stars">
            <text
              v-for="star in 5"
              :key="star"
              class="star"
              :class="{ active: star <= rating }"
              @tap="rating = star"
            >
              ★
            </text>
          </view>
        </view>

        <textarea
          v-model="comment"
          class="comment-input"
          maxlength="100"
          placeholder="填写验收意见或维修评价（选填）"
          placeholder-class="comment-placeholder"
        />

        <view class="accept-actions">
          <button class="btn-ghost accept-btn" :disabled="submitting" @tap="handleAccept(false)">验收不通过</button>
          <button class="btn-primary accept-btn" :disabled="submitting" @tap="handleAccept(true)">验收通过</button>
        </view>
      </view>

      <view v-else-if="order.rating" class="card">
        <view class="card-title"><text>我的评价</text></view>
        <view class="rating-row">
          <text class="rating-label">服务评分</text>
          <view class="stars">
            <text
              v-for="star in 5"
              :key="star"
              class="star"
              :class="{ active: star <= Number(order.rating) }"
            >
              ★
            </text>
          </view>
        </view>
        <text v-if="order.acceptComment" class="accept-comment">{{ order.acceptComment }}</text>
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
import { acceptRepairOrder, getRepairOrderDetail } from '@/api/repair'
import type { RepairOrderDetail } from '@/types'
import {
  formatAmount,
  formatDate,
  repairStatusText,
  resolveImageUrl,
  urgencyTagType,
  urgencyText
} from '@/utils/format'

const steps = ['待受理', '已派单', '处理中', '待验收', '已完成']

const orderId = ref('')
const order = ref<RepairOrderDetail | null>(null)
const loading = ref(true)
const rating = ref(5)
const comment = ref('')
const submitting = ref(false)

const logs = computed(() => order.value?.logs || [])
const gallery = computed(() => {
  if (!order.value) return []
  if (order.value.images?.length) return order.value.images
  return (order.value.attachments || []).map((item) => item.fileUrl)
})

/** 当前所处进度节点，-1 表示已驳回/取消 */
const stepIndex = computed(() => {
  switch (order.value?.status) {
    case 'PENDING':
      return 0
    case 'ASSIGNED':
    case 'ACCEPTED':
      return 1
    case 'PROCESSING':
      return 2
    case 'PENDING_ACCEPT':
      return 3
    case 'COMPLETED':
      return 4
    default:
      return -1
  }
})

onLoad((options) => {
  orderId.value = String(options?.id || '')
  loadDetail()
})

async function loadDetail() {
  if (!orderId.value) {
    loading.value = false
    return
  }
  loading.value = true
  try {
    const detail = await getRepairOrderDetail(orderId.value)
    order.value = detail
    if (detail?.rating) rating.value = Number(detail.rating)
  } catch (e) {
    order.value = null
  } finally {
    loading.value = false
  }
}

function previewImage(index: number) {
  const urls = gallery.value.map((item) => resolveImageUrl(item))
  uni.previewImage({ current: urls[index], urls })
}

function handleAccept(accepted: boolean) {
  if (!accepted && !comment.value.trim()) {
    uni.showToast({ title: '请填写验收不通过的原因', icon: 'none' })
    return
  }
  uni.showModal({
    title: accepted ? '确认验收通过' : '确认验收不通过',
    content: accepted ? '确认后工单将标记为已完成' : '工单将退回维修人员重新处理',
    success: async (res) => {
      if (!res.confirm) return
      submitting.value = true
      try {
        await acceptRepairOrder(orderId.value, {
          accepted,
          rating: rating.value,
          comment: comment.value.trim()
        })
        uni.showToast({ title: accepted ? '验收成功' : '已提交反馈', icon: 'success' })
        await loadDetail()
      } catch (e) {
        // 请求层已提示
      } finally {
        submitting.value = false
      }
    }
  })
}

function goList() {
  uni.switchTab({ url: '/pages/repair/list' })
}

function goBillList() {
  uni.switchTab({ url: '/pages/bill/list' })
}
</script>

<style lang="scss" scoped>
.repair-detail-page {
  padding-bottom: 60rpx;
}

.status-card {
  padding: 32rpx;
  border-radius: 28rpx;
  background: linear-gradient(140deg, #2f6bff 0%, #4d8bff 60%, #6fa3ff 100%);
  box-shadow: 0 12rpx 32rpx rgba(47, 107, 255, 0.24);
  color: #ffffff;

  .status-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;

    .status-left {
      display: flex;
      flex-direction: column;

      .status-label {
        font-size: 36rpx;
        font-weight: 700;
      }

      .status-no {
        margin-top: 10rpx;
        font-size: 22rpx;
        color: rgba(255, 255, 255, 0.8);
      }
    }
  }

  .steps {
    margin-top: 40rpx;
    display: flex;

    .step-item {
      flex: 1;
      display: flex;
      flex-direction: column;
      align-items: center;

      .step-dot-wrap {
        position: relative;
        width: 100%;
        display: flex;
        align-items: center;
        justify-content: center;

        .step-dot {
          width: 40rpx;
          height: 40rpx;
          border-radius: 50%;
          background-color: rgba(255, 255, 255, 0.28);
          display: flex;
          align-items: center;
          justify-content: center;
          z-index: 2;

          &.done {
            background-color: #ffffff;
          }

          .dot-icon {
            color: #2f6bff;
            font-size: 22rpx;
            font-weight: 700;
            line-height: 1;
          }

          .dot-index {
            color: rgba(255, 255, 255, 0.85);
            font-size: 20rpx;
            line-height: 1;
          }
        }

        .step-line {
          position: absolute;
          top: 19rpx;
          left: 50%;
          width: 100%;
          height: 2rpx;
          background-color: rgba(255, 255, 255, 0.28);

          &.done {
            background-color: #ffffff;
          }
        }
      }

      .step-text {
        margin-top: 14rpx;
        font-size: 20rpx;
        color: rgba(255, 255, 255, 0.7);

        &.done {
          color: #ffffff;
        }
      }
    }
  }

  .status-tip {
    margin-top: 28rpx;
    font-size: 22rpx;
    color: rgba(255, 255, 255, 0.85);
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
    flex: 1;
    word-break: break-all;
  }
}

.desc-block {
  margin-top: 16rpx;
  padding: 20rpx;
  border-radius: 16rpx;
  background-color: #f7f9fc;

  .desc-label {
    display: block;
    font-size: 22rpx;
    color: #9aa4b2;
    margin-bottom: 10rpx;
  }

  .desc-text {
    font-size: 26rpx;
    color: #1f2733;
    line-height: 1.7;
  }
}

.image-group {
  margin-top: 20rpx;
  display: flex;
  flex-wrap: wrap;

  .gallery-image {
    width: 150rpx;
    height: 150rpx;
    border-radius: 16rpx;
    margin-right: 16rpx;
    margin-bottom: 16rpx;
  }
}

.fee-total {
  margin-top: 16rpx;
  padding-top: 20rpx;
  border-top: 1rpx dashed #eef1f6;
  display: flex;
  align-items: baseline;
  justify-content: space-between;

  .fee-total-label {
    font-size: 26rpx;
    color: #4b5563;
    font-weight: 600;
  }
}

.bill-link {
  margin-top: 20rpx;
  padding: 18rpx 20rpx;
  border-radius: 16rpx;
  background-color: rgba(47, 107, 255, 0.06);
  display: flex;
  align-items: center;
  justify-content: space-between;

  .bill-link-text {
    font-size: 22rpx;
    color: #4b5563;
  }

  .bill-link-go {
    font-size: 22rpx;
    color: #2f6bff;
    font-weight: 600;
  }
}

.empty-inline {
  padding: 32rpx 0;
  text-align: center;
  font-size: 24rpx;
  color: #b3bcc9;
}

.timeline {
  .timeline-item {
    display: flex;

    .timeline-axis {
      width: 40rpx;
      display: flex;
      flex-direction: column;
      align-items: center;

      .timeline-dot {
        width: 16rpx;
        height: 16rpx;
        border-radius: 50%;
        background-color: #dfe5ef;
        margin-top: 8rpx;

        &.first {
          background-color: #2f6bff;
          box-shadow: 0 0 0 6rpx rgba(47, 107, 255, 0.12);
        }
      }

      .timeline-line {
        flex: 1;
        width: 2rpx;
        background-color: #eef1f6;
        margin: 8rpx 0;
      }
    }

    .timeline-content {
      flex: 1;
      padding-bottom: 28rpx;

      .timeline-head {
        display: flex;
        align-items: center;
        justify-content: space-between;

        .timeline-action {
          font-size: 26rpx;
          color: #1f2733;
          font-weight: 500;
        }

        .timeline-time {
          font-size: 22rpx;
          color: #b3bcc9;
        }
      }

      .timeline-desc {
        display: block;
        margin-top: 8rpx;
        font-size: 22rpx;
        color: #6b7688;
      }

      .timeline-remark {
        display: block;
        margin-top: 8rpx;
        padding: 12rpx 16rpx;
        border-radius: 12rpx;
        background-color: #f7f9fc;
        font-size: 22rpx;
        color: #6b7688;
        line-height: 1.6;
      }
    }
  }
}

.accept-tip {
  display: block;
  font-size: 22rpx;
  color: #9aa4b2;
  line-height: 1.6;
  margin-bottom: 20rpx;
}

.rating-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12rpx 0;

  .rating-label {
    font-size: 26rpx;
    color: #4b5563;
  }

  .stars {
    display: flex;

    .star {
      font-size: 44rpx;
      color: #e4e9f2;
      margin-left: 10rpx;
      line-height: 1;

      &.active {
        color: #f59e0b;
      }
    }
  }
}

.comment-input {
  width: 100%;
  height: 150rpx;
  margin-top: 16rpx;
  padding: 20rpx;
  border-radius: 16rpx;
  background-color: #f7f9fc;
  font-size: 26rpx;
  color: #1f2733;
  line-height: 1.6;
  box-sizing: border-box;
}

.accept-actions {
  margin-top: 24rpx;
  display: flex;

  .accept-btn {
    flex: 1;
    height: 80rpx;
    font-size: 28rpx;

    & + .accept-btn {
      margin-left: 20rpx;
    }
  }
}

.accept-comment {
  display: block;
  margin-top: 16rpx;
  padding: 16rpx;
  border-radius: 12rpx;
  background-color: #f7f9fc;
  font-size: 24rpx;
  color: #4b5563;
  line-height: 1.6;
}

.comment-placeholder {
  color: #b3bcc9;
  font-size: 26rpx;
}
</style>
