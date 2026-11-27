<script setup>
import { ref, computed, onMounted } from 'vue'
import AppButton from '@/components/ui/AppButton.vue'
import AppSpinner from '@/components/ui/AppSpinner.vue'
import AppEmpty from '@/components/ui/AppEmpty.vue'
import AppTag from '@/components/ui/AppTag.vue'
import { getMessages, markRead, markAllRead } from '@/api/modules/message'
import { toast } from '@/stores/toast'

/**
 * 消息中心（护士工作台核心）
 * - 病人呼叫：病人从小程序/床头呼叫医生或护士
 * - 定时提醒：护理定时器到时自动推送（如"301房1床排痰结束"）
 */
const list = ref([])
const loading = ref(false)
const loaded = ref(false)
const filter = ref('all') // all | unread

const typeTag = {
  call: { text: '病人呼叫', type: 'danger' },
  timer: { text: '定时提醒', type: 'warning' },
}

const filtered = computed(() =>
  filter.value === 'unread' ? list.value.filter((m) => !m.read) : list.value,
)
const unreadCount = computed(() => list.value.filter((m) => !m.read).length)

const fetchList = async () => {
  loading.value = true
  try {
    list.value = await getMessages()
    loaded.value = true
  } catch (e) {
    toast(e.message || '获取消息失败', 'error')
  } finally {
    loading.value = false
  }
}
onMounted(fetchList)

const onRead = async (m) => {
  if (m.read) return
  try {
    await markRead(m.id)
    m.read = true
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  }
}

const onAllRead = async () => {
  if (!unreadCount.value) return
  try {
    await markAllRead()
    list.value.forEach((m) => (m.read = true))
    toast('已全部标记为已读')
  } catch (e) {
    toast(e.message || '操作失败', 'error')
  }
}
</script>

<template>
  <div class="page">
    <h2 class="page-title">消息中心</h2>
    <p class="page-desc">护士 / 医生可在此查看病人呼叫与定时器提醒消息</p>

    <div class="toolbar card mb-16">
      <div class="toolbar__filters">
        <button class="toolbar__tab" :class="{ active: filter === 'all' }" @click="filter = 'all'">全部</button>
        <button class="toolbar__tab" :class="{ active: filter === 'unread' }" @click="filter = 'unread'">
          未读 <span v-if="unreadCount" class="toolbar__badge">{{ unreadCount }}</span>
        </button>
      </div>
      <div class="flex gap-8">
        <AppButton size="sm" variant="secondary" @click="fetchList">刷新</AppButton>
        <AppButton size="sm" :disabled="!unreadCount" @click="onAllRead">全部已读</AppButton>
      </div>
    </div>

    <div class="card">
      <div v-if="loading"><AppSpinner block text="正在加载消息…" /></div>
      <AppEmpty v-else-if="!loaded" text="消息加载失败" hint="请点击刷新重试" />
      <AppEmpty v-else-if="filtered.length === 0"
        :text="filter === 'unread' ? '没有未读消息' : '暂无消息'"
        :hint="filter === 'unread' ? '' : '病人呼叫床位或护理定时器结束后，消息将推送至此'" />

      <ul v-else class="msg-list">
        <li v-for="m in filtered" :key="m.id" class="msg" :class="{ unread: !m.read }" @click="onRead(m)">
          <span class="msg__icon">{{ m.type === 'call' ? '🔔' : '⏰' }}</span>
          <div class="msg__body">
            <div class="flex gap-8">
              <AppTag :type="typeTag[m.type]?.type || 'info'" :text="typeTag[m.type]?.text || m.type" />
              <p class="msg__content">{{ m.content }}</p>
            </div>
            <p class="msg__time">{{ m.time }}</p>
          </div>
          <span v-if="!m.read" class="msg__dot" />
        </li>
      </ul>
    </div>
  </div>
</template>

<style scoped>
.toolbar { display: flex; justify-content: space-between; align-items: center; padding: 8px 12px; }
.toolbar__filters { display: flex; gap: 4px; }
.toolbar__tab {
  border: none; background: none; cursor: pointer;
  font-size: 13px; color: var(--text-2);
  padding: 6px 14px; border-radius: 6px;
  display: flex; align-items: center; gap: 4px;
}
.toolbar__tab.active { background: var(--primary); color: #fff; }
.toolbar__badge {
  background: var(--danger); color: #fff;
  font-size: 11px; border-radius: 999px;
  padding: 0 6px; line-height: 16px;
}
.msg-list { display: flex; flex-direction: column; gap: 8px; }
.msg {
  display: flex; align-items: center; gap: 12px;
  padding: 12px 14px;
  border-radius: 10px;
  border: 1px solid var(--border-light);
  cursor: pointer;
  transition: background 0.15s;
}
.msg:hover { background: #f8faff; }
.msg.unread { background: var(--info-light); border-color: #bae6fd; }
.msg__icon { font-size: 20px; }
.msg__body { flex: 1; }
.msg__content { font-size: 14px; }
.msg__time { font-size: 12px; color: var(--text-3); margin-top: 4px; }
.msg__dot { width: 8px; height: 8px; background: var(--danger); border-radius: 50%; }
</style>
