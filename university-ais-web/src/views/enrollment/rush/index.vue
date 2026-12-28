<template>
  <div class="page-container">
    <el-card>
      <template #header><span>抢课配置</span></template>

      <!-- 抢课总开关 -->
      <el-form label-width="120px">
        <el-form-item label="抢课总开关">
          <el-switch v-model="rushEnabled" @change="handleToggleEnabled" />
          <div class="tip">关闭后学生将无法进行选课（退课不受影响）</div>
        </el-form-item>

        <!-- 抢课时段 -->
        <el-form-item label="抢课时段">
          <el-date-picker
            v-model="windowRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="x"
            placeholder="不设置则全天开放"
          />
          <div class="tip">未设置时段时默认为全天开放；设置后仅在指定时间段内允许抢课</div>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="saving" @click="handleSaveWindow">保存时段设置</el-button>
          <el-button @click="handleClearWindow">清除时段（全天开放）</el-button>
        </el-form-item>
      </el-form>

      <el-divider />

      <!-- 当前状态 -->
      <el-descriptions :column="2" border>
        <el-descriptions-item label="抢课开关">
          <el-tag :type="rushEnabled ? 'success' : 'info'">{{ rushEnabled ? '已开启' : '已关闭' }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="当前状态">
          <el-tag :type="inWindow ? 'success' : 'warning'">{{ inWindow ? '抢课开放中' : '当前非抢课时间' }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="开始时间">{{ startTimeText || '未设置' }}</el-descriptions-item>
        <el-descriptions-item label="结束时间">{{ endTimeText || '未设置' }}</el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<script setup>
/** 抢课配置页面（管理员专用） */
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getRushWindow, setRushWindow, getEnrollmentEnabled, setEnrollmentEnabled } from '@/api'

const rushEnabled = ref(false)
const inWindow = ref(false)
const windowRange = ref([])
const startTimeText = ref('')
const endTimeText = ref('')
const saving = ref(false)

const formatTime = (ms) => {
  if (!ms) return ''
  const d = new Date(Number(ms))
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

const loadData = async () => {
  try {
    const [windowRes, enabledRes] = await Promise.all([getRushWindow(), getEnrollmentEnabled()])
    const data = windowRes.data || {}
    rushEnabled.value = enabledRes.data ?? false
    inWindow.value = !!data.inWindow
    startTimeText.value = formatTime(data.startTime)
    endTimeText.value = formatTime(data.endTime)
    if (data.startTime && data.endTime) {
      windowRange.value = [String(data.startTime), String(data.endTime)]
    } else {
      windowRange.value = []
    }
  } catch (e) {
    if (e?.response?.data?.msg) {
      ElMessage.warning(e.response.data.msg)
    }
  }
}

const handleToggleEnabled = async (val) => {
  try {
    await setEnrollmentEnabled(val)
    ElMessage.success(val ? '抢课功能已开启' : '抢课功能已关闭')
    inWindow.value = val
  } catch (e) {
    rushEnabled.value = !val
    if (e?.response?.data?.msg) {
      ElMessage.error(e.response.data.msg)
    }
  }
}

const handleSaveWindow = async () => {
  if (!windowRange.value || windowRange.value.length !== 2) {
    ElMessage.warning('请选择完整的时间段')
    return
  }
  const [start, end] = windowRange.value
  if (Number(end) <= Number(start)) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }
  saving.value = true
  try {
    await setRushWindow({ startTime: start, endTime: end })
    ElMessage.success('时段设置已保存')
    startTimeText.value = formatTime(start)
    endTimeText.value = formatTime(end)
  } catch (e) {
    if (e?.response?.data?.msg) {
      ElMessage.error(e.response.data.msg)
    }
  } finally {
    saving.value = false
  }
}

const handleClearWindow = async () => {
  saving.value = true
  try {
    await setRushWindow({})
    windowRange.value = []
    startTimeText.value = ''
    endTimeText.value = ''
    ElMessage.success('已清除时段，抢课全天开放')
  } catch (e) {
    if (e?.response?.data?.msg) {
      ElMessage.error(e.response.data.msg)
    }
  } finally {
    saving.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.page-container { padding: 20px; }
.tip { color: #909399; font-size: 12px; margin-top: 4px; width: 100%; }
</style>