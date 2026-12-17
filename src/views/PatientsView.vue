<!--
  ============================================================================
  文件：src/views/PatientsView.vue
  页面：病人总览
  ----------------------------------------------------------------------------
  功能说明：
    1. 顶部统计卡片：在院病人数、待审核住院申请数、审核中出院申请数、未读消息数。
    2. 筛选栏：支持关键字搜索（姓名 / 手机号）及按病名、药物过敏、住院科筛选，
       筛选项由病人列表数据动态去重生成。
    3. 病人表格：点击行打开「病人详情」弹窗；点击「治疗情况」打开疗程弹窗。
  涉及接口：
    - getPatients(filters)  按筛选条件查询在院病人
    - getAdmissions(status) 查询待审核住院申请（用于统计）
    - getDischarges()       查询出院申请（用于统计）
    - getMessages()         查询消息（用于统计未读数）
  ============================================================================
-->
<script setup>
import { ref, reactive, onMounted } from 'vue'
// 通用 UI 组件
import AppButton from '@/components/ui/AppButton.vue'
import AppInput from '@/components/ui/AppInput.vue'
import AppSelect from '@/components/ui/AppSelect.vue'
import AppSpinner from '@/components/ui/AppSpinner.vue'
import AppEmpty from '@/components/ui/AppEmpty.vue'
import AppTag from '@/components/ui/AppTag.vue'
import AppModal from '@/components/ui/AppModal.vue'
import StatCard from '@/components/common/StatCard.vue'
import TreatmentPlanModal from '@/components/common/TreatmentPlanModal.vue'
// 接口与提示
import { getPatients, updateAllergy } from '@/api/modules/patient'
import { getAdmissions } from '@/api/modules/admission'
import { getDischarges } from '@/api/modules/discharge'
import { getMessages } from '@/api/modules/message'
import { toast } from '@/stores/toast'

/* ===== 筛选条件 ===== */
// keyword：姓名/手机号关键字；其余为下拉筛选项
const filters = reactive({ keyword: '', disease: '', allergy: '', department: '' })

/* ===== 列表与统计状态 ===== */
// list：当前筛选结果对应的病人列表
const list = ref([])
// loading：列表加载中
const loading = ref(false)
// loaded：是否成功加载过（区分加载失败与空结果）
const loaded = ref(false)
// stats：顶部四个统计卡片的数据
const stats = reactive({ patients: 0, pendingAdmissions: 0, pendingDischarges: 0, unread: 0 })

// 以下三个为筛选下拉选项（从列表数据中动态提取）
const diseaseOptions = ref([])
const allergyOptions = ref([])
const departmentOptions = ref([])

/**
 * 拉取病人列表
 * 成功后同时根据当前数据刷新病名 / 过敏 / 科室三个下拉选项
 */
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

/** 提取列表中某字段的去重非空值，作为下拉选项 */
const unique = (key) => [...new Set(list.value.map((p) => p[key]).filter(Boolean))]

/**
 * 加载顶部统计数据
 * 并发请求住院申请、出院申请、消息，统计失败不影响主列表展示
 */
const fetchStats = async () => {
  try {
    const [admissions, discharges, messages] = await Promise.all([
      getAdmissions('pending'),
      getDischarges(),
      getMessages(),
    ])
    stats.patients = list.value.length
    stats.pendingAdmissions = admissions.length
    // 状态中包含「审核」字样的视为审核中
    stats.pendingDischarges = discharges.filter((d) => d.status.includes('审核')).length
    stats.unread = messages.filter((m) => !m.read).length
  } catch { /* 统计失败不阻塞页面 */ }
}

// 页面挂载：先加载病人列表，再统计（统计依赖列表长度）
onMounted(async () => {
  await fetchList()
  fetchStats()
})

/** 重置所有筛选条件并重新查询 */
const resetFilters = () => {
  Object.assign(filters, { keyword: '', disease: '', allergy: '', department: '' })
  fetchList()
}

/* ===== 详情弹窗 ===== */
// detailVisible：病人详情弹窗是否显示
const detailVisible = ref(false)
// current：当前查看的病人对象
const current = ref(null)
/** 打开病人详情弹窗 */
const openDetail = (p) => {
  current.value = p
  allergyInput.value = p.allergy || ''
  allergyEditing.value = false
  detailVisible.value = true
}

/* ===== 药物过敏史编辑 ===== */
const allergyEditing = ref(false)
const allergyInput = ref('')
const allergySaving = ref(false)

/** 保存过敏史：写回后端后同步详情、列表与筛选下拉 */
const saveAllergy = async () => {
  const value = allergyInput.value.trim()
  if (!value) { toast('请填写药物过敏史，无过敏请填「无」', 'error'); return }
  allergySaving.value = true
  try {
    await updateAllergy(current.value.id, value)
    current.value.allergy = value
    const row = list.value.find((p) => p.id === current.value.id)
    if (row) row.allergy = value
    allergyOptions.value = unique('allergy')
    allergyEditing.value = false
    toast('药物过敏史已更新')
  } catch (e) {
    toast(e.message || '保存失败', 'error')
  } finally {
    allergySaving.value = false
  }
}

/* ===== 治疗疗程 ===== */
// planVisible：治疗疗程弹窗是否显示
const planVisible = ref(false)
/** 打开治疗疗程弹窗 */
const openPlan = (p) => { current.value = p; planVisible.value = true }

