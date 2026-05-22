<template>
  <el-card v-if="result" shadow="hover" class="result-card">
    <template #header>
      <div class="card-header">
        <span>检测结果</span>
        <el-tag type="success">共检测 {{ result.count }} 个目标</el-tag>
      </div>
    </template>

    <el-row :gutter="14">
      <el-col :xs="24" :md="12">
        <div class="image-box">
          <div class="title">原始图像</div>
          <img :src="originalImage || result.original_image" alt="原图" class="image" />
        </div>
      </el-col>
      <el-col :xs="24" :md="12">
        <div class="image-box">
          <div class="title">检测图像</div>
          <img :src="result.image" alt="检测图" class="image" />
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="12" class="metrics">
      <el-col :xs="12" :sm="6">
        <div class="metric">平均置信度：{{ Math.round((result.avg_confidence || 0) * 100) }}%</div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="metric">预处理：{{ result.timing_breakdown?.preprocess || 0 }} ms</div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="metric">推理：{{ result.timing_breakdown?.inference || result.inference_time || 0 }} ms</div>
      </el-col>
      <el-col :xs="12" :sm="6">
        <div class="metric">后处理：{{ result.timing_breakdown?.postprocess || 0 }} ms</div>
      </el-col>
    </el-row>

    <div class="class-tags" v-if="Object.keys(result.class_count || {}).length">
      <el-tag
        v-for="(count, className) in result.class_count"
        :key="className"
        :color="getClassColor(className)"
        effect="dark"
      >
        {{ className }}：{{ count }}
      </el-tag>
    </div>

    <el-table :data="result.detections || []" stripe class="detail-table">
      <el-table-column prop="class_name" label="类别" width="120" />
      <el-table-column label="置信度" width="220">
        <template #default="{ row }">
          <el-progress :percentage="Math.round(row.confidence * 100)" :stroke-width="14" />
        </template>
      </el-table-column>
      <el-table-column prop="bbox" label="边界框坐标" min-width="180">
        <template #default="{ row }">
          [{{ row.bbox?.join(', ') }}]
        </template>
      </el-table-column>
    </el-table>

    <el-divider />

    <div class="knowledge-wrap" v-if="detectedClasses.length">
      <div class="knowledge-title">环保回收建议</div>
      <el-row :gutter="12">
        <el-col :xs="24" :md="24" v-for="className in detectedClasses" :key="className">
          <div class="knowledge-item" :style="{ borderLeftColor: getClassColor(className) }">
            <div class="knowledge-header">
              <span class="icon">{{ getClassInfo(className)?.icon || '♻️' }}</span>
              <strong>{{ className }}</strong>
            </div>
            <p>{{ getClassInfo(className)?.description || '可回收物，建议分类投放。' }}</p>
            <div class="sub">处理建议：{{ (getClassInfo(className)?.processing || []).join('；') }}</div>
            <!-- <div class="sub">回收价值：{{ (getClassInfo(className)?.value || []).join('；') }}</div> -->
            <div class="sub">回收价值：{{ getClassInfo(className)?.value || '保持干燥清洁再投放。' }}</div>
          </div>
        </el-col>
      </el-row>
    </div>
  </el-card>

  <el-empty v-else description="请先进行图片上传或摄像头检测" />
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  result: {
    type: Object,
    default: null,
  },
  originalImage: {
    type: String,
    default: '',
  },
  classInfos: {
    type: Array,
    default: () => [],
  },
})

const detectedClasses = computed(() => Object.keys(props.result?.class_count || {}))

const getClassInfo = (className) => props.classInfos.find((item) => item.cn === className)

const getClassColor = (className) => getClassInfo(className)?.color || '#409eff'
</script>

<style scoped>
.result-card {
  margin-top: 16px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
}

.image-box {
  background: #f7f9fc;
  border-radius: 10px;
  padding: 10px;
  margin-bottom: 12px;
}

.title {
  font-weight: 600;
  margin-bottom: 8px;
}

.image {
  width: 100%;
  max-height: 380px;
  object-fit: contain;
  border-radius: 8px;
  background: #fff;
}

.metrics {
  margin-bottom: 12px;
}

.metric {
  background: #f7f9fc;
  border-radius: 8px;
  padding: 10px;
  font-size: 13px;
}

.class-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.detail-table {
  margin-top: 8px;
}

.knowledge-wrap {
  margin-top: 6px;
}

.knowledge-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 10px;
}

.knowledge-item {
  background: #f8fbff;
  border-radius: 8px;
  border-left: 4px solid #409eff;
  padding: 12px;
  margin-bottom: 10px;
}

.knowledge-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.icon {
  font-size: 18px;
}

.sub {
  color: #606266;
  font-size: 13px;
  margin-top: 6px;
}
</style>
