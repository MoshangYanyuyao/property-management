<template>
  <view class="page-wrap repair-create-page">
    <view class="card">
      <view class="card-title"><text>报修信息</text></view>

      <!-- 房屋选择 -->
      <view class="form-item">
        <text class="form-label required">报修房屋</text>
        <picker
          mode="selector"
          :range="houseLabels"
          :value="houseIndex"
          @change="onHouseChange"
        >
          <view class="picker-value">
            <text :class="houseIndex >= 0 ? 'value-text' : 'placeholder'">
              {{ houseIndex >= 0 ? houseLabels[houseIndex] : '请选择报修房屋' }}
            </text>
            <text class="arrow">›</text>
          </view>
        </picker>
      </view>

      <!-- 报修类型 -->
      <view class="form-item">
        <text class="form-label required">报修类型</text>
        <picker
          mode="selector"
          :range="typeLabels"
          :value="typeIndex"
          @change="onTypeChange"
        >
          <view class="picker-value">
            <text :class="typeIndex >= 0 ? 'value-text' : 'placeholder'">
              {{ typeIndex >= 0 ? typeLabels[typeIndex] : '请选择报修类型' }}
            </text>
            <text class="arrow">›</text>
          </view>
        </picker>
      </view>

      <!-- 紧急程度 -->
      <view class="form-item">
        <text class="form-label required">紧急程度</text>
        <view class="urgency-group">
          <view
            v-for="item in urgencyOptions"
            :key="item.value"
            class="urgency-item"
            :class="{ active: urgency === item.value }"
            @tap="urgency = item.value"
          >
            <text>{{ item.label }}</text>
          </view>
        </view>
      </view>

      <!-- 问题描述 -->
      <view class="form-item column">
        <text class="form-label required">问题描述</text>
        <textarea
          v-model="description"
          class="textarea"
          maxlength="200"
          placeholder="请描述故障现象、位置等信息，便于维修人员快速处理"
          placeholder-class="textarea-placeholder"
        />
        <text class="counter">{{ description.length }}/200</text>
      </view>

      <!-- 图片上传 -->
      <view class="form-item column">
        <text class="form-label">现场照片</text>
        <view class="upload-group">
          <view v-for="(img, index) in images" :key="img" class="upload-item">
            <image class="upload-image" :src="resolveImageUrl(img)" mode="aspectFill" @tap="previewImage(index)" />
            <view class="remove-btn" @tap.stop="removeImage(index)">×</view>
          </view>
          <view v-if="images.length < 6" class="upload-add" @tap="chooseImage">
            <text class="add-icon">＋</text>
            <text class="add-text">{{ uploading ? '上传中' : '添加照片' }}</text>
          </view>
        </view>
        <text class="upload-tip">最多上传 6 张，建议上传能体现故障位置的清晰照片</text>
      </view>
    </view>

    <view class="card">
      <view class="card-title"><text>联系与上门</text></view>

      <view class="form-item">
        <text class="form-label required">联系人</text>
        <input
          v-model="contactName"
          class="input"
          placeholder="请输入联系人姓名"
          placeholder-class="input-placeholder"
        />
      </view>

      <view class="form-item">
        <text class="form-label required">联系电话</text>
        <input
          v-model="contactPhone"
          class="input"
          type="number"
          maxlength="11"
          placeholder="请输入联系电话"
          placeholder-class="input-placeholder"
        />
      </view>

      <view class="form-item">
        <text class="form-label">期望上门日期</text>
        <picker mode="date" :value="expectDate" :start="today" @change="onDateChange">
          <view class="picker-value">
            <text :class="expectDate ? 'value-text' : 'placeholder'">
              {{ expectDate || '请选择日期' }}
            </text>
            <text class="arrow">›</text>
          </view>
        </picker>
      </view>

      <view class="form-item">
        <text class="form-label">期望上门时间</text>
        <picker mode="time" :value="expectTime" start="08:00" end="20:00" @change="onTimeChange">
          <view class="picker-value">
            <text :class="expectTime ? 'value-text' : 'placeholder'">
              {{ expectTime || '请选择时间段' }}
            </text>
            <text class="arrow">›</text>
          </view>
        </picker>
      </view>
    </view>

    <view class="submit-tip">
      <text>提交后物业将尽快受理并派单，处理进度可在“我的报修”中查看。</text>
    </view>

    <button class="btn-primary submit-btn" :disabled="submitting" @tap="handleSubmit">
      {{ submitting ? '提交中...' : '提交报修' }}
    </button>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { createRepairOrder } from '@/api/repair'
