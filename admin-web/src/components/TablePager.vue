<template>
  <div v-if="total > 0" class="pagination-bar">
    <el-pagination
      v-model:current-page="currentPage"
      v-model:page-size="pageSize"
      background
      layout="total, sizes, prev, pager, next, jumper"
      :page-sizes="pageSizes"
      :total="total"
    />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    total: number
    page: number
    size: number
    pageSizes?: number[]
  }>(),
  { pageSizes: () => [10, 20, 50, 100] }
)

const emit = defineEmits<{
  (e: 'update:page', value: number): void
  (e: 'update:size', value: number): void
  (e: 'change'): void
}>()

const currentPage = computed<number>({
  get: () => props.page,
  set: (value: number) => {
    emit('update:page', value)
    emit('change')
  }
})

const pageSize = computed<number>({
  get: () => props.size,
  set: (value: number) => {
    emit('update:size', value)
    if (props.page !== 1) {
      emit('update:page', 1)
    }
    emit('change')
  }
})
</script>
