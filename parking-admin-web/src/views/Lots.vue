<template>
  <div class="page-card">
    <div class="page-title">
      <span>车场列表</span>
      <el-button type="primary" @click="openDialog()">新增车场</el-button>
    </div>

    <div class="toolbar">
      <el-input v-model="keyword" placeholder="车场名称 / 编码" clearable style="width: 220px"
                @keyup.enter="load" @clear="load" />
      <el-button @click="load">查询</el-button>
    </div>

    <el-table :data="rows" v-loading="loading">
      <el-table-column prop="lotCode" label="编码" width="110" />
      <el-table-column prop="lotName" label="车场名称" min-width="160" />
      <el-table-column prop="address" label="地址" min-width="200" show-overflow-tooltip />
      <el-table-column label="车位" width="130">
        <template #default="{ row }">
          <el-tag type="success" size="small">{{ row.freeSpace }} 空闲</el-tag>
          <span style="margin-left:6px;color:#9ca3af">/ {{ row.totalSpace }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '营业中' : '停业' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="openTime" label="营业时间" width="150">
        <template #default="{ row }">{{ row.openTime }} - {{ row.closeTime }}</template>
      </el-table-column>
      <el-table-column label="操作" width="210" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="$router.push(`/lot/${row.id}`)">车位图</el-button>
          <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination style="margin-top: 14px; justify-content: flex-end" layout="total, prev, pager, next"
                   :total="total" :page-size="pageSize" :current-page="pageNum"
                   @current-change="onPageChange" />

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑车场' : '新增车场'" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="车场编码">
          <el-input v-model="form.lotCode" placeholder="如 LOT002" />
        </el-form-item>
        <el-form-item label="车场名称">
          <el-input v-model="form.lotName" />
        </el-form-item>
        <el-form-item label="地址">
          <el-input v-model="form.address" />
        </el-form-item>
        <el-form-item label="营业时间">
          <el-input v-model="form.openTime" style="width: 100px" />
          <span style="margin: 0 8px">-</span>
          <el-input v-model="form.closeTime" style="width: 100px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="营业"
                     inactive-text="停业" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { lotPage, lotCreate, lotUpdate, lotDelete } from '../api'

const rows = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const loading = ref(false)
const dialogVisible = ref(false)

const emptyForm = () => ({
  id: null, lotCode: '', lotName: '', address: '', openTime: '00:00', closeTime: '24:00', status: 1
})
const form = ref(emptyForm())

const load = async () => {
  loading.value = true
  try {
    const data = await lotPage({ pageNum: pageNum.value, pageSize: pageSize.value, keyword: keyword.value })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const onPageChange = (page) => {
  pageNum.value = page
  load()
}

const openDialog = (row) => {
  form.value = row ? { ...row } : emptyForm()
  dialogVisible.value = true
}

const submit = async () => {
  if (!form.value.lotCode || !form.value.lotName) {
    ElMessage.warning('编码和名称不能为空')
    return
  }
  if (form.value.id) {
    await lotUpdate(form.value)
  } else {
    await lotCreate(form.value)
  }
  ElMessage.success('保存成功')
  dialogVisible.value = false
  load()
}

const remove = async (row) => {
  await ElMessageBox.confirm(`确认删除车场「${row.lotName}」？会同时删除其车位数据`, '提示', { type: 'warning' })
  await lotDelete(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
