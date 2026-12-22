<template>
  <view class="page-wrap profile-page">
    <!-- 用户信息 -->
    <view class="user-card">
      <view class="avatar">
        <text class="avatar-text">{{ avatarText }}</text>
      </view>
      <view class="user-main">
        <view class="user-name-row">
          <text class="user-name">{{ user?.realName || '业主用户' }}</text>
          <StatusTag v-if="user?.ownerId" text="已认证业主" type="success" size="sm" />
          <StatusTag v-else text="未绑定房屋" type="warning" size="sm" />
        </view>
        <text class="user-phone">{{ maskPhone(user?.phone) }}</text>
      </view>
    </view>

    <!-- 我的房屋 -->
    <view class="card">
      <view class="card-title">
        <text>我的房屋</text>
        <text class="more" @tap="handleBindHouse">绑定房屋 ›</text>
      </view>

      <view v-if="!houses.length" class="empty-house">
        <text class="empty-house-text">暂未绑定房屋</text>
        <view class="bind-btn" @tap="handleBindHouse">
          <text>立即绑定</text>
        </view>
      </view>

      <view v-else class="house-list">
        <view
          v-for="house in houses"
          :key="house.houseId"
          class="house-item"
          :class="{ active: house.houseId === userState.currentHouseId }"
          @tap="handleSwitchHouse(house.houseId)"
        >
          <view class="house-icon">🏠</view>
          <view class="house-info">
            <view class="house-title-row">
              <text class="house-name">{{ house.houseNo }}</text>
              <text v-if="house.primaryFlag" class="primary-tag">默认</text>
            </view>
            <text class="house-sub">
              {{ house.communityName || '智慧社区' }}{{ house.area ? ` · ${house.area}㎡` : '' }}
              {{ house.relation ? ` · ${house.relation}` : '' }}
            </text>
          </view>
          <view class="house-radio" :class="{ checked: house.houseId === userState.currentHouseId }">
            <text v-if="house.houseId === userState.currentHouseId" class="radio-check">✓</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 账号信息 -->
    <view class="card">
      <view class="card-title"><text>账号信息</text></view>
      <view class="info-row">
        <text class="info-label">登录账号</text>
        <text class="info-value">{{ user?.username || '--' }}</text>
      </view>
      <view class="info-row">
        <text class="info-label">业主姓名</text>
        <text class="info-value">{{ user?.realName || '--' }}</text>
      </view>
      <view class="info-row">
        <text class="info-label">手机号</text>
        <text class="info-value">{{ maskPhone(user?.phone) }}</text>
      </view>
      <view class="info-row">
        <text class="info-label">账号角色</text>
        <text class="info-value">{{ (user?.roles || []).join('、') || '业主' }}</text>
      </view>
    </view>

    <!-- 修改密码 -->
    <view class="card">
      <view class="card-title">
        <text>修改密码</text>
        <text class="more" @tap="togglePassword">{{ showPasswordForm ? '收起' : '修改 ›' }}</text>
      </view>

      <view v-if="showPasswordForm" class="password-form">
        <view class="field">
          <text class="field-label">原密码</text>
          <input
            v-model="passwordForm.oldPassword"
            class="field-input"
            password
            placeholder="请输入原密码"
            placeholder-class="input-placeholder"
          />
        </view>
        <view class="field">
          <text class="field-label">新密码</text>
          <input
            v-model="passwordForm.newPassword"
            class="field-input"
            password
            placeholder="6-32 位新密码"
            placeholder-class="input-placeholder"
          />
        </view>
        <view class="field">
          <text class="field-label">确认密码</text>
          <input
            v-model="passwordForm.confirmPassword"
            class="field-input"
            password
            placeholder="请再次输入新密码"
            placeholder-class="input-placeholder"
          />
        </view>
        <button class="btn-primary password-btn" :disabled="submittingPassword" @tap="handleUpdatePassword">
          {{ submittingPassword ? '提交中...' : '确认修改' }}
        </button>
      </view>
      <text v-else class="password-tip">建议定期修改登录密码，保障账号安全</text>
    </view>

    <!-- 其他 -->
    <view class="card menu-card">
      <view class="menu-item" @tap="goNotice">
        <text class="menu-label">消息通知</text>
        <view class="menu-right">
          <text v-if="unreadCount > 0" class="menu-badge">{{ unreadCount }}</text>
          <text class="menu-arrow">›</text>
        </view>
      </view>
      <view class="menu-item" @tap="goRepairList">
        <text class="menu-label">我的报修</text>
        <text class="menu-arrow">›</text>
      </view>
      <view class="menu-item">
        <text class="menu-label">当前版本</text>
        <text class="menu-value">v1.0.0</text>
      </view>
    </view>

    <button class="logout-btn" @tap="handleLogout">退出登录</button>
  </view>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import StatusTag from '@/components/StatusTag.vue'
