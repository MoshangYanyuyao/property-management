<template>
  <view class="login-page">
    <!-- 顶部品牌区 -->
    <view class="hero" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="brand">
        <view class="logo">社</view>
        <view class="brand-text">
          <text class="brand-title">智慧社区</text>
          <text class="brand-sub">业主服务小程序</text>
        </view>
      </view>
      <text class="hero-title">便捷缴费 · 一键报修</text>
      <text class="hero-desc">登录后可查看房屋账单、在线缴费、提交报修并跟踪工单进度</text>
    </view>

    <view class="panel">
      <!-- 第一步：微信授权登录 -->
      <view v-if="step === 'login'" class="card login-card">
        <text class="card-heading">手机号登录</text>
        <text class="card-tip">演示环境使用模拟微信授权，请输入手机号匹配业主身份</text>

        <view class="field">
          <text class="field-label">手机号</text>
          <input
            v-model="phone"
            class="field-input"
            type="number"
            maxlength="11"
            placeholder="请输入 11 位手机号"
            placeholder-class="input-placeholder"
          />
        </view>

        <button class="btn-primary login-btn" :disabled="logging" @tap="handleLogin">
          {{ logging ? '登录中...' : '微信授权登录' }}
        </button>

        <view class="agreement" @tap="agreed = !agreed">
          <view class="checkbox" :class="{ checked: agreed }">
            <text v-if="agreed" class="checkbox-icon">✓</text>
          </view>
          <text class="agreement-text">我已阅读并同意《业主服务协议》与《隐私政策》</text>
        </view>

        <view class="switch-entry" @tap="step = 'bind'">
          <text>尚未绑定房屋？去绑定</text>
        </view>
      </view>

      <!-- 第二步：房屋绑定 -->
      <view v-else class="card bind-card">
        <text class="card-heading">绑定房屋</text>
        <text class="card-tip">请填写房屋与业主信息，完成业主身份绑定后即可查看账单</text>

        <view class="field">
          <text class="field-label">楼栋房号</text>
          <input
            v-model="bindForm.houseNo"
            class="field-input"
            placeholder="如 3栋2单元1802"
            placeholder-class="input-placeholder"
          />
        </view>

        <view class="field">
          <text class="field-label">业主姓名</text>
          <input
            v-model="bindForm.name"
            class="field-input"
            placeholder="请输入业主姓名"
            placeholder-class="input-placeholder"
          />
        </view>

        <view class="field">
          <text class="field-label">手机号</text>
          <input
            v-model="bindForm.phone"
            class="field-input"
            type="number"
            maxlength="11"
            placeholder="请输入手机号"
            placeholder-class="input-placeholder"
          />
        </view>

        <button class="btn-primary login-btn" :disabled="binding" @tap="handleBind">
          {{ binding ? '绑定中...' : '提交绑定' }}
        </button>

        <view class="switch-entry" @tap="step = 'login'">
          <text>返回登录</text>
        </view>
      </view>

      <text class="demo-tip">演示账号提示：使用与后台业主手机号一致的号码即可登录</text>
    </view>
  </view>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { selfBindHouse } from '@/api/owner'
import { initUserState, loadHouses, loadUserInfo, loginByWechat, userState } from '@/store/user'

const step = ref<'login' | 'bind'>('login')
const phone = ref('')
const agreed = ref(true)
const logging = ref(false)
const binding = ref(false)
const statusBarHeight = ref(0)

const bindForm = reactive({
  houseNo: '',
  name: '',
  phone: ''
})

onLoad(() => {
  const systemInfo = uni.getSystemInfoSync()
  statusBarHeight.value = systemInfo.statusBarHeight || 0
  initUserState()
  if (userState.token) {
    checkBindingState()
  }
})

/** 已有登录态时判断是否已绑定房屋 */
async function checkBindingState() {
  try {
    const info = await loadUserInfo()
    if (info.ownerId) {
      const houses = await loadHouses()
      if (houses.length) {
        goHome()
        return
      }
    }
    step.value = 'bind'
    bindForm.name = info.realName || ''
    bindForm.phone = info.phone || phone.value
  } catch (e) {
    step.value = 'login'
  }
}

/** 获取微信登录 code；H5 等环境不支持 uni.login 时回退为演示码 */
function getWechatCode(): Promise<string> {
  return new Promise((resolve) => {
    uni.login({
      provider: 'weixin',
      success: (res) => resolve(res.code || ''),
      fail: () => resolve('')
    })
  })
}

async function handleLogin() {
  if (!/^1[3-9]\d{9}$/.test(phone.value)) {
    uni.showToast({ title: '请输入正确的手机号', icon: 'none' })
    return
  }
  if (!agreed.value) {
    uni.showToast({ title: '请先同意业主服务协议', icon: 'none' })
    return
  }
  logging.value = true
  try {
    let code = await getWechatCode()
    if (!code) {
      // 演示模式：非微信环境使用本地模拟 code，后端会返回模拟 token
      code = `DEMO_CODE_${Date.now()}`
      uni.showToast({ title: '当前环境使用模拟微信授权', icon: 'none' })
    }
    const result = await loginByWechat(code, phone.value)
    if (result.user?.ownerId) {
      const houses = await loadHouses()
      if (houses.length) {
        goHome()
        return
      }
    }
    // 未绑定业主身份或房屋，引导到绑定页
    step.value = 'bind'
    bindForm.name = result.user?.realName || ''
    bindForm.phone = result.user?.phone || phone.value
  } catch (e) {
    // 错误提示已在请求层统一处理
  } finally {
    logging.value = false
  }
}

