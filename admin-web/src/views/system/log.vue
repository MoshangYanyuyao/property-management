<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2 class="page-header__title">操作日志</h2>
        <p class="page-header__desc">记录后台账号的关键操作与接口调用情况，便于审计追溯</p>
      </div>
    </div>

    <div class="pm-card filter-bar">
      <el-form :inline="true" @submit.prevent>
        <el-form-item label="操作人">
          <el-input v-model="username" placeholder="用户名" clearable style="width: 150px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="接口路径">
          <el-input v-model="uri" placeholder="如 /bills" clearable style="width: 170px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="结果">
          <el-select v-model="result" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="item in logResultOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间">
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 240px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          <el-button :icon="RefreshRight" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="pm-card">
      <div class="table-toolbar">
        <div class="table-toolbar__left">
          <span class="text-muted">共 {{ total }} 条日志</span>
        </div>
      </div>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="log-detail">
              <div><span class="label">请求参数摘要：</span>{{ row.paramDigest || '-' }}</div>
              <div><span class="label">异常信息：</span>{{ row.errorMsg || '-' }}</div>
              <div><span class="label">TraceId：</span>{{ row.traceId || '-' }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column prop="username" label="操作人" width="110" />
        <el-table-column prop="roleName" label="角色" width="120" show-overflow-tooltip />
        <el-table-column label="请求" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.httpMethod }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="uri" label="接口路径" min-width="200" show-overflow-tooltip />
        <el-table-column prop="operationType" label="操作类型" min-width="120" show-overflow-tooltip />
        <el-table-column label="结果" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="isSuccess(row.result) ? 'success' : 'danger'" size="small">
              {{ row.result === 'SUCCESS' ? '成功' : row.result }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="ip" label="IP" width="130" />
        <el-table-column label="耗时" width="90" align="right">
          <template #default="{ row }">{{ row.costMs }} ms</template>
        </el-table-column>
      </el-table>

      <TablePager v-model:page="page" v-model:size="size" :total="total" @change="loadData" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RefreshRight, Search } from '@element-plus/icons-vue'
import TablePager from '@/components/TablePager.vue'
import { fetchLogs } from '@/api/system'
import type { OperationLog } from '@/types/system'
import { formatDateTime } from '@/utils/format'
import { logResultOptions } from '@/utils/dict'

const loading = ref(false)
const rows = ref<OperationLog[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(20)
const username = ref('')
const uri = ref('')
const result = ref('')
const dateRange = ref<[string, string] | null>(null)

function isSuccess(value: string): boolean {
  return value === 'SUCCESS' || value === '200' || value === '1'
}

async function loadData(): Promise<void> {
  loading.value = true
  try {
    const data = await fetchLogs({
      username: username.value,
      uri: uri.value,
      result: result.value || undefined,
      start: dateRange.value?.[0],
      end: dateRange.value?.[1],
      page: page.value,
      size: size.value
    })
    rows.value = data.records
    total.value = data.total
  } catch {
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search(): void {
  page.value = 1
  loadData()
}

function resetQuery(): void {
  username.value = ''
  uri.value = ''
  result.value = ''
  dateRange.value = null
  page.value = 1
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.log-detail {
  padding: 8px 16px;
  font-size: 13px;
  line-height: 1.9;
  color: var(--pm-text);
  word-break: break-all;
}

.log-detail .label {
  color: var(--pm-text-secondary);
}
</style>
