<template>
  <div class="page-card">
    <div class="page-title">
      <span>计费规则</span>
      <div>
        <el-select v-model="lotId" style="width: 220px" @change="load">
          <el-option v-for="lot in lots" :key="lot.id" :label="lot.lotName" :value="lot.id" />
        </el-select>
        <el-button type="primary" style="margin-left: 10px" :disabled="!lotId" @click="submit">保存规则</el-button>
      </div>
    </div>

    <el-form v-if="form" :model="form" label-width="140px" style="max-width: 560px">
      <el-form-item label="免费时长（分钟）">
        <el-input-number v-model="form.freeMinutes" :min="0" :max="240" />
      </el-form-item>
      <el-form-item label="首段时长（分钟）">
        <el-input-number v-model="form.baseMinutes" :min="1" :max="1440" />
      </el-form-item>
      <el-form-item label="首段价格（元）">
        <el-input-number v-model="form.basePrice" :min="0" :precision="2" :step="1" />
      </el-form-item>
      <el-form-item label="续费单位（分钟）">
        <el-input-number v-model="form.extraUnitMinutes" :min="1" :max="1440" />
      </el-form-item>
      <el-form-item label="单位价格（元）">
        <el-input-number v-model="form.extraUnitPrice" :min="0" :precision="2" :step="0.5" />
      </el-form-item>
      <el-form-item label="24小时封顶（元）">
        <el-input-number v-model="form.dailyCap" :min="0" :precision="2" :step="5" />
      </el-form-item>
      <el-form-item label="启用">
        <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" />
      </el-form-item>
    </el-form>

    <el-alert type="info" :closable="false" style="max-width: 720px"
              title="计费示例：免费 15 分钟；超过后首 60 分钟 5 元，之后每 60 分钟（不足按 1 单位）2 元，每 24 小时封顶 50 元。停放 3 小时 = 5 + 2×2 = 9 元。" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { lotList, getBilling, saveBilling } from '../api'

const lots = ref([])
const lotId = ref(null)
const form = ref(null)

const load = async () => {
  if (!lotId.value) return
  form.value = await getBilling(lotId.value)
}

const submit = async () => {
  await saveBilling(lotId.value, form.value)
  ElMessage.success('规则已保存，下一次计费立即生效')
}

onMounted(async () => {
  lots.value = await lotList()
  if (lots.value.length) {
    lotId.value = lots.value[0].id
    load()
  }
})
</script>
