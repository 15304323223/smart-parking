<template>
  <div class="page">
    <el-alert type="info" :closable="false" show-icon
              title="这里是当前登录人的资料与密码。登录账号是全局唯一的登录标识，不支持自己修改；忘记密码请让上级管理员重置。" />

    <el-card shadow="never" v-loading="loading">
      <template #header>
        <div class="card-head">
          <span class="card-title">基本资料</span>
          <span class="sub">姓名会显示在右上角用户信息和操作记录里</span>
        </div>
      </template>

      <div class="profile-head">
        <div class="avatar">{{ avatarText }}</div>
        <div>
          <div class="name-row">
            <b>{{ form.realName || form.username }}</b>
            <span class="role-tag" :class="isPlatform ? 'platform' : 'tenant'">{{ roleLabel }}</span>
          </div>
          <div class="sub">{{ tenantText }}</div>
        </div>
      </div>

      <el-form label-width="110px" style="max-width: 560px">
        <el-form-item label="登录账号">
          <el-input :model-value="form.username" disabled>
            <template #append>不可修改</template>
          </el-input>
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="form.realName" maxlength="32" show-word-limit placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="角色">
          <el-input :model-value="roleLabel" disabled />
        </el-form-item>
        <el-form-item label="所属停车场">
          <el-input :model-value="tenantText" disabled />
        </el-form-item>
        <el-form-item label="创建时间">
          <el-input :model-value="form.createTime || '—'" disabled />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="saveProfile">保存资料</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="card-head">
          <span class="card-title">修改密码</span>
          <span class="sub">修改成功后需要用新密码重新登录</span>
        </div>
      </template>

      <el-form ref="pwdRef" :model="pwd" :rules="pwdRules" label-width="110px" style="max-width: 560px">
        <el-form-item label="当前密码" prop="oldPassword">
          <el-input v-model="pwd.oldPassword" type="password" show-password placeholder="请输入当前密码" />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="pwd.newPassword" type="password" show-password placeholder="6-32 位" />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirm">
          <el-input v-model="pwd.confirm" type="password" show-password placeholder="再输入一次新密码" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="changing" @click="submitPassword">修改密码</el-button>
          <el-button @click="resetPwd">清空</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { myProfile, updateMyProfile, changeMyPassword } from '../api'

const router = useRouter()
const loading = ref(false)
const saving = ref(false)
const changing = ref(false)
const pwdRef = ref(null)
const form = ref({ username: '', realName: '', role: '', tenantCode: '', tenantName: '', createTime: '' })
const pwd = ref({ oldPassword: '', newPassword: '', confirm: '' })

const roleLabel = computed(() => {
  if (form.value.role === 'PLATFORM') return '超级管理员'
  return form.value.role === 'ADMIN' ? '租户管理员' : '操作员'
})
const isPlatform = computed(() => form.value.role === 'PLATFORM')
const avatarText = computed(() => (form.value.realName || form.value.username || 'U').trim().slice(0, 1).toUpperCase())
const tenantText = computed(() => {
  if (isPlatform.value) return '平台级账号（可访问全部停车场）'
  return [form.value.tenantCode, form.value.tenantName].filter(Boolean).join(' · ') || '—'
})

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 32, message: '长度 6-32 位', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请再输入一次新密码', trigger: 'blur' },
    {
      validator: (rule, value, cb) => {
        if (value !== pwd.value.newPassword) cb(new Error('两次输入的新密码不一致'))
        else cb()
      },
      trigger: 'blur'
    }
  ]
}

const load = async () => {
  loading.value = true
  try {
    form.value = await myProfile()
  } finally {
    loading.value = false
  }
}

const saveProfile = async () => {
  if (!form.value.realName) {
    ElMessage.warning('姓名不能为空')
    return
  }
  saving.value = true
  try {
    const data = await updateMyProfile({ realName: form.value.realName.trim() })
    form.value = data
    localStorage.setItem('parking_user', data.realName || data.username)
    // 通知布局刷新右上角显示
    window.dispatchEvent(new Event('parking:profile-updated'))
    ElMessage.success('资料已保存')
  } finally {
    saving.value = false
  }
}

const resetPwd = () => {
  pwd.value = { oldPassword: '', newPassword: '', confirm: '' }
  pwdRef.value?.clearValidate()
}

const submitPassword = async () => {
  await pwdRef.value.validate()
  changing.value = true
  try {
    await changeMyPassword({ oldPassword: pwd.value.oldPassword, newPassword: pwd.value.newPassword })
    await ElMessageBox.alert('密码已修改，请使用新密码重新登录。', '修改成功', {
      confirmButtonText: '重新登录',
      type: 'success'
    })
    localStorage.clear()
    router.push('/login')
  } finally {
    changing.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.card-title {
  font-weight: 600;
  color: #0f172a;
}

.card-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
}

.sub {
  font-size: 12px;
  color: #94a3b8;
}

.profile-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 0 18px 2px;
}

.avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  font-weight: 700;
  color: #0f172a;
  background: linear-gradient(135deg, #7dd3fc, #38bdf8);
}

.name-row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  color: #0f172a;
}

.role-tag {
  font-size: 10px;
  font-weight: 500;
  line-height: 1.7;
  padding: 0 6px;
  border-radius: 8px;
}

.role-tag.platform {
  color: #7c3aed;
  background: #f3e8ff;
}

.role-tag.tenant {
  color: #0369a1;
  background: #e0f2fe;
}
</style>