import { loadHouses, userState } from '@/store/user'
import { resolveImageUrl } from '@/utils/format'
import { uploadImage } from '@/api/file'

const repairTypes = [
  { code: 'WATER_ELECTRIC', label: '水电维修' },
  { code: 'PIPELINE', label: '管道疏通' },
  { code: 'DOOR_WINDOW', label: '门窗五金' },
  { code: 'APPLIANCE', label: '家电设备' },
  { code: 'ELEVATOR', label: '电梯故障' },
  { code: 'PUBLIC_AREA', label: '公共区域' },
  { code: 'CLEANING', label: '卫生保洁' },
  { code: 'OTHER', label: '其他' }
]
const typeLabels = repairTypes.map((item) => item.label)
const urgencyOptions = [
  { label: '普通', value: 'NORMAL' },
  { label: '紧急', value: 'URGENT' }
]

const houseIndex = ref(-1)
const typeIndex = ref(-1)
const urgency = ref('NORMAL')
const description = ref('')
const images = ref<string[]>([])
const contactName = ref('')
const contactPhone = ref('')
const expectDate = ref('')
const expectTime = ref('')
const uploading = ref(false)
const submitting = ref(false)

const today = computed(() => {
  const date = new Date()
  const month = `${date.getMonth() + 1}`.padStart(2, '0')
  const day = `${date.getDate()}`.padStart(2, '0')
  return `${date.getFullYear()}-${month}-${day}`
})

const houseLabels = computed(() =>
  userState.houses.map((house) => `${house.houseNo}${house.communityName ? `（${house.communityName}）` : ''}`)
)

onLoad(async () => {
  if (!userState.houses.length) {
    try {
      await loadHouses()
    } catch (e) {
      // 请求层已提示
    }
  }
  initDefaultHouse()
  contactName.value = userState.user?.realName || ''
  contactPhone.value = userState.user?.phone || ''
})

function initDefaultHouse() {
  const houses = userState.houses
  if (!houses.length) {
    houseIndex.value = -1
    return
  }
  const index = houses.findIndex((house) => house.houseId === userState.currentHouseId)
  houseIndex.value = index >= 0 ? index : 0
}

function onHouseChange(event: any) {
  houseIndex.value = Number(event.detail.value)
}

function onTypeChange(event: any) {
  typeIndex.value = Number(event.detail.value)
}

function onDateChange(event: any) {
  expectDate.value = event.detail.value
}

function onTimeChange(event: any) {
  expectTime.value = event.detail.value
}

function chooseImage() {
  if (uploading.value) return
  const remain = 6 - images.value.length
  uni.chooseImage({
    count: remain,
    sizeType: ['compressed'],
    sourceType: ['album', 'camera'],
    success: async (res) => {
      const filePaths = (res.tempFilePaths as string[]) || []
      if (!filePaths.length) return
      uploading.value = true
      uni.showLoading({ title: '上传中', mask: true })
      try {
        for (const path of filePaths) {
          const result = await uploadImage(path)
          if (result?.url) images.value.push(result.url)
        }
      } catch (e) {
        // 上传失败已在请求层提示
      } finally {
        uploading.value = false
        uni.hideLoading()
      }
    }
  })
}

function previewImage(index: number) {
  const urls = images.value.map((item) => resolveImageUrl(item))
  uni.previewImage({ current: urls[index], urls })
}

function removeImage(index: number) {
  images.value.splice(index, 1)
}

function validate(): string {
  if (houseIndex.value < 0) return '请选择报修房屋'
  if (typeIndex.value < 0) return '请选择报修类型'
  if (description.value.trim().length < 5) return '请至少填写 5 个字的故障描述'
  if (!contactName.value.trim()) return '请输入联系人姓名'
  if (!/^1[3-9]\d{9}$/.test(contactPhone.value)) return '请输入正确的联系电话'
  return ''
}

