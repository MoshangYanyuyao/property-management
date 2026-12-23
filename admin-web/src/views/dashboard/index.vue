<template>
  <div class="page-container" v-loading="loading">
    <div class="page-header">
      <div>
        <h2 class="page-header__title">{{ header.title }}</h2>
        <p class="page-header__desc">{{ header.desc }}　统计截止 {{ updatedAt }}</p>
      </div>
      <el-button :icon="Refresh" @click="loadData">刷新数据</el-button>
    </div>

    <div class="metric-grid">
      <div v-for="metric in metrics" :key="metric.label" class="metric-card">
        <div class="metric-card__label">{{ metric.label }}</div>
        <div class="metric-card__value" :class="metric.tone">
          {{ metric.value }}
        </div>
        <div class="metric-card__extra">{{ metric.extra }}</div>
      </div>
    </div>

    <!-- 管理员 / 财务：社区整体经营趋势与账单结构 -->
    <el-row v-if="scope === 'ADMIN' || scope === 'FINANCE'" :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="14">
        <div class="pm-card">
          <div class="pm-card__title">
            <h3>近 6 个月应收 / 已收趋势</h3>
            <span class="text-muted">单位：元</span>
          </div>
          <ChartBox :option="trendOption" height="320px" />
        </div>
      </el-col>
      <el-col :xs="24" :lg="10">
        <div class="pm-card">
          <div class="pm-card__title">
            <h3>账单状态分布</h3>
            <span class="text-muted">按账单张数</span>
          </div>
          <ChartBox :option="billStatusOption" height="320px" />
        </div>
      </el-col>
    </el-row>

    <el-row v-if="scope === 'ADMIN'" :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="10">
        <div class="pm-card">
          <div class="pm-card__title">
            <h3>收款方式分布</h3>
            <span class="text-muted">按收款金额</span>
          </div>
          <ChartBox :option="payMethodOption" height="300px" />
        </div>
      </el-col>
      <el-col :xs="24" :lg="14">
        <div class="pm-card">
          <div class="pm-card__title">
            <h3>报修类型分布</h3>
            <span class="text-muted">按工单数量</span>
          </div>
          <ChartBox :option="repairTypeOption" height="300px" />
        </div>
      </el-col>
    </el-row>

    <!-- 财务：收款方式结构 -->
    <el-row v-if="scope === 'FINANCE'" :gutter="16" class="chart-row">
      <el-col :span="24">
        <div class="pm-card">
          <div class="pm-card__title">
            <h3>收款方式分布</h3>
            <span class="text-muted">按收款金额</span>
          </div>
          <ChartBox :option="payMethodOption" height="280px" />
        </div>
      </el-col>
    </el-row>

    <!-- 客服：我的收款流水 + 报修类型（用于派单） -->
    <el-row v-if="scope === 'SERVICE'" :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="12">
        <div class="pm-card">
          <div class="pm-card__title">
            <h3>我近 7 天收款</h3>
            <span class="text-muted">单位：元</span>
          </div>
          <ChartBox :option="myAmountOption" height="300px" />
        </div>
      </el-col>
      <el-col :xs="24" :lg="12">
        <div class="pm-card">
          <div class="pm-card__title">
            <h3>报修类型分布</h3>
            <span class="text-muted">按工单数量</span>
          </div>
          <ChartBox :option="repairTypeOption" height="300px" />
        </div>
      </el-col>
    </el-row>

    <!-- 维修工：我的维修费收入趋势 + 我的工单状态 -->
    <el-row v-if="scope === 'REPAIR'" :gutter="16" class="chart-row">
      <el-col :xs="24" :lg="14">
        <div class="pm-card">
          <div class="pm-card__title">
            <h3>近 6 个月我的维修费收入</h3>
            <span class="text-muted">单位：元</span>
          </div>
          <ChartBox :option="myAmountOption" height="300px" />
        </div>
      </el-col>
      <el-col :xs="24" :lg="10">
        <div class="pm-card">
          <div class="pm-card__title">
            <h3>我的工单状态</h3>
            <span class="text-muted">按工单数量</span>
          </div>
          <ChartBox :option="myOrderStatusOption" height="300px" />
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import type { EChartsOption } from 'echarts'
import { Refresh } from '@element-plus/icons-vue'
import ChartBox from '@/components/ChartBox.vue'
import { fetchDashboardSummary } from '@/api/stat'
import type { DashboardSummary } from '@/types/system'
import { formatMoney, formatPercent, nowDateTime } from '@/utils/format'
import { labelOf, repairTypeOptions } from '@/utils/dict'

