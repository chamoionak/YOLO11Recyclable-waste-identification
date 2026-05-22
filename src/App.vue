<template>
  <div id="app">
    <el-container class="page">
      <el-header class="header">
        <div class="title-group">
          <h1>基于 YOLO11 的可回收垃圾分类系统</h1>
          <p>Vue3 + Flask + MySQL | 图片检测 + 摄像头实时检测</p>
        </div>
        <div class="header-actions">
          <el-button type="warning" @click="historyVisible = true">历史记录</el-button>
          <el-button type="primary" plain @click="refreshDashboard">刷新看板</el-button>
        </div>
      </el-header>

      <el-main class="main">
        <system-status-card :health="health" @refresh="fetchHealth" />
        <stats-overview-card :stats="stats" @refresh="fetchStats" />

        <el-tabs v-model="activeTab" class="workbench-tabs">
          <el-tab-pane label="图片上传检测" name="upload">
            <upload-detection-panel @detected="handleDetected" />
          </el-tab-pane>
          <el-tab-pane label="摄像头实时检测" name="camera">
            <camera-detection-panel @detected="handleDetected" />
          </el-tab-pane>
        </el-tabs>

        <detection-result-panel
          :result="currentResult"
          :original-image="currentOriginalImage"
          :class-infos="classInfos"
        />

        <el-card shadow="never" class="guide-card">
          <template #header>
            <div class="guide-header">可回收垃圾分类指南</div>
          </template>
          <el-row :gutter="12">
            <el-col :xs="24" :sm="12" :md="8" v-for="item in classInfos" :key="item.en">
              <div class="guide-item" :style="{ borderLeftColor: item.color }">
                <div class="guide-title">
                  <span class="icon">{{ item.icon }}</span>
                  <div>
                    <strong>{{ item.cn }}</strong>
                    <p>{{ item.en }}</p>
                  </div>
                </div>
                <div class="guide-desc">{{ item.description }}</div>
                <div class="guide-tags">
                  <el-tag size="small" v-for="ex in item.examples" :key="ex" effect="plain">{{ ex }}</el-tag>
                </div>
              </div>
            </el-col>
          </el-row>
        </el-card>
      </el-main>

      <el-footer class="footer">
        2026 基于图像的可回收垃圾分类系统
      </el-footer>
    </el-container>

    <history-dialog
      v-model="historyVisible"
      :class-options="classInfos"
      @select-record="handleDetected"
    />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'

import { getClasses, getHealth, getStatsOverview } from '@/api'
import { CLASS_INFOS } from '@/constants/classInfo'

import CameraDetectionPanel from '@/components/CameraDetectionPanel.vue'
import DetectionResultPanel from '@/components/DetectionResultPanel.vue'
import HistoryDialog from '@/components/HistoryDialog.vue'
import StatsOverviewCard from '@/components/StatsOverviewCard.vue'
import SystemStatusCard from '@/components/SystemStatusCard.vue'
import UploadDetectionPanel from '@/components/UploadDetectionPanel.vue'

const activeTab = ref('upload')
const historyVisible = ref(false)

const health = ref({})
const stats = ref({})
const classInfos = ref(CLASS_INFOS)

const currentResult = ref(null)
const currentOriginalImage = ref('')

const fetchHealth = async () => {
  try {
    const response = await getHealth()
    health.value = response.data?.data || {}
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '系统状态获取失败')
  }
}

const fetchStats = async () => {
  try {
    const response = await getStatsOverview()
    stats.value = response.data?.data || {}
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '统计信息获取失败')
  }
}

const fetchClasses = async () => {
  try {
    const response = await getClasses()
    const classes = response.data?.data?.classes || []
    if (!classes.length) return

    classInfos.value = CLASS_INFOS.map((item) => {
      const fromApi = classes.find((classItem) => classItem.en === item.en)
      if (!fromApi) return item
      return {
        ...item,
        cn: fromApi.cn,
        color: fromApi.color,
      }
    })
  } catch (error) {
    ElMessage.warning('类别信息获取失败，已使用本地默认配置')
  }
}

const handleDetected = (payload) => {
  currentOriginalImage.value = payload.originalImage || payload.result?.original_image || ''
  currentResult.value = payload.result || null
  fetchStats()
}

const refreshDashboard = () => {
  fetchHealth()
  fetchStats()
}

onMounted(() => {
  fetchHealth()
  fetchStats()
  fetchClasses()
})
</script>

<style lang="scss">
* {
  box-sizing: border-box;
}

body {
  margin: 0;
}

#app {
  font-family: 'Microsoft YaHei', 'PingFang SC', sans-serif;
  min-height: 100vh;
  background: linear-gradient(135deg, #eef4ff 0%, #f9fbfd 100%);
  color: #303133;
}

.page {
  min-height: 100vh;
}

.header {
  height: auto !important;
  min-height: 86px;
  background: linear-gradient(120deg, #1f4a7c 0%, #2f7ecb 100%);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 20px;
}

.title-group h1 {
  margin: 0;
  font-size: 26px;
}

.title-group p {
  margin: 6px 0 0;
  opacity: 0.9;
  font-size: 13px;
}

.header-actions {
  display: flex;
  gap: 8px;
}

.main {
  max-width: 1360px;
  width: 100%;
  margin: 0 auto;
  padding: 18px;
}

.workbench-tabs {
  margin-top: 8px;
}

.guide-card {
  margin-top: 16px;
  border-radius: 10px;
}

.guide-header {
  font-weight: 600;
}

.guide-item {
  background: #fff;
  border-left: 4px solid #409eff;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 12px;
  min-height: 170px;
}

.guide-title {
  display: flex;
  align-items: center;
  gap: 10px;
}

.guide-title p {
  margin: 4px 0 0;
  font-size: 12px;
  color: #909399;
}

.icon {
  font-size: 20px;
}

.guide-desc {
  margin: 8px 0;
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
}

.guide-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.footer {
  height: 58px !important;
  background: #1f2937;
  color: #d1d5db;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
}

@media (max-width: 900px) {
  .header {
    flex-direction: column;
    align-items: flex-start;
  }

  .title-group h1 {
    font-size: 22px;
  }
}
</style>