import { updatePassword } from '@/api/auth'
import { getUnreadCount } from '@/api/notice'
import {
  ensureLogin,
  loadHouses,
  loadUserInfo,
  logoutAction,
  switchHouse,
  userState
} from '@/store/user'
import { maskPhone } from '@/utils/format'

const houses = computed(() => userState.houses)
const user = computed(() => userState.user)
const avatarText = computed(() => (user.value?.realName || '业').slice(0, 1))

const unreadCount = ref(0)
const showPasswordForm = ref(false)
const submittingPassword = ref(false)
const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

onShow(() => {
  if (!ensureLogin()) return
  loadData()
})

async function loadData() {
  try {
    await loadUserInfo()
    await loadHouses()
  } catch (e) {
    // 请求层已提示
  }
  try {
    unreadCount.value = Number(await getUnreadCount()) || 0
  } catch (e) {
    unreadCount.value = 0
  }
}

function handleSwitchHouse(houseId: number) {
  if (houseId === userState.currentHouseId) return
  switchHouse(houseId)
  uni.showToast({ title: '已切换当前房屋', icon: 'none' })
}

function handleBindHouse() {
  uni.navigateTo({ url: '/pages/login/login' })
}

function togglePassword() {
  showPasswordForm.value = !showPasswordForm.value
}

async function handleUpdatePassword() {
  if (!passwordForm.oldPassword) {
    uni.showToast({ title: '请输入原密码', icon: 'none' })
    return
  }
  if (passwordForm.newPassword.length < 6 || passwordForm.newPassword.length > 32) {
    uni.showToast({ title: '新密码长度需为 6-32 位', icon: 'none' })
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    uni.showToast({ title: '两次输入的新密码不一致', icon: 'none' })
    return
  }
  submittingPassword.value = true
  try {
    await updatePassword(passwordForm.oldPassword, passwordForm.newPassword)
    uni.showToast({ title: '密码修改成功', icon: 'success' })
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    showPasswordForm.value = false
  } catch (e) {
    // 请求层已提示
  } finally {
    submittingPassword.value = false
  }
}

function goNotice() {
  uni.navigateTo({ url: '/pages/notice/list' })
}

function goRepairList() {
  uni.switchTab({ url: '/pages/repair/list' })
}

function handleLogout() {
  uni.showModal({
    title: '退出登录',
    content: '退出后需要重新登录才能查看账单与工单信息',
    success: async (res) => {
      if (!res.confirm) return
      await logoutAction()
      uni.reLaunch({ url: '/pages/login/login' })
    }
  })
}
</script>

<style lang="scss" scoped>
.profile-page {
  padding-bottom: 60rpx;
}

