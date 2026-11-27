<script setup>
import { ref, reactive, onMounted } from 'vue'
import AppButton from '@/components/ui/AppButton.vue'
import AppInput from '@/components/ui/AppInput.vue'
import AppSelect from '@/components/ui/AppSelect.vue'
import AppSpinner from '@/components/ui/AppSpinner.vue'
import AppEmpty from '@/components/ui/AppEmpty.vue'
import AppTag from '@/components/ui/AppTag.vue'
import AppModal from '@/components/ui/AppModal.vue'
import StatCard from '@/components/common/StatCard.vue'
import TreatmentPlanModal from '@/components/common/TreatmentPlanModal.vue'
import { getPatients } from '@/api/modules/patient'
import { getAdmissions } from '@/api/modules/admission'
import { getDischarges } from '@/api/modules/discharge'
import { getMessages } from '@/api/modules/message'
import { toast } from '@/stores/toast'

/**
 * 病人总览：查看整个住院楼的病人情况
 * 支持按 病名 / 药物过敏 / 住院科 筛选，关键字搜索
 */
const filters = reactive({ keyword: '', disease: '', allergy: '', department: '' })

const list = ref([])
const loading = ref(false)
const loaded = ref(false)
const stats = reactive({ patients: 0, pendingAdmissions: 0, pendingDischarges: 0, unread: 0 })

const diseaseOptions = ref([])
const allergyOptions = ref([])
const departmentOptions = ref([])

const fetchList = async () => {
  loading.value = true
  try {
    list.value = await getPatients({ ...filters })
    loaded.value = true
    // 用列表数据构建筛选项（后端就绪后可改为字典接口）
    diseaseOptions.value = unique('disease')
    allergyOptions.value = unique('allergy')
    departmentOptions.value = unique('department')
  } catch (e) {
    toast(e.message || '获取病人列表失败', 'error')
  } finally {
    loading.value = false
  }
}

const unique = (key) => [...new Set(list.value.map((p) => p[key]).filter(Boolean))]

const fetchStats = async () => {
  try {
    const [admissions, discharges, messages] = await Promise.all([
      getAdmissions('pending'),
      getDischarges(),
      getMessages(),
    ])
    stats.patients = list.value.length
    stats.pendingAdmissions = admissions.length
    stats.pendingDischarges = discharges.filter((d) => d.status.includes('审核')).length
    stats.unread = messages.filter((m) => !m.read).length
  } catch { /* 统计失败不阻塞页面 */ }
}

onMounted(async () => {
  await fetchList()
  fetchStats()
})

const resetFilters = () => {
  Object.assign(filters, { keyword: '', disease: '', allergy: '', department: '' })
  fetchList()
}

/* 详情弹窗 */
const detailVisible = ref(false)
const current = ref(null)
const openDetail = (p) => { current.value = p; detailVisible.value = true }

/* 治疗疗程 */
const planVisible = ref(false)
const openPlan = (p) => { current.value = p; planVisible.value = true }

const curedText = (p) => (p.cured ? '已治愈' : '治疗中')
const curedType = (p) => (p.cured ? 'success' : 'warning')
</script>

