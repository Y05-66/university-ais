<template>
  <div class="page-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>教学评价</span>
          <el-button v-if="canManage" type="primary" @click="openAdd">新增问卷</el-button>
        </div>
      </template>
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="name" label="问卷名称" />
        <el-table-column prop="teacherName" label="被评教师" />
        <el-table-column prop="courseName" label="课程" />
        <el-table-column label="时间范围" width="200">
          <template #default="{ row }">
            {{ row.startTime?.slice(0, 10) }} ~ {{ row.endTime?.slice(0, 10) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '进行中' : '已结束' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160">
          <template #default="{ row }">
            <el-button
              v-if="isStudent"
              type="primary"
              link
              size="small"
              :disabled="row.status !== 1"
              @click="handleEvaluate(row)"
            >去评价</el-button>
            <el-button
              v-if="canManage"
              type="danger"
              link
              size="small"
              @click="handleDelete(row)"
            >删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 评价弹窗 -->
    <el-dialog v-model="dialogVisible" title="教学评价" width="500px">
      <el-form label-width="80px">
        <el-form-item label="评分">
          <el-rate v-model="score" />
        </el-form-item>
        <el-form-item label="评语">
          <el-input v-model="comment" type="textarea" :rows="4" placeholder="请输入评价内容" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">提交评价</el-button>
      </template>
    </el-dialog>

    <!-- 新增问卷弹窗 -->
    <el-dialog v-model="addVisible" title="新增问卷" width="560px">
      <el-form :model="addForm" label-width="90px">
        <el-form-item label="问卷名称" required>
          <el-input v-model="addForm.name" placeholder="请输入问卷名称" />
        </el-form-item>
        <el-form-item label="被评教师" required>
          <el-select v-model="addForm.teacherId" filterable placeholder="请选择教师" style="width: 100%">
            <el-option
              v-for="t in teacherOptions"
              :key="t.id"
              :label="t.name"
              :value="t.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="评价课程" required>
          <el-select v-model="addForm.courseOfferId" filterable placeholder="请选择开课" style="width: 100%">
            <el-option
              v-for="o in offerOptions"
              :key="o.id"
              :label="`${o.courseName || o.courseNo || ''} - ${o.teacherName || ''}`"
              :value="o.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="时间范围" required>
          <el-date-picker
            v-model="addForm.timeRange"
            type="datetimerange"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="addForm.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="禁用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addVisible = false">取消</el-button>
        <el-button type="primary" :loading="addLoading" @click="handleAdd">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
/** 教学评价页面：学生提交评价；管理员/教务可管理问卷 */
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getEvaluationPage, submitEvaluation, addEvaluation, deleteEvaluation, getTeachers, getCourseOfferList } from '@/api'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const loading = ref(false)
const tableData = ref([])
const dialogVisible = ref(false)
const score = ref(5)
const comment = ref('')
const currentQuestionnaire = ref(null)

const addVisible = ref(false)
const addLoading = ref(false)
const teacherOptions = ref([])
const offerOptions = ref([])
const addForm = ref({
  name: '',
  teacherId: null,
  courseOfferId: null,
  timeRange: null,
  status: 1,
})

const isAdmin = computed(() => userStore.isAdmin())
const isStudent = computed(() => userStore.isStudent())
const canManage = computed(() => isAdmin.value || userStore.roles?.includes('ROLE_ACADEMIC'))

const loadData = async () => {
  loading.value = true
  try {
    const res = await getEvaluationPage({ current: 1, size: 20 })
    tableData.value = res.data?.records || res.data?.list || []
  } finally {
    loading.value = false
  }
}

const handleEvaluate = (row) => {
  currentQuestionnaire.value = row
  score.value = 5
  comment.value = ''
  dialogVisible.value = true
}

const handleSubmit = async () => {
  try {
    await submitEvaluation({
      questionnaireId: currentQuestionnaire.value.id,
      score: score.value,
      comment: comment.value,
    })
    ElMessage.success('评价提交成功')
    dialogVisible.value = false
    loadData()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const openAdd = async () => {
  addForm.value = {
    name: '',
    teacherId: null,
    courseOfferId: null,
    timeRange: null,
    status: 1,
  }
  addVisible.value = true
  if (teacherOptions.value.length === 0) {
    const tRes = await getTeachers({ size: 500 })
    teacherOptions.value = tRes.data || []
  }
  if (offerOptions.value.length === 0) {
    const oRes = await getCourseOfferList({ size: 500 })
    offerOptions.value = oRes.data || []
  }
}

const handleAdd = async () => {
  if (!addForm.value.name || !addForm.value.teacherId || !addForm.value.courseOfferId || !addForm.value.timeRange) {
    ElMessage.warning('请填写完整信息')
    return
  }
  addLoading.value = true
  try {
    await addEvaluation({
      name: addForm.value.name,
      teacherId: addForm.value.teacherId,
      courseOfferId: addForm.value.courseOfferId,
      startTime: addForm.value.timeRange[0],
      endTime: addForm.value.timeRange[1],
      status: addForm.value.status,
    })
    ElMessage.success('新增成功')
    addVisible.value = false
    loadData()
  } catch (e) {
    ElMessage.error('操作失败')
  } finally {
    addLoading.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除问卷「${row.name}」吗？`, '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteEvaluation(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

onMounted(loadData)
</script>

<style scoped>
.page-container { padding: 20px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
</style>