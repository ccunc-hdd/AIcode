<template>
  <div class="mobile-login-wrapper">
    <!-- Immersive Animated Background -->
    <div class="bg-pulse"></div>
    <div class="bg-orb orb-1"></div>
    <div class="bg-orb orb-2"></div>

    <div class="content-container">
      <!-- Hero Section -->
      <div class="hero-section">
        <div class="hero-image-wrap">
          <img src="@/assets/images/login-mobile-hero.png" alt="Hero" class="hero-image" />
          <div class="hero-glow"></div>
        </div>
        <div class="brand-info">
          <h1 class="brand-title">慧点点</h1>
          <p class="brand-tagline">智能开发 · 极速构建未来</p>
        </div>
      </div>

      <!-- Glassmorphism Login Card -->
      <div class="login-card">
        <div class="card-header">
          <h2>欢迎登录</h2>
          <div class="header-line"></div>
        </div>

        <van-form @submit="onSubmit" class="custom-form">
          <div class="input-group">
            <van-field
              v-model="loginForm.username"
              name="username"
              placeholder="请输入用户名"
              autocomplete="username"
              :rules="[{ required: true, message: '用户名不能为空' }]"
              class="glass-input"
            >
              <template #left-icon>
                <van-icon name="user-o" class="input-icon" />
              </template>
            </van-field>

            <van-field
              v-model="loginForm.password"
              type="password"
              name="password"
              placeholder="请输入密码"
              autocomplete="current-password"
              :rules="[{ required: true, message: '密码不能为空' }]"
              class="glass-input"
            >
              <template #left-icon>
                <van-icon name="lock" class="input-icon" />
              </template>
            </van-field>
          </div>

          <div class="form-options">
            <van-checkbox v-model="rememberMe" shape="square" icon-size="16px">
              <span class="option-text">记住我</span>
            </van-checkbox>
            <span class="forgot-pass">忘记密码?</span>
          </div>

          <div class="submit-section">
            <van-button 
              round 
              block 
              type="primary" 
              native-type="submit" 
              class="gradient-submit"
              :loading="loading"
              loading-text="登录中..."
            >
              登 录
            </van-button>
          </div>
        </van-form>

        <div class="card-footer">
          <p>还没有账号? <span class="sign-up">立即注册</span></p>
        </div>
      </div>

      <div class="copyright">
        © 2026 Huidiandian Intelligence. All Rights Reserved.
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import useUserStore from '@/store/modules/user'
import { showToast } from 'vant'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const rememberMe = ref(true)

const loginForm = ref({
  username: '',
  password: '',
  code: '',
  uuid: ''
})

const onSubmit = () => {
  loading.value = true
  userStore.login(loginForm.value).then(() => {
    showToast({
      message: '登录成功',
      type: 'success',
      duration: 1000
    })
    setTimeout(() => {
      router.push({ path: '/index' })
    }, 500)
  }).catch((err) => {
    showToast({
      message: err || '登录失败',
      type: 'fail'
    })
  }).finally(() => {
    loading.value = false
  })
}
</script>

<style lang="scss" scoped>
.mobile-login-wrapper {
  min-height: 100vh;
  position: relative;
  background-color: #0F172A; // Slate 900
  overflow: hidden;
  display: flex;
  flex-direction: column;
  font-family: 'Inter', system-ui, -apple-system, sans-serif;
}

/* Immersive Background */
.bg-pulse {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: radial-gradient(circle at 50% 50%, rgba(59, 130, 246, 0.1) 0%, transparent 70%);
  animation: pulse 8s infinite alternate;
  z-index: 1;
}

@keyframes pulse {
  0% { transform: scale(1); opacity: 0.5; }
  100% { transform: scale(1.2); opacity: 0.8; }
}

.bg-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  z-index: 1;
  opacity: 0.4;
}

.orb-1 {
  width: 300px;
  height: 300px;
  background: #7C3AED; // Violet
  top: -100px;
  right: -50px;
  animation: float 10s infinite alternate;
}

