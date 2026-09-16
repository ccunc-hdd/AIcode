<template>
  <div class="profile-page">
    <!-- 用户信息头部 -->
    <header class="profile-header">
      <div class="header-user">
        <div class="avatar-wrap" @click="triggerAvatarUpload">
          <van-image round width="64" height="64" :src="userStore.avatar" class="user-avatar">
            <template #error>
              <div class="avatar-fallback"><van-icon name="user-o" size="28" /></div>
            </template>
          </van-image>
          <span class="avatar-edit"><van-icon name="photograph" size="12" /></span>
          <van-loading v-if="avatarUploading" class="avatar-loading" size="20px" color="#fff" />
        </div>
        <div class="user-meta">
          <h2 class="user-name">{{ profile.nickName || userStore.nickName || '未设置昵称' }}</h2>
          <span class="user-account">账号：{{ profile.userName || userStore.name || '-' }}</span>
        </div>
      </div>
      <input ref="avatarInputRef" type="file" accept="image/*" class="avatar-input" @change="onAvatarChange" />
    </header>

    <main class="profile-main">
      <!-- 个人信息（对齐电脑端左侧信息卡） -->
      <section class="section-card">
        <div class="card-header">
          <h3 class="card-title">个人信息</h3>
        </div>
        <van-cell-group :border="false" class="info-group">
          <van-cell title="用户名称" :value="profile.userName || '-'" />
          <van-cell title="手机号码" :value="profile.phonenumber || '-'" />
          <van-cell title="用户邮箱" :value="profile.email || '-'" />
          <van-cell title="所属部门" :value="deptText" />
          <van-cell title="所属角色" :value="roleGroup || '-'" />
          <van-cell title="创建日期" :value="profile.createTime || '-'" />
        </van-cell-group>
      </section>

      <!-- 操作入口 -->
      <section class="section-card">
        <van-cell-group :border="false" class="action-group">
          <van-cell title="修改资料" icon="edit" is-link @click="openEditProfile" />
          <van-cell title="修改密码" icon="lock" is-link @click="openResetPwd" />
        </van-cell-group>
      </section>
    </main>

    <!-- 修改资料弹窗 -->
    <van-popup v-model:show="editVisible" position="bottom" round class="form-popup">
      <div class="popup-panel">
        <div class="panel-header">
          <h3>修改资料</h3>
          <van-icon name="cross" @click="editVisible = false" />
        </div>
        <van-form @submit="submitProfile" class="popup-form">
          <van-cell-group :border="false">
            <van-field v-model="editForm.nickName" label="用户昵称" placeholder="请输入用户昵称" maxlength="30"
              :rules="[{ required: true, message: '用户昵称不能为空' }]" />
            <van-field v-model="editForm.phonenumber" label="手机号码" placeholder="请输入手机号码" maxlength="11" type="tel"
              :rules="phoneRules" />
            <van-field v-model="editForm.email" label="邮箱" placeholder="请输入邮箱" maxlength="50" :rules="emailRules" />
            <van-field name="sex" label="性别">
              <template #input>
                <van-radio-group v-model="editForm.sex" direction="horizontal">
                  <van-radio name="0">男</van-radio>
                  <van-radio name="1">女</van-radio>
                </van-radio-group>
              </template>
            </van-field>
          </van-cell-group>
          <div class="panel-footer">
            <van-button round block type="primary" native-type="submit" :loading="saving">保存</van-button>
          </div>
        </van-form>
      </div>
    </van-popup>

    <!-- 修改密码弹窗 -->
    <van-popup v-model:show="pwdVisible" position="bottom" round class="form-popup">
      <div class="popup-panel">
        <div class="panel-header">
          <h3>修改密码</h3>
          <van-icon name="cross" @click="pwdVisible = false" />
        </div>
        <van-form @submit="submitPwd" class="popup-form">
          <van-cell-group :border="false">
            <van-field v-model="pwdForm.oldPassword" label="旧密码" placeholder="请输入旧密码" type="password"
              :rules="[{ required: true, message: '旧密码不能为空' }]" />
            <van-field v-model="pwdForm.newPassword" label="新密码" placeholder="请输入新密码" type="password"
              :rules="newPwdRules" />
            <van-field v-model="pwdForm.confirmPassword" label="确认密码" placeholder="请确认新密码" type="password"
              :rules="confirmPwdRules" />
          </van-cell-group>
          <div class="panel-footer">
            <van-button round block type="primary" native-type="submit" :loading="pwdSaving">保存</van-button>
          </div>
        </van-form>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { showSuccessToast, showFailToast } from 'vant'
