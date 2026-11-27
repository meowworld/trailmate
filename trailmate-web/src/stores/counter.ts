import { ref, computed } from 'vue'
import { defineStore } from 'pinia'

export const useCounterStore = defineStore('counter', () => {
  const count = ref(0)
  const doubleCount = computed(() => count.value * 2)

  /**
   * 将示例计数器增加 1。
   */
  function increment() {
    count.value++
  }

  return { count, doubleCount, increment }
})
