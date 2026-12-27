<template>
  <div class="page">
    <el-alert type="info" :closable="false" show-icon
              title="签约车辆出场时自动扣款并直接开闸，无需扫码缴费；解约后恢复为需要手动缴费才能出场。" />

    <el-card shadow="never">
      <el-form inline @submit.prevent>
        <el-form-item label="车牌">
          <el-input v-model="query.plateNo" placeholder="支持模糊，如 沪A" clearable style="width: 160px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="已签约" :value="1" />
            <el-option label="已解约" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="load">查询</el-button>
          <el-button @click="dialog = true">签约车牌</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column prop="plateNo" label="车牌" width="130" />
        <el-table-column label="扣款渠道" width="130">
          <template #default="{ row }">{{ channelText(row.channel) }}</template>
        </el-table-column>
        <el-table-column prop="signTime" label="签约时间" min-width="170" />
        <el-table-column prop="cancelTime" label="解约时间" min-width="170">
          <template #default="{ row }">{{ row.cancelTime || '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '已签约' : '已解约' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 1" link type="danger" @click="cancel(row)">解约</el-button>
            <el-button v-else link type="primary" @click="sign(row.plateNo)">重新签约</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pager" layout="total, prev, pager, next, sizes" :total="total"
                     v-model:current-page="query.pageNum" v-model:page-size="query.pageSize"
                     @current-change="load" @size-change="load" />
    </el-card>

    <el-dialog v-model="dialog" title="签约无感支付" width="420px">
      <el-form label-width="90px">
        <el-form-item label="车牌号" required>
          <el-input v-model="plateNo" placeholder="如 沪A12345" />
        </el-form-item>
        <el-form-item label="扣款渠道">
          <el-select v-model="channel" style="width: 100%">
            <el-option label="微信支付（免密代扣）" value="WECHAT" />
            <el-option label="支付宝（免密代扣）" value="ALIPAY" />
            <el-option label="钱包余额" value="WALLET" />
          </el-select>
        </el-form-item>
      </el-form>
      <div class="note">演示环境为模拟签约，不调用真实支付渠道的协议签署接口。</div>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="sign()">确认签约</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { autopayCancel, autopayPage, autopaySign } from '../api'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const plateNo = ref('')
const channel = ref('WECHAT')

const query = reactive({ pageNum: 1, pageSize: 10, plateNo: '', status: null })

const channelText = (v) => ({ WECHAT: '微信支付', ALIPAY: '支付宝', WALLET: '钱包余额' }[v] || v || '-')

const load = async () => {
  loading.value = true
  try {
    const data = await autopayPage(query)
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

const sign = async (plate) => {
  const target = plate || plateNo.value
  if (!target) {
    ElMessage.warning('请输入车牌号')
    return
  }
  saving.value = true
  try {
    await autopaySign({ plateNo: target, channel: channel.value })
    ElMessage.success(`${target} 签约成功，出场将自动扣款开闸`)
    dialog.value = false
    plateNo.value = ''
    load()
  } finally {
    saving.value = false
  }
}

const cancel = async (row) => {
  await ElMessageBox.confirm(`确认解约 ${row.plateNo} 的无感支付？解约后出场需手动缴费。`, '提示', {
    type: 'warning'
  })
  await autopayCancel(row.plateNo)
  ElMessage.success('已解约')
  load()
}

onMounted(load)
</script>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.pager {
  margin-top: 12px;
  justify-content: flex-end;
}

.note {
  color: #94a3b8;
  font-size: 12px;
  padding-left: 8px;
}
</style>