async function handleBind() {
  if (!bindForm.houseNo.trim()) {
    uni.showToast({ title: '请输入楼栋房号', icon: 'none' })
    return
  }
  if (!bindForm.name.trim()) {
    uni.showToast({ title: '请输入业主姓名', icon: 'none' })
    return
  }
  if (!/^1[3-9]\d{9}$/.test(bindForm.phone)) {
    uni.showToast({ title: '请输入正确的手机号', icon: 'none' })
    return
  }
  binding.value = true
  try {
    await selfBindHouse({
      houseNo: bindForm.houseNo.trim(),
      name: bindForm.name.trim(),
      phone: bindForm.phone
    })
    await loadUserInfo()
    await loadHouses()
    uni.showToast({ title: '绑定成功', icon: 'success' })
    setTimeout(() => goHome(), 600)
  } catch (e) {
    // 请求层已提示
  } finally {
    binding.value = false
  }
}

function goHome() {
  uni.reLaunch({ url: '/pages/index/index' })
}
</script>

<style lang="scss" scoped>
.login-page {
  min-height: 100vh;
  background-color: #f5f7fb;
}

.hero {
  height: 460rpx;
  padding: 0 48rpx;
  background: linear-gradient(160deg, #2f6bff 0%, #4d8bff 55%, #6fa3ff 100%);
  border-bottom-left-radius: 48rpx;
  border-bottom-right-radius: 48rpx;
  display: flex;
  flex-direction: column;
  justify-content: center;

  .brand {
    display: flex;
    align-items: center;
    margin-bottom: 40rpx;

    .logo {
      width: 88rpx;
      height: 88rpx;
      border-radius: 24rpx;
      background-color: rgba(255, 255, 255, 0.22);
      color: #ffffff;
      font-size: 44rpx;
      font-weight: 700;
      display: flex;
      align-items: center;
      justify-content: center;
    }

    .brand-text {
      margin-left: 24rpx;
      display: flex;
      flex-direction: column;

      .brand-title {
        color: #ffffff;
        font-size: 36rpx;
        font-weight: 700;
        letter-spacing: 2rpx;
      }

      .brand-sub {
        color: rgba(255, 255, 255, 0.8);
        font-size: 22rpx;
        margin-top: 6rpx;
      }
    }
  }

  .hero-title {
    color: #ffffff;
    font-size: 44rpx;
    font-weight: 700;
    line-height: 1.4;
  }

  .hero-desc {
    margin-top: 16rpx;
    color: rgba(255, 255, 255, 0.82);
    font-size: 24rpx;
    line-height: 1.6;
  }
}

.panel {
  padding: 0 32rpx 60rpx;
  margin-top: -56rpx;

  .card {
    padding: 40rpx 36rpx;
  }

  .card-heading {
    display: block;
    font-size: 34rpx;
    font-weight: 700;
    color: #1f2733;
  }

  .card-tip {
    display: block;
    margin-top: 12rpx;
    margin-bottom: 36rpx;
    font-size: 24rpx;
    color: #9aa4b2;
    line-height: 1.6;
  }

  .field {
    display: flex;
    align-items: center;
    height: 96rpx;
    padding: 0 24rpx;
    margin-bottom: 24rpx;
    border-radius: 20rpx;
    background-color: #f7f9fc;

    .field-label {
      width: 150rpx;
      font-size: 28rpx;
      color: #6b7688;
    }

    .field-input {
      flex: 1;
      font-size: 28rpx;
      color: #1f2733;
    }
  }

  .login-btn {
    margin-top: 12rpx;
  }

  .agreement {
    display: flex;
    align-items: flex-start;
    margin-top: 28rpx;

    .checkbox {
      width: 32rpx;
      height: 32rpx;
      border-radius: 8rpx;
      border: 1rpx solid #c9d1de;
      display: flex;
      align-items: center;
      justify-content: center;
      margin-right: 12rpx;
      flex-shrink: 0;
      margin-top: 4rpx;

      &.checked {
        background-color: #2f6bff;
        border-color: #2f6bff;
      }

      .checkbox-icon {
        color: #ffffff;
        font-size: 22rpx;
        line-height: 1;
      }
    }

    .agreement-text {
      font-size: 22rpx;
      color: #9aa4b2;
      line-height: 1.6;
    }
  }

  .switch-entry {
    margin-top: 32rpx;
    text-align: center;
    font-size: 24rpx;
    color: #2f6bff;
  }

  .demo-tip {
    display: block;
    margin-top: 32rpx;
    text-align: center;
    font-size: 22rpx;
    color: #b3bcc9;
    line-height: 1.6;
  }
}

.input-placeholder {
  color: #b3bcc9;
  font-size: 28rpx;
}
</style>