const loading = ref(false)
const summary = ref<DashboardSummary | null>(null)
const updatedAt = ref(nowDateTime())
const scope = ref<DashboardSummary['scope']>('ADMIN')

interface MetricCard {
  label: string
  value: string
  extra: string
  tone?: string
}

const header = computed(() => {
  switch (scope.value) {
    case 'FINANCE':
      return { title: '财务看板', desc: '收费、核销与欠费对账视角' }
    case 'SERVICE':
      return {
        title: '客服工作台',
        desc: '仅展示我经手的收款与单据，以及待派单、待验收事项'
      }
    case 'REPAIR':
      return { title: '我的维修看板', desc: '仅展示我名下工单与维修费收入' }
    default:
      return { title: '数据看板', desc: '社区整体经营与运维总览' }
  }
})

const metrics = computed<MetricCard[]>(() => {
  const data = summary.value
  if (!data) return []
  switch (data.scope) {
    case 'FINANCE':
      return [
        { label: '应收总额', value: formatMoney(data.receivableTotal), extra: '全部账单应收合计' },
        {
          label: '已收总额',
          value: formatMoney(data.receivedTotal),
          extra: `${data.billCount} 张账单`
        },
        {
          label: '待收金额',
          value: formatMoney(data.pendingTotal),
          extra: '未结清账单余额',
          tone: 'text-warning'
        },
        {
          label: '欠费金额',
          value: formatMoney(data.arrearsTotal),
          extra: `欠费账单 ${data.arrearsCount} 张`,
          tone: 'text-danger'
        },
        {
          label: '今日收款',
          value: formatMoney(data.todayReceived),
          extra: `${data.todayPaymentCount} 笔收款`
        },
        {
          label: '今日笔数',
          value: String(data.todayPaymentCount),
          extra: '现金 + 线上收款'
        },
        {
          label: '待处理工单',
          value: String(data.pendingOrderCount),
          extra: '涉及工单费用归集',
          tone: 'text-warning'
        },
        {
          label: '工单完成率',
          value: formatPercent(data.completionRate),
          extra: `已完成 ${data.completedOrderCount} 个`,
          tone: 'text-success'
        }
      ]
    case 'SERVICE':
      return [
        {
          label: '我的今日收款',
          value: formatMoney(data.myTodayReceived),
          extra: `${data.myTodayPaymentCount} 笔由我经办`
        },
        {
          label: '我的本月收款',
          value: formatMoney(data.myMonthReceived),
          extra: `${data.myPaymentCount} 笔收款流水`,
          tone: 'text-success'
        },
        {
          label: '本月我开的收据',
          value: String(data.myReceiptCount),
          extra: '按经办人统计'
        },
        {
          label: '待派单工单',
          value: String(data.pendingDispatchCount),
          extra: '需联系维修师傅',
          tone: 'text-warning'
        },
        {
          label: '待验收工单',
          value: String(data.pendingAcceptCount),
          extra: '需联系业主验收',
          tone: 'text-warning'
        }
      ]
    case 'REPAIR':
      return [
        {
          label: '我的工单总数',
          value: String(data.myOrderCount),
          extra: `待处理 ${data.myPendingOrderCount} 个`
        },
        {
          label: '待验收',
          value: String(data.pendingAcceptCount),
          extra: '等业主确认',
          tone: 'text-warning'
        },
        {
          label: '已完成',
          value: String(data.myCompletedOrderCount),
          extra: `完成率 ${formatPercent(data.completionRate)}`,
          tone: 'text-success'
        },
        { label: '今日维修费', value: formatMoney(data.myIncomeToday), extra: '今天完工结算' },
        { label: '近 7 天维修费', value: formatMoney(data.myIncomeWeek), extra: '近一周累计' },
        { label: '本月维修费', value: formatMoney(data.myIncomeMonth), extra: '当月累计' },
        { label: '今年维修费', value: formatMoney(data.myIncomeYear), extra: '年度累计' }
      ]
    default:
      return [
        { label: '应收总额', value: formatMoney(data.receivableTotal), extra: '全部账单应收合计' },
        {
          label: '已收总额',
          value: formatMoney(data.receivedTotal),
          extra: `今日收款 ${formatMoney(data.todayReceived)}（${data.todayPaymentCount} 笔）`
        },
        {
          label: '待收金额',
          value: formatMoney(data.pendingTotal),
          extra: '未结清账单余额',
          tone: 'text-warning'
        },
        {
          label: '欠费金额',
          value: formatMoney(data.arrearsTotal),
          extra: `欠费账单 ${data.arrearsCount} 张`,
          tone: 'text-danger'
        },
        { label: '账单总数', value: String(data.billCount), extra: '含各类收费项目' },
        {
          label: '待处理工单',
          value: String(data.pendingOrderCount),
          extra: '待受理 / 处理中',
          tone: 'text-warning'
        },
        {
          label: '紧急工单',
          value: String(data.urgentOrderCount),
          extra: '需优先处理',
          tone: 'text-danger'
        },
        {
          label: '工单完成率',
          value: formatPercent(data.completionRate),
          extra: `已完成 ${data.completedOrderCount} 个`,
          tone: 'text-success'
        }
      ]
  }
})