import { getUserProfile, updateUserProfile, updateUserPwd, uploadAvatar } from '@/api/system/user'
import useUserStore from '@/store/modules/user'

const route = useRoute()
const userStore = useUserStore()

const profile = ref({})
const roleGroup = ref('')
const postGroup = ref('')

/** 所属部门展示：部门 / 岗位组（对齐电脑端信息卡） */
const deptText = computed(() => {
  const dept = profile.value && profile.value.dept
  if (!dept || !dept.deptName) return '-'
  return postGroup.value ? `${dept.deptName} / ${postGroup.value}` : dept.deptName
})

const fetchProfile = () => {
  getUserProfile().then(res => {
    profile.value = res.data || {}
    roleGroup.value = res.roleGroup || ''
    postGroup.value = res.postGroup || ''
  }).catch(() => {})
}

// ===== 头像上传 =====
const avatarInputRef = ref(null)
const avatarUploading = ref(false)

const triggerAvatarUpload = () => {
  if (avatarUploading.value) return
  avatarInputRef.value && avatarInputRef.value.click()
}

const onAvatarChange = (e) => {
  const file = e.target.files && e.target.files[0]
  // 重置以便重复选择同一文件
  e.target.value = ''
  if (!file) return
  if (file.type.indexOf('image/') === -1) {
    showFailToast('文件格式错误，请上传图片类型，如：JPG，PNG 后缀的文件')
    return
  }
  const formData = new FormData()
  formData.append('avatarfile', file, file.name)
  avatarUploading.value = true
  uploadAvatar(formData).then(response => {
    userStore.avatar = import.meta.env.VITE_APP_BASE_API + response.imgUrl
    showSuccessToast('修改成功')
  }).catch(() => {
    showFailToast('头像上传失败')
  }).finally(() => {
    avatarUploading.value = false
  })
}

// ===== 修改资料 =====
const editVisible = ref(false)
const saving = ref(false)
const editForm = reactive({
  nickName: '',
  phonenumber: '',
  email: '',
  sex: '0'
})

const phoneRules = [
  { required: true, message: '手机号码不能为空' },
  { pattern: /^1[3|4|5|6|7|8|9][0-9]\d{8}$/, message: '请输入正确的手机号码' }
]
const emailRules = [
  { required: true, message: '邮箱地址不能为空' },
  { pattern: /^\w+([-+.]\w+)*@\w+([-.]\w+)*\.\w+([-.]\w+)*$/, message: '请输入正确的邮箱地址' }
]

const openEditProfile = () => {
  editForm.nickName = profile.value.nickName || ''
  editForm.phonenumber = profile.value.phonenumber || ''
  editForm.email = profile.value.email || ''
  editForm.sex = profile.value.sex || '0'
  editVisible.value = true
}

const submitProfile = () => {
  saving.value = true
  updateUserProfile({
    nickName: editForm.nickName,
    phonenumber: editForm.phonenumber,
    email: editForm.email,
    sex: editForm.sex
  }).then(() => {
    Object.assign(profile.value, {
      nickName: editForm.nickName,
      phonenumber: editForm.phonenumber,
      email: editForm.email,
      sex: editForm.sex
    })
    userStore.nickName = editForm.nickName
    editVisible.value = false
    showSuccessToast('修改成功')
  }).catch(() => {
    showFailToast('修改失败')
  }).finally(() => {
    saving.value = false
  })
}

