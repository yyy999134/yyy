<template>
  <div class="login-page">
    <div class="login-wrapper">
      <div class="login-left">
        <div class="brand-section">
          <div class="brand-icon">
            <TrendingUp :size="48" />
          </div>
          <h1 class="brand-title">股票策略系统</h1>
          <p class="brand-subtitle">智能投资分析平台</p>
          
          <div class="features-list">
            <div class="feature-item">
              <div class="feature-icon">
                <BarChart2 :size="20" />
              </div>
              <div class="feature-content">
                <h3>智能分析</h3>
                <p>AI驱动的股票分析</p>
              </div>
            </div>
            <div class="feature-item">
              <div class="feature-icon">
                <Shield :size="20" />
              </div>
              <div class="feature-content">
                <h3>安全可靠</h3>
                <p>企业级安全保障</p>
              </div>
            </div>
            <div class="feature-item">
              <div class="feature-icon">
                <Zap :size="20" />
              </div>
              <div class="feature-content">
                <h3>实时监控</h3>
                <p>市场动态实时掌握</p>
              </div>
            </div>
          </div>
        </div>
      </div>
      
      <div class="login-right">
        <div class="login-card">
          <div class="card-header">
            <h2>欢迎回来</h2>
            <p>请登录您的账号继续</p>
          </div>

          <form class="login-form" @submit.prevent="handleLogin">
            <div class="form-group">
              <label>用户名</label>
              <div class="input-wrapper">
                <User :size="18" class="input-icon" />
                <input
                  v-model="loginForm.username"
                  type="text"
                  placeholder="请输入用户名"
                  :class="{ 'input-error': errors.username }"
                />
              </div>
              <span v-if="errors.username" class="error-text">{{ errors.username }}</span>
            </div>

            <div class="form-group">
              <label>密码</label>
              <div class="input-wrapper">
                <Lock :size="18" class="input-icon" />
                <input
                  v-model="loginForm.password"
                  :type="showPassword ? 'text' : 'password'"
                  placeholder="请输入密码"
                  :class="{ 'input-error': errors.password }"
                />
                <button type="button" class="password-toggle" @click="showPassword = !showPassword">
                  <Eye v-if="!showPassword" :size="18" />
                  <EyeOff v-else :size="18" />
                </button>
              </div>
              <span v-if="errors.password" class="error-text">{{ errors.password }}</span>
            </div>

            <div class="form-group">
              <label>验证码</label>
              <div class="captcha-wrapper">
                <div class="input-wrapper captcha-input-wrapper">
                  <ShieldCheck :size="18" class="input-icon" />
                  <input
                    v-model="loginForm.captchaCode"
                    type="text"
                    placeholder="请输入验证码"
                    class="captcha-input"
                    :class="{ 'input-error': errors.captchaCode }"
                  />
                </div>
                <div class="captcha-image-wrapper" @click="refreshCaptcha" title="点击刷新验证码">
                  <img
                    :src="captchaImage"
                    alt="验证码"
                    class="captcha-image"
                  />
                  <div class="captcha-refresh">
                    <RefreshCw :size="14" />
                  </div>
                </div>
              </div>
              <span v-if="errors.captchaCode" class="error-text">{{ errors.captchaCode }}</span>
            </div>

            <div v-if="loginError" class="error-message">
              <AlertCircle :size="16" />
              <span>{{ loginError }}</span>
            </div>

            <button type="submit" class="btn btn-primary btn-login" :disabled="loading">
              <span v-if="loading" class="loading-spinner"></span>
              <span v-else>登 录</span>
            </button>

            <div class="login-footer">
              <span>还没有账号？</span>
              <router-link to="/register" class="link-primary">立即注册</router-link>
            </div>
          </form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { TrendingUp, BarChart2, Shield, Zap, User, Lock, Eye, EyeOff, ShieldCheck, RefreshCw, AlertCircle } from 'lucide-vue-next';
import { authApi } from '../services/api';

const router = useRouter();
const loginForm = ref({
  username: '',
  password: '',
  captchaCode: '',
  captchaId: ''
});
const captchaImage = ref('');
const errors = ref({});
const loginError = ref('');
const loading = ref(false);
const showPassword = ref(false);

const refreshCaptcha = async () => {
  try {
    const response = await authApi.getCaptcha();
    if (response.data) {
      captchaImage.value = response.data.captchaImage;
      loginForm.value.captchaId = response.data.captchaId;
    }
  } catch (error) {
    console.error('获取验证码失败:', error);
  }
};

const validateForm = () => {
  errors.value = {};
  let isValid = true;

  if (!loginForm.value.username.trim()) {
    errors.value.username = '请输入用户名';
    isValid = false;
  } else if (!/^[a-zA-Z0-9]+$/.test(loginForm.value.username)) {
    errors.value.username = '用户名只能包含字母和数字';
    isValid = false;
  }

  if (!loginForm.value.password) {
    errors.value.password = '请输入密码';
    isValid = false;
  }

  if (!loginForm.value.captchaCode.trim()) {
    errors.value.captchaCode = '请输入验证码';
    isValid = false;
  }

  return isValid;
};

const handleLogin = async () => {
  if (!validateForm()) return;

  loading.value = true;
  loginError.value = '';

  try {
    const response = await authApi.login({
      username: loginForm.value.username,
      password: loginForm.value.password,
      captchaCode: loginForm.value.captchaCode,
      captchaId: loginForm.value.captchaId
    });

    if (response.data && response.data.success) {
      localStorage.setItem('token', response.data.data.token);
      localStorage.setItem('username', response.data.data.username);
      localStorage.setItem('role', response.data.data.role);
      router.push('/');
    } else {
      loginError.value = response.data?.message || '登录失败';
      refreshCaptcha();
    }
  } catch (error) {
    if (error.response?.data?.message) {
      loginError.value = error.response.data.message;
    } else {
      loginError.value = '登录失败，请稍后重试';
    }
    refreshCaptcha();
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  refreshCaptcha();
});
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #0f0c29 0%, #302b63 50%, #24243e 100%);
  padding: 20px;
}