const trendOption = computed<EChartsOption>(() => {
  const trend = summary.value?.monthTrend ?? []
  return {
    tooltip: {
      trigger: 'axis',
      valueFormatter: (value) => formatMoney(Number(value))
    },
    legend: { data: ['应收金额', '已收金额'], right: 0 },
    grid: { left: 12, right: 18, top: 44, bottom: 8, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: trend.map((item) => item.period),
      axisLine: { lineStyle: { color: '#e5e7eb' } },
      axisLabel: { color: '#6b7280' }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#f0f2f7' } },
      axisLabel: { color: '#6b7280' }
    },
    series: [
      {
        name: '应收金额',
        type: 'line',
        smooth: true,
        symbolSize: 7,
        data: trend.map((item) => item.receivable),
        itemStyle: { color: '#2f6bff' },
        areaStyle: { color: 'rgba(47,107,255,0.12)' }
      },
      {
        name: '已收金额',
        type: 'line',
        smooth: true,
        symbolSize: 7,
        data: trend.map((item) => item.received),
        itemStyle: { color: '#38b26d' },
        areaStyle: { color: 'rgba(56,178,109,0.12)' }
      }
    ]
  }
})

const billStatusOption = computed<EChartsOption>(() => {
  const rows = summary.value?.billStatusDistribution ?? []
  return {
    tooltip: { trigger: 'item', formatter: '{b}：{c} 张（{d}%）' },
    legend: { orient: 'vertical', right: 0, top: 'center' },
    series: [
      {
        type: 'pie',
        radius: ['45%', '68%'],
        center: ['38%', '52%'],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: '#fff', borderWidth: 2 },
        label: { show: false },
        data: rows.map((row) => ({ name: row.label, value: row.count }))
      }
    ]
  }
})