// ===== 修改密码 =====
const pwdVisible = ref(false)
const pwdSaving = ref(false)
const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const newPwdRules = [
  { required: true, message: '新密码不能为空' },
  { pattern: /^.{6,20}$/, message: '长度在 6 到 20 个字符' },
  { pattern: /^[^<>"'|\\]+$/, message: '不能包含非法字符：< > " \' \\ |' }
]
const confirmPwdRules = [
  { required: true, message: '确认密码不能为空' },
  { validator: (val) => val === pwdForm.newPassword || '两次输入的密码不一致' }
]

const openResetPwd = () => {
  pwdForm.oldPassword = ''
  pwdForm.newPassword = ''
  pwdForm.confirmPassword = ''
  pwdVisible.value = true
}

const submitPwd = () => {
  pwdSaving.value = true
  updateUserPwd(pwdForm.oldPassword, pwdForm.newPassword).then(() => {
    pwdVisible.value = false
    showSuccessToast('修改成功')
  }).catch(() => {
    showFailToast('修改失败')
  }).finally(() => {
    pwdSaving.value = false
  })
}

onMounted(() => {
  fetchProfile()
  // 初始密码/过期密码场景由 user store 携带 activeTab=resetPwd 直达修改密码
  if (route.params && route.params.activeTab === 'resetPwd') {
    openResetPwd()
  }
})
</script>

<style lang="scss" scoped>
.profile-page {
  min-height: 100vh;
  background-color: #F8FAFC;
  padding-bottom: 80px;
}

/* 头部 */
.profile-header {
  background: linear-gradient(180deg, #0F172A 0%, #1E293B 100%);
  color: #fff;
  padding: 36px 20px 28px;
  border-bottom-left-radius: 32px;
  border-bottom-right-radius: 32px;
}

.header-user {
  display: flex;
  align-items: center;
  gap: 16px;
}

.avatar-wrap {
  position: relative;
  width: 64px;
  height: 64px;
  flex-shrink: 0;

  .user-avatar {
    border: 2px solid rgba(255, 255, 255, 0.25);
    border-radius: 50%;
    overflow: hidden;
  }

  .avatar-fallback {
    width: 100%;
    height: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
    background: #334155;
    color: #94A3B8;
    border-radius: 50%;
  }

  .avatar-edit {
    position: absolute;
    right: -2px;
    bottom: -2px;
    width: 22px;
    height: 22px;
    border-radius: 50%;
    background: #3B82F6;
    display: flex;
    align-items: center;
    justify-content: center;
    border: 2px solid #1E293B;
  }

  .avatar-loading {
    position: absolute;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    background: rgba(0, 0, 0, 0.45);
    border-radius: 50%;
  }
}

.avatar-input {
  display: none;
}

.user-meta {
  min-width: 0;

  .user-name {
    font-size: 20px;
    font-weight: 800;
    margin: 0;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .user-account {
    display: block;
    margin-top: 6px;
    font-size: 13px;
    color: #94A3B8;
  }
}

/* 主体 */
.profile-main {
  padding: 16px;
}

.section-card {
  background: #fff;
  border-radius: 20px;
  padding: 6px 8px 8px;
  margin-bottom: 16px;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.02);

  .card-header {
    padding: 12px 8px 4px;
  }

  .card-title {
    margin: 0;
    font-size: 15px;
    font-weight: 800;
    color: #1E293B;
  }
}

/* 只读信息行：标签浅灰 + 值深色加粗 */
.info-group {
  :deep(.van-cell) {
    padding: 12px 8px;
    font-size: 14px;

    &::after {
      display: none;
    }
  }

  :deep(.van-cell__title) {
    flex: 0 0 80px;
    color: #64748B;
  }

  :deep(.van-cell__value) {
    color: #1E293B;
    font-weight: 600;
    word-break: break-all;
  }
}

/* 操作行 */
.action-group {
  :deep(.van-cell) {
    padding: 14px 8px;
    font-size: 14px;

    &::after {
      display: none;
    }
  }

  :deep(.van-cell__title) {
    color: #1E293B;
    font-weight: 600;
  }

  :deep(.van-cell__left-icon) {
    font-size: 18px;
    color: #3B82F6;
    margin-right: 10px;
  }
}

/* 弹窗表单 */
.form-popup {
  .popup-panel {
    padding-bottom: env(safe-area-inset-bottom);
  }

  .panel-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px 16px 4px;

    h3 {
      margin: 0;
      font-size: 16px;
      font-weight: 800;
      color: #1E293B;
    }

    .van-icon {
      color: #94A3B8;
      font-size: 18px;
    }
  }

  .popup-form {
    padding: 8px 0 16px;

    :deep(.van-cell) {
      padding: 12px 16px;
    }

    :deep(.van-field__label) {
      width: 6em;
      color: #334155;
    }
  }

  .panel-footer {
    padding: 12px 16px 0;
  }
}
</style>