async function handleSubmit() {
  const error = validate()
  if (error) {
    uni.showToast({ title: error, icon: 'none' })
    return
  }
  const house = userState.houses[houseIndex.value]
  if (!house) {
    uni.showToast({ title: '房屋信息异常，请重新选择', icon: 'none' })
    return
  }

  submitting.value = true
  try {
    const order = await createRepairOrder({
      houseId: house.houseId,
      repairType: repairTypes[typeIndex.value].code,
      description: description.value.trim(),
      urgency: urgency.value,
      contactName: contactName.value.trim(),
      contactPhone: contactPhone.value,
      expectTime: expectDate.value ? `${expectDate.value} ${expectTime.value || '09:00'}:00` : null,
      images: images.value
    })
    uni.showToast({ title: '提交成功', icon: 'success' })
    setTimeout(() => {
      if (order?.id) {
        uni.redirectTo({ url: `/pages/repair/detail?id=${order.id}` })
      } else {
        uni.switchTab({ url: '/pages/repair/list' })
      }
    }, 600)
  } catch (e) {
    // 请求层已提示
  } finally {
    submitting.value = false
  }
}
</script>

<style lang="scss" scoped>
.repair-create-page {
  padding-bottom: 60rpx;
}

.form-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 22rpx 0;
  border-bottom: 1rpx solid #f2f5fa;

  &:last-child {
    border-bottom: none;
  }

  &.column {
    flex-direction: column;
    align-items: stretch;
  }

  .form-label {
    font-size: 26rpx;
    color: #4b5563;
    flex-shrink: 0;
    width: 190rpx;

    &.required::before {
      content: '*';
      color: #ef4444;
      margin-right: 6rpx;
    }
  }

  .picker-value {
    flex: 1;
    display: flex;
    align-items: center;
    justify-content: flex-end;

    .value-text {
      font-size: 26rpx;
      color: #1f2733;
      text-align: right;
    }

    .placeholder {
      font-size: 26rpx;
      color: #b3bcc9;
    }

    .arrow {
      margin-left: 12rpx;
      font-size: 30rpx;
      color: #c9d1de;
      line-height: 1;
    }
  }

  .input {
    flex: 1;
    font-size: 26rpx;
    color: #1f2733;
    text-align: right;
  }

  .urgency-group {
    flex: 1;
    display: flex;
    justify-content: flex-end;

    .urgency-item {
      padding: 0 32rpx;
      height: 60rpx;
      border-radius: 30rpx;
      border: 1rpx solid #dfe5ef;
      color: #6b7688;
      font-size: 24rpx;
      display: flex;
      align-items: center;
      justify-content: center;
      margin-left: 16rpx;

      &.active {
        border-color: #2f6bff;
        background-color: rgba(47, 107, 255, 0.08);
        color: #2f6bff;
        font-weight: 600;
      }
    }
  }

  .textarea {
    width: 100%;
    height: 200rpx;
    margin-top: 16rpx;
    padding: 20rpx;
    border-radius: 16rpx;
    background-color: #f7f9fc;
    font-size: 26rpx;
    color: #1f2733;
    line-height: 1.6;
    box-sizing: border-box;
  }

  .counter {
    align-self: flex-end;
    margin-top: 8rpx;
    font-size: 20rpx;
    color: #b3bcc9;
  }

  .upload-group {
    display: flex;
    flex-wrap: wrap;
    margin-top: 16rpx;

    .upload-item {
      position: relative;
      width: 160rpx;
      height: 160rpx;
      margin-right: 16rpx;
      margin-bottom: 16rpx;

      .upload-image {
        width: 160rpx;
        height: 160rpx;
        border-radius: 16rpx;
      }

      .remove-btn {
        position: absolute;
        top: -12rpx;
        right: -12rpx;
        width: 40rpx;
        height: 40rpx;
        border-radius: 50%;
        background-color: rgba(31, 39, 51, 0.7);
        color: #ffffff;
        font-size: 26rpx;
        line-height: 36rpx;
        text-align: center;
      }
    }

    .upload-add {
      width: 160rpx;
      height: 160rpx;
      border-radius: 16rpx;
      border: 1rpx dashed #d6deea;
      background-color: #fafbfd;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;

      .add-icon {
        font-size: 40rpx;
        color: #c9d1de;
        line-height: 1;
      }

      .add-text {
        margin-top: 10rpx;
        font-size: 20rpx;
        color: #9aa4b2;
      }
    }
  }

  .upload-tip {
    font-size: 20rpx;
    color: #b3bcc9;
    line-height: 1.6;
  }
}

.submit-tip {
  margin: 24rpx 8rpx 0;
  font-size: 22rpx;
  color: #9aa4b2;
  line-height: 1.7;
}

.submit-btn {
  margin-top: 32rpx;
}

.input-placeholder {
  color: #b3bcc9;
  font-size: 26rpx;
}

.textarea-placeholder {
  color: #b3bcc9;
  font-size: 26rpx;
}
</style>
