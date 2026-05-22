<template>
  <el-dialog
    :model-value="modelValue"
    width="88%"
    title="历史检测记录"
    :close-on-click-modal="false"
    @update:model-value="$emit('update:modelValue', $event)"
  >
    <div class="toolbar">
      <el-input v-model="filters.keyword" placeholder="按文件名关键词筛选" clearable class="filter-item" />
      <el-select v-model="filters.source_type" placeholder="来源" clearable class="filter-item">
        <el-option label="图片上传" value="upload" />
        <el-option label="摄像头" value="camera" />
      </el-select>
      <el-select v-model="filters.class_name" placeholder="类别" clearable class="filter-item">
        <el-option
          v-for="item in classOptions"
          :key="item.cn"
          :label="item.cn"
          :value="item.cn"
        />
      </el-select>
      <el-date-picker
        v-model="dateRange"
        type="datetimerange"
        range-separator="至"
        start-placeholder="开始时间"
        end-placeholder="结束时间"
        value-format="YYYY-MM-DD HH:mm:ss"
        class="filter-item range"
      />
      <el-button type="primary" @click="fetchHistoryList(1)">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
    </div>

    <div class="actions">
      <el-button type="danger" plain :disabled="selectedIds.length === 0" @click="handleBatchDelete">
        批量删除（{{ selectedIds.length }}）
      </el-button>
      <el-button type="danger" plain @click="handleClearAll">清空全部</el-button>
    </div>

    <el-table
      :data="historyList"
      v-loading="loading"
      stripe
      @selection-change="onSelectionChange"
      class="history-table"
    >
      <el-table-column type="selection" width="50" />
      <el-table-column label="预览" width="110">
        <template #default="{ row }">
          <el-image :src="row.image" fit="cover" class="thumb" :preview-src-list="[row.image]" />
        </template>
      </el-table-column>
      <el-table-column prop="filename" label="文件名" min-width="180" show-overflow-tooltip />
      <el-table-column prop="source_type" label="来源" width="110">
        <template #default="{ row }">
          <el-tag size="small" :type="row.source_type === 'camera' ? 'warning' : 'success'">
            {{ row.source_type === 'camera' ? '摄像头' : '上传' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="类别统计" min-width="220">
        <template #default="{ row }">
          <el-tag v-for="(count, name) in row.class_count" :key="name" size="small" class="small-tag">
            {{ name }}: {{ count }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="total_count" label="目标数" width="80" align="center" />
      <el-table-column prop="inference_time" label="推理(ms)" width="100" align="center" />
      <el-table-column prop="created_at" label="时间" width="170" />
      <el-table-column label="操作" width="170" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="handleView(row)">查看</el-button>
          <el-button type="danger" link @click="handleDelete(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="currentPage"
        :page-size="perPage"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="fetchHistoryList"
      />
    </div>
  </el-dialog>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

import { batchDeleteHistory, clearHistory, deleteHistory, getHistory } from '@/api'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false,
  },
  classOptions: {
    type: Array,
    default: () => [],
  },
})

const emit = defineEmits(['update:modelValue', 'select-record'])

const loading = ref(false)
const historyList = ref([])
const selectedIds = ref([])

const currentPage = ref(1)
const perPage = ref(10)
const total = ref(0)

const filters = reactive({
  keyword: '',
  source_type: '',
  class_name: '',
})

const dateRange = ref([])

const buildParams = (page) => {
  const params = {
    page,
    per_page: perPage.value,
    keyword: filters.keyword || undefined,
    source_type: filters.source_type || undefined,
    class_name: filters.class_name || undefined,
  }

  if (dateRange.value?.length === 2) {
    params.start_at = dateRange.value[0]
    params.end_at = dateRange.value[1]
  }

  return params
}

const fetchHistoryList = async (page = 1) => {
  loading.value = true

  try {
    const response = await getHistory(buildParams(page))
    const data = response.data?.data
    historyList.value = data?.items || []
    total.value = data?.total || 0
    currentPage.value = data?.current_page || page
  } catch (error) {
    const message = error?.response?.data?.message || '历史记录查询失败'
    ElMessage.error(message)
  } finally {
    loading.value = false
  }
}

const resetFilters = () => {
  filters.keyword = ''
  filters.source_type = ''
  filters.class_name = ''
  dateRange.value = []
  fetchHistoryList(1)
}

const onSelectionChange = (rows) => {
  selectedIds.value = rows.map((item) => item.id)
}

const handleDelete = async (id) => {
  try {
    await ElMessageBox.confirm('确认删除该条历史记录吗？', '提示', { type: 'warning' })
    await deleteHistory(id)
    ElMessage.success('删除成功')
    fetchHistoryList(currentPage.value)
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error?.response?.data?.message || '删除失败')
    }
  }
}

const handleBatchDelete = async () => {
  if (!selectedIds.value.length) return

  try {
    await ElMessageBox.confirm(`确认删除 ${selectedIds.value.length} 条记录吗？`, '提示', { type: 'warning' })
    await batchDeleteHistory(selectedIds.value)
    ElMessage.success('批量删除成功')
    selectedIds.value = []
    fetchHistoryList(currentPage.value)
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error?.response?.data?.message || '批量删除失败')
    }
  }
}

const handleClearAll = async () => {
  try {
    await ElMessageBox.confirm('该操作会清空所有历史记录，是否继续？', '高风险操作', { type: 'error' })
    await clearHistory()
    ElMessage.success('历史记录已清空')
    selectedIds.value = []
    fetchHistoryList(1)
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error?.response?.data?.message || '清空失败')
    }
  }
}

const handleView = (record) => {
  emit('select-record', {
    source: record.source_type,
    originalImage: record.original_image || record.image,
    result: {
      image: record.image,
      original_image: record.original_image,
      detections: record.detections,
      count: record.total_count,
      class_count: record.class_count,
      avg_confidence: record.avg_confidence,
      inference_time: record.inference_time,
      timing_breakdown: {
        preprocess: record.preprocess_time,
        inference: record.inference_time,
        postprocess: record.postprocess_time,
      },
      model_version: record.model_version,
      params_snapshot: record.params_snapshot,
    },
  })
  emit('update:modelValue', false)
}

watch(
  () => props.modelValue,
  (visible) => {
    if (visible) {
      fetchHistoryList(1)
    }
  }
)
</script>

<style scoped>
.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.filter-item {
  width: 200px;
}

.range {
  width: 340px;
}

.actions {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
}

.history-table {
  margin-top: 6px;
}

.thumb {
  width: 72px;
  height: 72px;
  border-radius: 6px;
}

.small-tag {
  margin-right: 4px;
  margin-bottom: 4px;
}

.pagination-wrap {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
}
</style>