.orb-2 {
  width: 250px;
  height: 250px;
  background: #3B82F6; // Blue
  bottom: -50px;
  left: -50px;
  animation: float 12s infinite alternate-reverse;
}

@keyframes float {
  0% { transform: translate(0, 0); }
  100% { transform: translate(20px, 30px); }
}

.content-container {
  position: relative;
  z-index: 10;
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 40px 24px;
}

/* Hero Section */
.hero-section {
  text-align: center;
  margin-bottom: 32px;

  .hero-image-wrap {
    position: relative;
    width: 140px;
    height: 140px;
    margin: 0 auto 20px;
    
    .hero-image {
      width: 100%;
      height: 100%;
      object-fit: contain;
      border-radius: 20%;
      position: relative;
      z-index: 2;
    }

    .hero-glow {
      position: absolute;
      top: 50%;
      left: 50%;
      transform: translate(-50%, -50%);
      width: 160px;
      height: 160px;
      background: rgba(59, 130, 246, 0.3);
      filter: blur(30px);
      z-index: 1;
    }
  }

  .brand-title {
    font-size: 28px;
    font-weight: 800;
    color: #FFFFFF;
    margin: 10px 0 4px;
    letter-spacing: 1px;
    background: linear-gradient(to right, #FFFFFF, #94A3B8);
    -webkit-background-clip: text;
    -webkit-text-fill-color: transparent;
  }

  .brand-tagline {
    font-size: 13px;
    color: #94A3B8;
    font-weight: 500;
  }
}

/* Login Card */
.login-card {
  background: rgba(255, 255, 255, 0.05);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-radius: 24px;
  padding: 32px 24px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.5);

  .card-header {
    margin-bottom: 28px;
    text-align: center;

    h2 {
      font-size: 20px;
      color: #FFFFFF;
      font-weight: 700;
      margin-bottom: 12px;
    }

    .header-line {
      width: 40px;
      height: 3px;
      background: #3B82F6;
      margin: 0 auto;
      border-radius: 2px;
    }
  }
}

.custom-form {
  .input-group {
    margin-bottom: 20px;
  }

  :deep(.glass-input) {
    background: rgba(255, 255, 255, 0.03);
    border: 1px solid rgba(255, 255, 255, 0.08);
    border-radius: 12px;
    margin-bottom: 16px;
    padding: 10px 16px;
    
    .van-field__control {
      color: #FFFFFF;
      font-size: 15px;
      &::placeholder {
        color: #64748B;
      }
    }

    .input-icon {
      font-size: 18px;
      color: #3B82F6;
      margin-right: 12px;
    }

    &::after {
      display: none; // Remove Vant default bottom border
    }
  }
}

.form-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 28px;
  padding: 0 4px;

  .option-text {
    color: #94A3B8;
    font-size: 13px;
  }

  .forgot-pass {
    color: #3B82F6;
    font-size: 13px;
    font-weight: 600;
  }

  :deep(.van-checkbox__icon--checked .van-icon) {
    background-color: #3B82F6;
    border-color: #3B82F6;
  }
}

.submit-section {
  .gradient-submit {
    height: 50px;
    background: linear-gradient(135deg, #3B82F6 0%, #2563EB 100%);
    border: none;
    font-size: 16px;
    font-weight: 700;
    box-shadow: 0 10px 20px -5px rgba(59, 130, 246, 0.5);
    transition: all 0.3s;

    &:active {
      transform: scale(0.98);
      opacity: 0.9;
    }
  }
}

.card-footer {
  margin-top: 24px;
  text-align: center;
  font-size: 14px;
  color: #94A3B8;

  .sign-up {
    color: #3B82F6;
    font-weight: 700;
    margin-left: 4px;
  }
}

.copyright {
  margin-top: auto;
  text-align: center;
  font-size: 11px;
  color: #475569;
  letter-spacing: 0.5px;
  padding-top: 24px;
}
</style>
