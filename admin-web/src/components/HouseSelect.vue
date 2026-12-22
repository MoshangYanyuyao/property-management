<template>
  <el-select
    :model-value="modelValue ?? undefined"
    filterable
    remote
    clearable
    :remote-method="remoteSearch"
    :loading="loading"
    placeholder="输入房屋编号搜索"
    @update:model-value="onUpdate"
  >
    <el-option
      v-for="item in options"
      :key="item.id"
      :label="`${item.houseNo}（${item.ownerNames || '未绑定业主'}）`"
      :value="item.id"
    />
  </el-select>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { fetchHouses } from '@/api/base'
import type { House } from '@/types/base'

defineProps<{ modelValue: number | null }>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: number | null): void
  (e: 'change', house: House | null): void
}>()

const options = ref<House[]>([])
const loading = ref(false)

async function remoteSearch(keyword: string): Promise<void> {
  loading.value = true
  try {
    const result = await fetchHouses({ keyword, page: 1, size: 20 })
    options.value = result.records
  } catch {
    options.value = []
  } finally {
    loading.value = false
  }
}

function onUpdate(value: number | null): void {
  emit('update:modelValue', value ?? null)
  emit('change', options.value.find((item) => item.id === value) ?? null)
}

onMounted(() => remoteSearch(''))
</script>