<template>
  <div class="page">
    <h2 class="page-title">病人总览</h2>
    <p class="page-desc">查看整个住院楼的在院病人情况，可按病名、药物过敏、住院科筛选</p>

    <!-- 统计卡片 -->
    <div class="stats-grid mb-16">
      <StatCard label="在院病人" :value="stats.patients" icon="🛏️" tone="primary" />
      <StatCard label="待审核住院申请" :value="stats.pendingAdmissions" icon="📝" tone="info" />
      <StatCard label="审核中出院申请" :value="stats.pendingDischarges" icon="🚪" tone="warning" />
      <StatCard label="未读消息" :value="stats.unread" icon="🔔" tone="success" />
    </div>

    <!-- 筛选栏 -->
    <div class="card mb-16 filter-bar">
      <div class="filter-bar__row">
        <AppInput v-model="filters.keyword" placeholder="搜索姓名 / 手机号" class="filter-bar__search"
          @keyup.enter="fetchList" />
        <AppSelect v-model="filters.disease" :options="diseaseOptions" placeholder="按病名筛选"
          class="filter-bar__select" />
        <AppSelect v-model="filters.allergy" :options="allergyOptions" placeholder="按药物过敏筛选"
          class="filter-bar__select" />
        <AppSelect v-model="filters.department" :options="departmentOptions" placeholder="按住院科筛选"
          class="filter-bar__select" />
        <AppButton @click="fetchList">查询</AppButton>
        <AppButton variant="ghost" @click="resetFilters">重置</AppButton>
      </div>
    </div>

    <!-- 病人列表 -->
    <div class="card">
      <div v-if="loading" class="list-loading"><AppSpinner block text="正在加载病人数据…" /></div>

      <div v-else-if="!loaded" class="list-loading">
        <AppEmpty text="数据加载失败" hint="请稍后刷新重试">
          <AppButton variant="secondary" size="sm" @click="fetchList">重新加载</AppButton>
        </AppEmpty>
      </div>

      <AppEmpty v-else-if="list.length === 0" text="没有找到符合条件的病人"
        hint="尝试调整筛选条件或清空搜索关键字">
        <AppButton variant="secondary" size="sm" @click="resetFilters">清空筛选</AppButton>
      </AppEmpty>

      <div v-else class="table-wrap">
        <table class="data-table">
          <thead>
            <tr>
              <th>姓名</th><th>年龄</th><th>性别</th><th class="hide-mobile">联系方式</th>
              <th>病名</th><th class="hide-mobile">药物过敏</th><th>住院科</th><th>病房/病床</th>
              <th class="hide-mobile">状态</th><th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="p in list" :key="p.id" class="clickable" @click="openDetail(p)">
              <td><strong>{{ p.name }}</strong></td>
              <td>{{ p.age }}</td>
              <td>{{ p.gender }}</td>
              <td class="hide-mobile">{{ p.phone }}</td>
              <td><AppTag type="info" :text="p.disease" /></td>
              <td class="hide-mobile">
                <AppTag :type="p.allergy === '无' ? 'neutral' : 'danger'" :text="p.allergy" />
              </td>
              <td>{{ p.department }}</td>
              <td>{{ p.building }}{{ p.wardName }} / {{ p.bed }}床</td>
              <td class="hide-mobile"><AppTag :type="curedType(p)" :text="curedText(p)" /></td>
              <td>
                <AppButton size="sm" variant="secondary" @click.stop="openPlan(p)">治疗情况</AppButton>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- 病人详情弹窗 -->
    <AppModal v-model="detailVisible" :title="`病人详情 · ${current?.name || ''}`" width="560px">
      <div v-if="current" class="detail">
        <div class="detail__grid">
          <div class="detail__item"><span>姓名</span><strong>{{ current.name }}</strong></div>
          <div class="detail__item"><span>年龄</span>{{ current.age }} 岁</div>
          <div class="detail__item"><span>性别</span>{{ current.gender }}</div>
          <div class="detail__item"><span>联系方式</span>{{ current.phone }}</div>
          <div class="detail__item"><span>家庭住址</span>{{ current.address }}</div>
          <div class="detail__item"><span>病名</span>{{ current.disease }}</div>
          <div class="detail__item"><span>药物过敏</span>
            <AppTag :type="current.allergy === '无' ? 'neutral' : 'danger'" :text="current.allergy" />
          </div>
          <div class="detail__item"><span>住院科</span>{{ current.department }}</div>
          <div class="detail__item"><span>病房/病床</span>{{ current.building }}{{ current.wardName }}病房 {{ current.bed }}床</div>
          <div class="detail__item"><span>主治医生</span>{{ current.doctor }}</div>
          <div class="detail__item"><span>入院日期</span>{{ current.admissionDate }}</div>
        </div>
        <div class="detail__block">
          <p class="detail__label">症状</p>
          <p>{{ current.symptoms }}</p>
        </div>
      </div>
      <template #footer>
        <AppButton variant="ghost" @click="detailVisible = false">关闭</AppButton>
        <AppButton @click="openPlan(current)">查看治疗情况</AppButton>
      </template>
    </AppModal>

    <!-- 治疗疗程 -->
    <TreatmentPlanModal v-model="planVisible" :patient="current" />
  </div>
</template>

<style scoped>
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}
.filter-bar__row { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
.filter-bar__search { flex: 1; min-width: 180px; }
.filter-bar__select { width: 160px; }
.list-loading { min-height: 240px; }
.detail__grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px 20px;
  margin-bottom: 16px;
}
.detail__item { font-size: 13px; }
.detail__item span { color: var(--text-3); margin-right: 10px; }
.detail__item strong { font-size: 14px; }
.detail__block {
  background: var(--bg-page);
  border-radius: 8px;
  padding: 12px;
  font-size: 13px;
  line-height: 1.7;
}
.detail__label { color: var(--text-3); margin-bottom: 4px; }
@media (max-width: 768px) {
  .stats-grid { grid-template-columns: repeat(2, 1fr); }
  .detail__grid { grid-template-columns: 1fr; }
}
</style>
