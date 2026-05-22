<template>
  <el-card shadow="hover" class="camera-card">
    <template #header>
      <div class="card-header">
        <span>摄像头实时检测</span>
        <el-tag :type="cameraActive ? 'success' : 'info'">
          {{ cameraActive ? '摄像头已开启' : '摄像头未开启' }}
        </el-tag>
      </div>
    </template>

    <div class="video-wrap">
      <video ref="videoRef" autoplay playsinline muted class="video" />
      <div v-if="!cameraActive" class="video-mask">点击“开启摄像头”开始实时识别</div>
    </div>

    <canvas ref="canvasRef" class="hidden-canvas" />

    <div class="controls">
      <div class="row">
        <el-button type="primary" @click="openCamera" :disabled="cameraActive">开启摄像头</el-button>
        <el-button @click="closeCamera" :disabled="!cameraActive">关闭摄像头</el-button>
        <el-button type="success" @click="toggleDetect" :disabled="!cameraActive" :loading="startingDetect">
          {{ detecting ? '停止实时检测' : '开始实时检测' }}
        </el-button>
        <el-button type="warning" @click="saveCurrentFrame" :disabled="!lastResult || savingFrame" :loading="savingFrame">
          保存当前帧
        </el-button>
      </div>

      <!-- <div class="grid">
        <div class="slider-item">
          <span>抽帧间隔：{{ frameInterval }} ms</span>
          <el-slider v-model="frameInterval" :min="50" :max="2000" :step="100" />
        </div>
        <div class="slider-item">
          <span>置信度阈值：{{ conf.toFixed(2) }}</span>
          <el-slider v-model="conf" :min="0.1" :max="0.9" :step="0.01" />
        </div>
        <div class="slider-item">
          <span>IoU 阈值：{{ iou.toFixed(2) }}</span>
          <el-slider v-model="iou" :min="0.1" :max="0.9" :step="0.01" />
        </div>
      </div> -->
    </div>
  </el-card>
</template>

<script setup>
import { onBeforeUnmount, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'

import { predictFrame, saveCameraFrame } from '@/api'

const emit = defineEmits(['detected'])

const videoRef = ref(null)
const canvasRef = ref(null)

const stream = ref(null)
const cameraActive = ref(false)
const detecting = ref(false)
const startingDetect = ref(false)
const requestPending = ref(false)
const detectTimer = ref(null)

const conf = ref(0.25)
const iou = ref(0.45)
const frameInterval = ref(800)

const lastResult = ref(null)
const lastFrameImage = ref('')
const savingFrame = ref(false)

const openCamera = async () => {
  try {
    const media = await navigator.mediaDevices.getUserMedia({ video: true, audio: false })
    stream.value = media
    videoRef.value.srcObject = media
    cameraActive.value = true
    ElMessage.success('摄像头已开启')
  } catch (error) {
    ElMessage.error('无法访问摄像头，请检查浏览器权限')
  }
}

const closeCamera = () => {
  stopDetectLoop()

  if (stream.value) {
    stream.value.getTracks().forEach((track) => track.stop())
    stream.value = null
  }

  if (videoRef.value) {
    videoRef.value.srcObject = null
  }

  cameraActive.value = false
}

const stopDetectLoop = () => {
  detecting.value = false
  if (detectTimer.value) {
    clearInterval(detectTimer.value)
    detectTimer.value = null
  }
}

const captureFrame = () => {
  const video = videoRef.value
  const canvas = canvasRef.value
  if (!video || !canvas || !video.videoWidth || !video.videoHeight) {
    return ''
  }

  canvas.width = video.videoWidth
  canvas.height = video.videoHeight
  const ctx = canvas.getContext('2d')
  ctx.drawImage(video, 0, 0, canvas.width, canvas.height)
  return canvas.toDataURL('image/jpeg', 0.85)
}

const detectOnce = async () => {
  if (!detecting.value || requestPending.value) return

  const frameBase64 = captureFrame()
  if (!frameBase64) return

  requestPending.value = true

  try {
    const response = await predictFrame({
      image_base64: frameBase64,
      conf: conf.value,
      iou: iou.value,
      frame_id: Date.now(),
      max_det: 300,
      save: false,
    })

    const payload = response.data?.data
    if (!payload) return

    lastResult.value = payload
    lastFrameImage.value = frameBase64

    emit('detected', {
      source: 'camera',
      originalImage: frameBase64,
      result: payload,
    })
  } catch (error) {
    const message = error?.response?.data?.message || '摄像头检测失败'
    ElMessage.error(message)
    stopDetectLoop()
  } finally {
    requestPending.value = false
  }
}

const startDetectLoop = async () => {
  if (!cameraActive.value) {
    await openCamera()
  }

  if (!cameraActive.value) return

  startingDetect.value = true
  detecting.value = true
  await detectOnce()
  detectTimer.value = setInterval(detectOnce, frameInterval.value)
  startingDetect.value = false
}

const toggleDetect = async () => {
  if (detecting.value) {
    stopDetectLoop()
    ElMessage.info('已停止实时检测')
    return
  }

  await startDetectLoop()
  if (detecting.value) {
    ElMessage.success('实时检测已开始')
  }
}

const saveCurrentFrame = async () => {
  if (!lastResult.value) return

  savingFrame.value = true
  try {
    const response = await saveCameraFrame({
      filename: `camera_manual_${Date.now()}.jpg`,
      image: lastResult.value.image,
      original_image: lastResult.value.original_image || lastFrameImage.value,
      detections: lastResult.value.detections,
      class_count: lastResult.value.class_count,
      count: lastResult.value.count,
      avg_confidence: lastResult.value.avg_confidence,
      inference_time: lastResult.value.inference_time,
      timing_breakdown: lastResult.value.timing_breakdown,
      model_version: lastResult.value.model_version,
      params_snapshot: lastResult.value.params_snapshot,
    })

    const historyId = response.data?.data?.history_id
    ElMessage.success(`已保存当前帧${historyId ? `（ID: ${historyId}）` : ''}`)
  } catch (error) {
    const message = error?.response?.data?.message || '保存失败'
    ElMessage.error(message)
  } finally {
    savingFrame.value = false
  }
}

watch(frameInterval, (value) => {
  if (!detecting.value) return
  if (detectTimer.value) clearInterval(detectTimer.value)
  detectTimer.value = setInterval(detectOnce, value)
})

onBeforeUnmount(() => {
  closeCamera()
})
</script>

<style scoped>
.camera-card {
  margin-top: 16px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-weight: 600;
}

.video-wrap {
  position: relative;
  width: 100%;
  border-radius: 10px;
  overflow: hidden;
  background: #0f172a;
}

.video {
  width: 100%;
  max-height: 420px;
  display: block;
  object-fit: cover;
}

.video-mask {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #e5e7eb;
  font-size: 15px;
}

.hidden-canvas {
  display: none;
}

.controls {
  margin-top: 12px;
}

.row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.grid {
  display: grid;
  gap: 8px;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
}

.slider-item {
  background: #f7f9fc;
  border-radius: 8px;
  padding: 10px;
  font-size: 13px;
}
</style>