.user-card {
  display: flex;
  align-items: center;
  padding: 36rpx 32rpx;
  border-radius: 28rpx;
  background: linear-gradient(140deg, #2f6bff 0%, #4d8bff 60%, #6fa3ff 100%);
  box-shadow: 0 12rpx 32rpx rgba(47, 107, 255, 0.24);
  color: #ffffff;

  .avatar {
    width: 112rpx;
    height: 112rpx;
    border-radius: 50%;
    background-color: rgba(255, 255, 255, 0.22);
    display: flex;
    align-items: center;
    justify-content: center;

    .avatar-text {
      font-size: 44rpx;
      font-weight: 700;
    }
  }

  .user-main {
    margin-left: 24rpx;
    display: flex;
    flex-direction: column;

    .user-name-row {
      display: flex;
      align-items: center;

      .user-name {
        font-size: 34rpx;
        font-weight: 700;
        margin-right: 16rpx;
      }
    }

    .user-phone {
      margin-top: 12rpx;
      font-size: 24rpx;
      color: rgba(255, 255, 255, 0.82);
    }
  }
}

.house-list {
  .house-item {
    display: flex;
    align-items: center;
    padding: 20rpx;
    border-radius: 16rpx;
    border: 1rpx solid #eef1f6;
    margin-bottom: 16rpx;

    &:last-child {
      margin-bottom: 0;
    }

    &.active {
      border-color: #2f6bff;
      background-color: rgba(47, 107, 255, 0.04);
    }

    .house-icon {
      width: 64rpx;
      height: 64rpx;
      border-radius: 16rpx;
      background-color: #f2f6ff;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 30rpx;
    }

    .house-info {
      flex: 1;
      margin-left: 20rpx;
      display: flex;
      flex-direction: column;
      min-width: 0;

      .house-title-row {
        display: flex;
        align-items: center;

        .house-name {
          font-size: 28rpx;
          font-weight: 600;
          color: #1f2733;
        }

        .primary-tag {
          margin-left: 12rpx;
          padding: 0 10rpx;
          height: 32rpx;
          line-height: 32rpx;
          border-radius: 8rpx;
          background-color: rgba(47, 107, 255, 0.1);
          color: #2f6bff;
          font-size: 18rpx;
        }
      }

      .house-sub {
        margin-top: 8rpx;
        font-size: 22rpx;
        color: #9aa4b2;
      }
    }

    .house-radio {
      width: 40rpx;
      height: 40rpx;
      border-radius: 50%;
      border: 2rpx solid #dfe5ef;
      display: flex;
      align-items: center;
      justify-content: center;

      &.checked {
        border-color: #2f6bff;
        background-color: #2f6bff;
      }

      .radio-check {
        color: #ffffff;
        font-size: 22rpx;
        line-height: 1;
      }
    }
  }
}

.empty-house {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 32rpx 0;

  .empty-house-text {
    font-size: 24rpx;
    color: #9aa4b2;
    margin-bottom: 20rpx;
  }

  .bind-btn {
    padding: 0 40rpx;
    height: 64rpx;
    border-radius: 32rpx;
    background-color: rgba(47, 107, 255, 0.1);
    color: #2f6bff;
    font-size: 24rpx;
    display: flex;
    align-items: center;
    justify-content: center;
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
  }
}

.password-form {
  .field {
    display: flex;
    align-items: center;
    height: 88rpx;
    padding: 0 24rpx;
    margin-bottom: 20rpx;
    border-radius: 16rpx;
    background-color: #f7f9fc;

    .field-label {
      width: 160rpx;
      font-size: 26rpx;
      color: #6b7688;
    }

    .field-input {
      flex: 1;
      font-size: 26rpx;
      color: #1f2733;
    }
  }

  .password-btn {
    height: 80rpx;
    margin-top: 8rpx;
  }
}

.password-tip {
  display: block;
  font-size: 22rpx;
  color: #9aa4b2;
}

.menu-card {
  padding: 8rpx 28rpx;

  .menu-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 26rpx 0;
    border-bottom: 1rpx solid #f2f5fa;

    &:last-child {
      border-bottom: none;
    }

    .menu-label {
      font-size: 28rpx;
      color: #1f2733;
    }

    .menu-right {
      display: flex;
      align-items: center;

      .menu-badge {
        min-width: 36rpx;
        height: 36rpx;
        padding: 0 10rpx;
        border-radius: 18rpx;
        background-color: #ff5a5f;
        color: #ffffff;
        font-size: 20rpx;
        line-height: 36rpx;
        text-align: center;
        margin-right: 10rpx;
      }
    }

    .menu-value {
      font-size: 24rpx;
      color: #9aa4b2;
    }

    .menu-arrow {
      font-size: 30rpx;
      color: #c9d1de;
    }
  }
}

.logout-btn {
  margin-top: 40rpx;
  height: 88rpx;
  border-radius: 44rpx;
  background-color: #ffffff;
  color: #ef4444;
  font-size: 28rpx;
  font-weight: 600;
  box-shadow: 0 6rpx 20rpx rgba(31, 39, 51, 0.04);

  &::after {
    border: none;
  }
}

.input-placeholder {
  color: #b3bcc9;
  font-size: 26rpx;
}
</style>