.login-wrapper {
  display: flex;
  width: 100%;
  max-width: 1000px;
  min-height: 600px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 24px;
  overflow: hidden;
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.5);
  backdrop-filter: blur(10px);
}

.login-left {
  flex: 1;
  background: linear-gradient(135deg, rgba(59, 130, 246, 0.1) 0%, rgba(147, 51, 234, 0.1) 100%);
  padding: 60px 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-right: 1px solid rgba(255, 255, 255, 0.1);
}

.brand-section {
  text-align: center;
  color: white;
}

.brand-icon {
  width: 80px;
  height: 80px;
  margin: 0 auto 24px;
  background: linear-gradient(135deg, #3b82f6 0%, #8b5cf6 100%);
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 10px 40px rgba(59, 130, 246, 0.4);
}

.brand-title {
  font-size: 32px;
  font-weight: 700;
  margin-bottom: 12px;
  background: linear-gradient(135deg, #fff 0%, #a5b4fc 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.brand-subtitle {
  font-size: 16px;
  color: rgba(255, 255, 255, 0.7);
  margin-bottom: 48px;
}

.features-list {
  display: flex;
  flex-direction: column;
  gap: 24px;
  text-align: left;
}

.feature-item {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  padding: 16px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 12px;
  transition: all 0.3s;
}

.feature-item:hover {
  background: rgba(255, 255, 255, 0.1);
  transform: translateX(8px);
}

.feature-icon {
  width: 40px;
  height: 40px;
  background: linear-gradient(135deg, #3b82f6 0%, #8b5cf6 100%);
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.feature-content h3 {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 4px;
}

.feature-content p {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.6);
}

.login-right {
  flex: 1;
  padding: 60px 40px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.login-card {
  width: 100%;
  max-width: 380px;
}

.card-header {
  margin-bottom: 32px;
}

.card-header h2 {
  font-size: 28px;
  font-weight: 700;
  color: white;
  margin-bottom: 8px;
}

.card-header p {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.6);
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.form-group label {
  font-size: 13px;
  font-weight: 500;
  color: rgba(255, 255, 255, 0.8);
}

.input-wrapper {
  position: relative;
  display: flex;
  align-items: center;
}

.input-icon {
  position: absolute;
  left: 14px;
  color: rgba(255, 255, 255, 0.4);
  pointer-events: none;
}

.form-group input {
  width: 100%;
  padding: 14px 14px 14px 44px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.05);
  color: white;
  font-size: 14px;
  outline: none;
  transition: all 0.3s;
}

.form-group input::placeholder {
  color: rgba(255, 255, 255, 0.4);
}

.form-group input:focus {
  border-color: rgba(59, 130, 246, 0.6);
  background: rgba(255, 255, 255, 0.08);
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.1);
}

.form-group input.input-error {
  border-color: rgba(239, 68, 68, 0.6);
}

.password-toggle {
  position: absolute;
  right: 12px;
  background: none;
  border: none;
  color: rgba(255, 255, 255, 0.4);
  cursor: pointer;
  padding: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.password-toggle:hover {
  color: rgba(255, 255, 255, 0.7);
}

.error-text {
  font-size: 12px;
  color: #f87171;
}

.captcha-wrapper {
  display: flex;
  gap: 12px;
}

.captcha-input-wrapper {
  flex: 1;
}

.captcha-image-wrapper {
  position: relative;
  width: 110px;
  height: 48px;
  border-radius: 10px;
  overflow: hidden;
  cursor: pointer;
  border: 1px solid rgba(255, 255, 255, 0.1);
  transition: all 0.3s;
}

.captcha-image-wrapper:hover {
  border-color: rgba(59, 130, 246, 0.6);
}

.captcha-image-wrapper:hover .captcha-refresh {
  opacity: 1;
}

.captcha-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.captcha-refresh {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  opacity: 0;
  transition: opacity 0.3s;
}

.error-message {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px;
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid rgba(239, 68, 68, 0.3);
  border-radius: 10px;
  color: #f87171;
  font-size: 13px;
}

.btn-login {
  width: 100%;
  padding: 14px;
  font-size: 15px;
  font-weight: 600;
  border-radius: 10px;
  background: linear-gradient(135deg, #3b82f6 0%, #8b5cf6 100%);
  border: none;
  color: white;
  cursor: pointer;
  transition: all 0.3s;
  position: relative;
  overflow: hidden;
}

.btn-login:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 10px 30px rgba(59, 130, 246, 0.4);
}

.btn-login:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.loading-spinner {
  display: inline-block;
  width: 20px;
  height: 20px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.login-footer {
  text-align: center;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.6);
  margin-top: 8px;
}

.link-primary {
  color: #60a5fa;
  text-decoration: none;
  font-weight: 500;
  margin-left: 4px;
  transition: color 0.3s;
}

.link-primary:hover {
  color: #93c5fd;
  text-decoration: underline;
}

@media (max-width: 768px) {
  .login-wrapper {
    flex-direction: column;
    max-width: 480px;
  }
  
  .login-left {
    border-right: none;
    border-bottom: 1px solid rgba(255, 255, 255, 0.1);
    padding: 40px 24px;
  }
  
  .features-list {
    display: none;
  }
  
  .login-right {
    padding: 40px 24px;
  }
}
</style>