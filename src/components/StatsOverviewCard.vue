<template>
  <el-card class="stats-card" shadow="hover">
    <template #header>
      <div class="card-header">
        <span>运行统计看板</span>
        <el-button type="primary" link @click="$emit('refresh')">刷新</el-button>
      </div>
    </template>

    <el-row :gutter="12" class="summary-row">
      <el-col :xs="12" :sm="6">
        <div class="metric-item">
          <div class="metric-label">总检测记录</div>
          <div class="metric-value">{{ stats.total_records ?? 0 }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="metric-item">
          <div class="metric-label">今日检测</div>
          <div class="metric-value">{{ stats.today_count ?? 0 }}</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="metric-item">
          <div class="metric-label">平均推理耗时</div>
          <div class="metric-value">{{ stats.avg_inference_time ?? 0 }} ms</div>
        </div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="metric-item">
          <div class="metric-label">平均置信度</div>
          <div class="metric-value">{{ formatPercent(stats.avg_confidence) }}</div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="12" class="chart-row">
      <el-col :xs="24" :lg="10">
        <div class="chart-panel">
          <div class="sub-title">类别统计饼图</div>
          <v-chart class="chart" :option="pieOption" autoresize />
        </div>
      </el-col>
      <el-col :xs="24" :lg="14">
        <div class="chart-panel">
          <div class="trend-header">
            <span class="sub-title">检测量趋势</span>
            <el-radio-group v-model="trendMode" size="small">
              <el-radio-button label="daily">每日</el-radio-button>
              <el-radio-button label="weekly">每周</el-radio-button>
              <el-radio-button label="monthly">每月</el-radio-button>
            </el-radio-group>
          </div>
          <v-chart class="chart trend-chart" :option="lineOption" autoresize />
        </div>
      </el-col>
    </el-row>

    <el-divider />

    <div class="sub-title">来源分布</div>
    <div class="source-row">
      <div v-for="(count, source) in sourceDistribution" :key="source" class="source-item">
        <span class="name">{{ sourceLabel(source) }}</span>
        <el-tag>{{ count }}</el-tag>
      </div>
    </div>
  </el-card>
</template>

<script setup>
import { computed, provide, ref } from 'vue'
import VChart, { THEME_KEY } from 'vue-echarts'
import { CanvasRenderer } from 'echarts/renderers'
import { PieChart, LineChart } from 'echarts/charts'
import {
  GridComponent,
  LegendComponent,
  TitleComponent,
  ToolboxComponent,
  TooltipComponent,
} from 'echarts/components'
import { use } from 'echarts/core'

use([
  CanvasRenderer,
  PieChart,
  LineChart,
  GridComponent,
  LegendComponent,
  TitleComponent,
  ToolboxComponent,
  TooltipComponent,
])

defineOptions({
  components: {
    VChart,
  },
})

const props = defineProps({
  stats: {
    type: Object,
    default: () => ({}),
  },
})

defineEmits(['refresh'])

provide(THEME_KEY, 'light')

const trendMode = ref('daily')

const sourceDistribution = computed(() => props.stats.source_distribution || {})
const classDistribution = computed(() => props.stats.class_distribution || {})
const trendSeries = computed(() => props.stats.trend_series || {})

const pieData = computed(() => {
  const items = Object.entries(classDistribution.value).map(([name, value]) => ({
    name,
    value,
  }))

  if (items.length) {
    return items
  }

  return [{ name: '暂无数据', value: 0 }]
})

const activeTrendData = computed(() => trendSeries.value[trendMode.value] || [])

const pieOption = computed(() => ({
  backgroundColor: 'transparent',
  tooltip: {
    trigger: 'item',
    formatter: '{b}<br/>数量: {c}<br/>占比: {d}%',
  },
  legend: {
    bottom: 0,
    left: 'center',
    itemWidth: 12,
    textStyle: {
      color: '#4b5563',
    },
  },
  series: [
    {
      name: '类别统计',
      type: 'pie',
      radius: ['38%', '70%'],
      center: ['50%', '44%'],
      avoidLabelOverlap: true,
      label: {
        show: true,
        formatter: '{b}\n{c}',
        color: '#334155',
        fontSize: 12,
      },
      labelLine: {
        length: 14,
        length2: 10,
      },
      itemStyle: {
        borderRadius: 10,
        borderColor: '#ffffff',
        borderWidth: 2,
      },
      color: ['#2563eb', '#14b8a6', '#f59e0b', '#ef4444', '#8b5cf6', '#64748b'],
      data: pieData.value,
    },
  ],
}))

const lineOption = computed(() => ({
  backgroundColor: 'transparent',
  tooltip: {
    trigger: 'axis',
  },
  grid: {
    left: '6%',
    right: '4%',
    top: 30,
    bottom: 30,
    containLabel: true,
  },
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: activeTrendData.value.map((item) => item.label),
    axisLine: {
      lineStyle: {
        color: '#cbd5e1',
      },
    },
    axisLabel: {
      color: '#64748b',
    },
  },
  yAxis: {
    type: 'value',
    minInterval: 1,
    axisLine: {
      show: false,
    },
    splitLine: {
      lineStyle: {
        color: '#e2e8f0',
      },
    },
    axisLabel: {
      color: '#64748b',
    },
  },
  series: [
    {
      name: '检测量',
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 8,
      lineStyle: {
        width: 3,
        color: '#0f766e',
      },
      itemStyle: {
        color: '#14b8a6',
      },
      areaStyle: {
        color: 'rgba(20, 184, 166, 0.18)',
      },
      data: activeTrendData.value.map((item) => item.count),
    },
  ],
}))

const sourceLabel = (value) => {
  if (value === 'upload') return '图片上传'
  if (value === 'camera') return '摄像头'
  return value || '未知'
}

const formatPercent = (value) => {
  const num = Number(value || 0)
  return `${Math.round(num * 100)}%`
}
</script>

<style scoped>
.stats-card {
  margin-bottom: 16px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-weight: 600;
}

.summary-row {
  margin-bottom: 8px;
}

.metric-item {
  background: linear-gradient(160deg, #f7f9fc 0%, #eef5ff 100%);
  border: 1px solid #dbe7ff;
  border-radius: 10px;
  padding: 12px;
  margin-bottom: 8px;
}

.metric-label {
  font-size: 13px;
  color: #606266;
}

.metric-value {
  margin-top: 6px;
  font-size: 20px;
  font-weight: 700;
  color: #1e3a5f;
}

.chart-row {
  margin-top: 6px;
}

.chart-panel {
  height: 100%;
  padding: 14px;
  border-radius: 12px;
  background: linear-gradient(180deg, #ffffff 0%, #f8fbff 100%);
  border: 1px solid #dbe7ff;
}

.trend-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 8px;
}

.sub-title {
  margin-bottom: 10px;
  font-weight: 600;
  color: #1f2937;
}

.chart {
  width: 100%;
  height: 320px;
}

.trend-chart {
  height: 320px;
}

.source-row {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 10px;
}

.source-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #f7f9fc;
  border-radius: 8px;
  padding: 10px 12px;
}

.name {
  color: #303133;
  font-size: 14px;
}

@media (max-width: 900px) {
  .trend-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .chart {
    height: 280px;
  }
}
</style>