const payMethodOption = computed<EChartsOption>(() => {
  const rows = summary.value?.payMethodDistribution ?? []
  return {
    tooltip: {
      trigger: 'item',
      formatter: (params) => {
        const item = params as { name: string; value: number; percent: number }
        return `${item.name}：${formatMoney(item.value)}（${item.percent}%）`
      }
    },
    legend: { orient: 'vertical', right: 0, top: 'center' },
    series: [
      {
        type: 'pie',
        radius: '62%',
        center: ['38%', '52%'],
        itemStyle: { borderColor: '#fff', borderWidth: 2 },
        label: { show: false },
        data: rows.map((row) => ({ name: row.label, value: row.amount }))
      }
    ]
  }
})

const repairTypeOption = computed<EChartsOption>(() => {
  const rows = summary.value?.repairTypeDistribution ?? []
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: '{b}：{c} 个工单' },
    grid: { left: 12, right: 20, top: 30, bottom: 8, containLabel: true },
    xAxis: {
      type: 'category',
      data: rows.map((row) => row.label || labelOf(repairTypeOptions, row.key) || row.key),
      axisLine: { lineStyle: { color: '#e5e7eb' } },
      axisLabel: { color: '#6b7280', interval: 0 }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#f0f2f7' } },
      axisLabel: { color: '#6b7280' }
    },
    series: [
      {
        name: '工单数',
        type: 'bar',
        barWidth: 26,
        itemStyle: { borderRadius: [6, 6, 0, 0], color: '#2f6bff' },
        data: rows.map((row) => row.count)
      }
    ]
  }
})

const myAmountOption = computed<EChartsOption>(() => {
  const rows = summary.value?.myTrend ?? []
  const isService = scope.value === 'SERVICE'
  return {
    tooltip: {
      trigger: 'axis',
      valueFormatter: (value) => formatMoney(Number(value)),
      axisPointer: { type: 'shadow' }
    },
    grid: { left: 12, right: 20, top: 30, bottom: 8, containLabel: true },
    xAxis: {
      type: 'category',
      data: rows.map((item) => item.period),
      axisLine: { lineStyle: { color: '#e5e7eb' } },
      axisLabel: { color: '#6b7280' }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: '#f0f2f7' } },
      axisLabel: { color: '#6b7280' }
    },
    series: [
      {
        name: isService ? '我的收款' : '我的维修费',
        type: isService ? 'line' : 'bar',
        smooth: true,
        symbolSize: 7,
        barWidth: 26,
        itemStyle: {
          color: '#2f6bff',
          borderRadius: isService ? 0 : [6, 6, 0, 0]
        },
        areaStyle: isService ? { color: 'rgba(47,107,255,0.12)' } : undefined,
        data: rows.map((item) => item.received)
      }
    ]
  }
})

const myOrderStatusOption = computed<EChartsOption>(() => {
  const rows = summary.value?.myOrderStatusDistribution ?? []
  return {
    tooltip: { trigger: 'item', formatter: '{b}：{c} 个（{d}%）' },
    legend: { orient: 'vertical', right: 0, top: 'center' },
    series: [
      {
        type: 'pie',
        radius: '62%',
        center: ['38%', '52%'],
        itemStyle: { borderColor: '#fff', borderWidth: 2 },
        label: { show: false },
        data: rows.map((row) => ({ name: row.label, value: row.count }))
      }
    ]
  }
})

async function loadData(): Promise<void> {
  loading.value = true
  try {
    const data = await fetchDashboardSummary()
    summary.value = data
    scope.value = data.scope ?? 'ADMIN'
    updatedAt.value = nowDateTime()
  } catch {
    summary.value = null
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.metric-card {
  background: #fff;
  border: 1px solid var(--pm-border);
  border-radius: var(--pm-radius);
  padding: 16px 18px;
}

.metric-card__label {
  font-size: 13px;
  color: var(--pm-text-secondary);
}

.metric-card__value {
  margin: 10px 0 6px;
  font-size: 24px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
  color: #16233b;
}

.metric-card__extra {
  font-size: 12px;
  color: var(--pm-text-secondary);
}

.chart-row {
  margin-top: 16px;
}

@media (max-width: 1200px) {
  .metric-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .metric-grid {
    grid-template-columns: 1fr;
  }
}
</style>
