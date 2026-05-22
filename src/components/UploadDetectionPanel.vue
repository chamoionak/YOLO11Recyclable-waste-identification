<template>
  <el-card shadow="hover">
    <template #header>
      <div class="card-header">
        <span>图片上传检测</span>
      </div>
    </template>

    <el-upload
      drag
      action="#"
      :auto-upload="false"
      :show-file-list="false"
      accept=".jpg,.jpeg,.png,.bmp,.webp,.gif"
      :on-change="onSelectFile"
    >
      <el-icon class="upload-icon"><UploadFilled /></el-icon>
      <div class="el-upload__text">拖拽图片到此处，或点击选择文件</div>
      <template #tip>
        <div class="el-upload__tip">支持 JPG/PNG/GIF/BMP/WEBP，大小不超过 16MB。</div>
      </template>
    </el-upload>

    <!-- <div class="controls">
      <div class="slider-item">
        <span>置信度阈值：{{ conf.toFixed(2) }}</span>
        <el-slider v-model="conf" :min="0.1" :max="0.9" :step="0.01" />
      </div>
      <div class="slider-item">
        <span>IoU 阈值：{{ iou.toFixed(2) }}</span>
        <el-slider v-model="iou" :min="0.1" :max="0.9" :step="0.01" />
      </div>
      <div class="slider-item">
        <span>最大检测数：{{ maxDet }}</span>
        <el-slider v-model="maxDet" :min="1" :max="500" :step="1" />
      </div>
    </div> -->

    <div class="actions">
      <el-button type="primary" :loading="loading" :disabled="!selectedFile" @click="runDetect">
        开始识别
      </el-button>
      <el-button :disabled="!selectedFile" @click="clearSelection">清空</el-button>
    </div>

    <div v-if="selectedFile" class="file-tip">当前文件：{{ selectedFile.name }}</div>
  </el-card>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'

import { predictImage } from '@/api'

const emit = defineEmits(['detected'])

const selectedFile = ref(null)
const previewImage = ref('')
const loading = ref(false)

const conf = ref(0.25)
const iou = ref(0.45)
const maxDet = ref(300)

const onSelectFile = (file) => {
  if (!file?.raw) return
  selectedFile.value = file.raw

  const reader = new FileReader()
  reader.onload = (event) => {
    previewImage.value = event.target?.result || ''
  }
  reader.readAsDataURL(file.raw)
}

const runDetect = async () => {
  if (!selectedFile.value) return

  loading.value = true
  const formData = new FormData()
  formData.append('file', selectedFile.value)
  formData.append('conf', conf.value)
  formData.append('iou', iou.value)
  formData.append('max_det', maxDet.value)

  try {
    const response = await predictImage(formData)
    const payload = response.data?.data
    if (!payload) {
      throw new Error('后端返回为空')
    }

    emit('detected', {
      source: 'upload',
      originalImage: previewImage.value || payload.original_image,
      result: payload,
    })

    ElMessage.success(`识别完成，检测到 ${payload.count} 个目标`)
  } catch (error) {
    const message = error?.response?.data?.message || error.message || '识别失败'
    ElMessage.error(message)
  } finally {
    loading.value = false
  }
}

const clearSelection = () => {
  selectedFile.value = null
  previewImage.value = ''
}
</script>

<style scoped>
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-weight: 600;
}

.upload-icon {
  font-size: 48px;
  color: #409eff;
}

.controls {
  margin-top: 16px;
  display: grid;
  gap: 6px;
}

.slider-item {
  background: #f7f9fc;
  border-radius: 8px;
  padding: 10px;
  font-size: 13px;
}

.actions {
  margin-top: 12px;
  display: flex;
  gap: 8px;
}

.file-tip {
  margin-top: 10px;
  color: #606266;
  font-size: 13px;
}
</style>
