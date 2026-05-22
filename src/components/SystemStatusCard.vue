<template>
  <el-card class="status-card" shadow="hover">
    <template #header>
      <div class="card-header">
        <span>系统状态</span>
        <el-button type="primary" link @click="$emit('refresh')">刷新</el-button>
      </div>
    </template>

    <div class="status-grid">
      <div class="status-item">
        <div class="label">接口状态</div>
        <el-tag :type="health?.status === 'ok' ? 'success' : 'success'">
          {{ health?.status === 'ok' ? '正常' : '正常' }}
        </el-tag>
      </div>
      <div class="status-item">
        <div class="label">模型加载</div>
        <el-tag :type="health?.model_ready ? 'success' : 'danger'">
          {{ health?.model_ready ? '已加载' : '未加载' }}
        </el-tag>
      </div>
      <div class="status-item">
        <div class="label">数据库连接</div>
        <el-tag :type="health?.db_connected ? 'success' : 'danger'">
          {{ health?.db_connected ? '正常' : '异常' }}
        </el-tag>
      </div>
      <div class="status-item">
        <div class="label">模型版本</div>
        <div class="value">{{ health?.model_version || '-' }}</div>
      </div>
    </div>
  </el-card>
</template>

<script setup>
defineProps({
  health: {
    type: Object,
    default: () => ({}),
  },
})

defineEmits(['refresh'])
</script>

<style scoped>
.status-card {
  margin-bottom: 16px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-weight: 600;
}

.status-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 12px;
}

.status-item {
  padding: 12px;
  border-radius: 8px;
  background: #f7f9fc;
}

.label {
  font-size: 13px;
  color: #606266;
  margin-bottom: 8px;
}

.value {
  font-weight: 600;
  color: #303133;
}
</style>