/* ===== 病人治愈状态展示辅助 ===== */
/** 治愈状态文案：已治愈 / 治疗中 */
const curedText = (p) => (p.cured ? '已治愈' : '治疗中')
/** 治愈状态标签颜色：成功 / 警告 */
const curedType = (p) => (p.cured ? 'success' : 'warning')
</script>

<template>
  <div class="page">
    <!-- 页面标题与说明 -->
    <h2 class="page-title">病人总览</h2>
    <p class="page-desc">查看整个住院楼的在院病人情况，可按病名、药物过敏、住院科筛选</p>

    <!-- 统计卡片区：4 个关键指标 -->
    <div class="stats-grid mb-16">
      <StatCard label="在院病人" :value="stats.patients" icon="🛏️" tone="primary" />
      <StatCard label="待审核住院申请" :value="stats.pendingAdmissions" icon="📝" tone="info" />
      <StatCard label="审核中出院申请" :value="stats.pendingDischarges" icon="🚪" tone="warning" />
      <StatCard label="未读消息" :value="stats.unread" icon="🔔" tone="success" />
    </div>

    <!-- 筛选栏：关键字 + 三个下拉 + 查询/重置 -->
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

    <!-- 病人列表卡片 -->
    <div class="card">
      <!-- 加载中 -->
      <div v-if="loading" class="list-loading"><AppSpinner block text="正在加载病人数据…" /></div>

      <!-- 首次加载失败：提供重新加载按钮 -->
      <div v-else-if="!loaded" class="list-loading">
        <AppEmpty text="数据加载失败" hint="请稍后刷新重试">
          <AppButton variant="secondary" size="sm" @click="fetchList">重新加载</AppButton>
        </AppEmpty>
      </div>

      <!-- 空结果：提供清空筛选按钮 -->
      <AppEmpty v-else-if="list.length === 0" text="没有找到符合条件的病人"
        hint="尝试调整筛选条件或清空搜索关键字">
        <AppButton variant="secondary" size="sm" @click="resetFilters">清空筛选</AppButton>
      </AppEmpty>

      <!-- 病人表格：整行可点击查看详情 -->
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
              <!-- 病名标签 -->
              <td><AppTag type="info" :text="p.disease" /></td>
              <!-- 药物过敏：无过敏显示中性色，否则红色警示 -->
              <td class="hide-mobile">
                <AppTag :type="p.allergy === '无' ? 'neutral' : 'danger'" :text="p.allergy" />
              </td>
              <td>{{ p.department }}</td>
              <td>{{ p.building }}{{ p.wardName }} / {{ p.bed }}床</td>
              <!-- 治愈状态标签 -->
              <td class="hide-mobile"><AppTag :type="curedType(p)" :text="curedText(p)" /></td>
              <!-- 操作：阻止冒泡以免同时触发行点击 -->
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
        <!-- 基本信息两列网格 -->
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
        <!-- 药物过敏史编辑（医生 / 护士 / 住院管理人员可改） -->
        <div class="detail__block">
          <p class="detail__label">药物过敏史</p>
          <div v-if="!allergyEditing" class="allergy-row">
            <AppTag :type="current.allergy === '无' ? 'neutral' : 'danger'" :text="current.allergy" />
            <AppButton size="sm" variant="secondary" @click="allergyEditing = true">修改</AppButton>
          </div>
          <div v-else class="allergy-row">
            <AppInput v-model="allergyInput" style="flex:1" maxlength="50"
              placeholder="如：青霉素过敏；无过敏填「无」" />
            <AppButton size="sm" :loading="allergySaving" @click="saveAllergy">保存</AppButton>
            <AppButton size="sm" variant="ghost" @click="allergyEditing = false; allergyInput = current.allergy">取消</AppButton>
          </div>
          <p class="allergy-tip">保存后病人总览的「药物过敏」列与筛选选项会同步更新</p>
        </div>
        <!-- 症状描述 -->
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

    <!-- 治疗疗程弹窗（独立公共组件） -->
    <TreatmentPlanModal v-model="planVisible" :patient="current" />
  </div>
</template>

<style scoped>
/* ===== 顶部统计卡片：4 列网格 ===== */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
}

/* ===== 筛选栏：横向排列、自动换行 ===== */
.filter-bar__row { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
.filter-bar__search { flex: 1; min-width: 180px; }
.filter-bar__select { width: 160px; }

/* 列表加载 / 失败占位高度 */
.list-loading { min-height: 240px; }

/* ===== 详情弹窗：两列信息网格 ===== */
.detail__grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px 20px;
  margin-bottom: 16px;
}
.detail__item { font-size: 13px; }
.detail__item span { color: var(--text-3); margin-right: 10px; }
.detail__item strong { font-size: 14px; }
/* 症状信息块 */
.detail__block {
  background: var(--bg-page);
  border-radius: 8px;
  padding: 12px;
  font-size: 13px;
  line-height: 1.7;
}
.detail__label { color: var(--text-3); margin-bottom: 4px; }
/* 药物过敏史编辑行 */
.allergy-row { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.allergy-tip { font-size: 12px; color: var(--text-3); margin-top: 8px; }

/* ===== 移动端适配：统计卡片 2 列、详情信息单列 ===== */
@media (max-width: 768px) {
  .stats-grid { grid-template-columns: repeat(2, 1fr); }
  .detail__grid { grid-template-columns: 1fr; }
}
</style>
