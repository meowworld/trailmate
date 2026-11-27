<script setup lang="ts">
import { computed } from 'vue'
import type { JourneyRouteNode } from '@/api/adventure'

const props = defineProps<{
  nodes: JourneyRouteNode[]
  selectedLocationId?: number | null
}>()

const emit = defineEmits<{
  select: [node: JourneyRouteNode]
}>()

const visitedCount = computed(() => props.nodes.filter((node) => node.visited).length)

const approvedIndex = computed(() => {
  const currentIndex = props.nodes.findIndex((node) => node.current)
  if (currentIndex >= 0) return currentIndex
  for (let index = props.nodes.length - 1; index >= 0; index -= 1) {
    if (props.nodes[index]?.visited) return index
  }
  return 0
})

const activeLineHeight = computed(() => {
  if (props.nodes.length <= 1) return '0%'
  return `${(approvedIndex.value / (props.nodes.length - 1)) * 100}%`
})

/**
 * 生成路线标记文本。
 *
 * @param node 路线节点
 * @param index 节点序号
 * @returns 标记内短文本
 */
function markerText(node: JourneyRouteNode, index: number) {
  if (node.current) return String(index + 1).padStart(2, '0')
  if (node.visited) return '✓'
  return String(index + 1).padStart(2, '0')
}

/**
 * 生成节点当前状态文案。
 *
 * @param node 路线节点
 * @returns 面向用户的状态
 */
function stateText(node: JourneyRouteNode) {
  if (node.current) return '你在这里'
  if (node.visited) return node.explored ? '已到访 · 已探索' : '已点亮'
  return node.location.end ? '终点 · 待到达' : '到达后解锁'
}

/**
 * 节点选择只发出事件；是否允许查看由冒险页根据服务端状态判断。
 *
 * @param node 被点击的节点
 */
function selectNode(node: JourneyRouteNode) {
  emit('select', node)
}
</script>

<template>
  <section class="route-map" aria-label="海子沟路线进度">
    <header class="route-head">
      <div>
        <span class="route-kicker">TRAIL ROUTE</span>
        <h2>海子沟主路线</h2>
      </div>
      <div class="progress-copy">
        <strong>{{ visitedCount }} / {{ nodes.length }}</strong>
        <span>已点亮</span>
      </div>
    </header>

    <div class="route-list" :style="{ '--active-line-height': activeLineHeight }">
      <span class="route-line base" aria-hidden="true"></span>
      <span class="route-line active" aria-hidden="true"></span>

      <button
        v-for="(node, index) in nodes"
        :key="node.location.id"
        type="button"
        class="route-stop"
        :class="{
          visited: node.visited,
          current: node.current,
          selected: node.location.id === props.selectedLocationId,
          locked: !node.visited,
        }"
        :aria-current="node.current ? 'step' : undefined"
        @click="selectNode(node)"
      >
        <span class="route-marker">{{ markerText(node, index) }}</span>

        <span class="route-copy">
          <span class="route-title-line">
            <strong>{{ node.location.name }}</strong>
            <small v-if="node.location.altitudeM">{{ node.location.altitudeM }} m</small>
          </span>
          <span class="route-state">{{ stateText(node) }}</span>
        </span>

        <span class="node-preview" :class="{ empty: !node.location.photos.length }">
          <img
            v-if="node.visited && node.location.photos[0]"
            :src="node.location.photos[0].imageUrl"
            :alt="node.location.photos[0].altText ?? `${node.location.name}相册预览`"
          />
          <span v-else>锁</span>
        </span>
      </button>
    </div>

    <p class="route-note">点击已点亮节点可回看照片；前进后当前节点与右侧相册会自动同步。</p>
  </section>
</template>

<style scoped>
.route-map {
  padding: 1.2rem 1.15rem 1rem;
  border: 1px solid rgba(18, 51, 42, 0.1);
  border-radius: 1.15rem;
  background:
    linear-gradient(180deg, rgba(255, 253, 247, 0.98), rgba(255, 253, 247, 0.88)),
    repeating-linear-gradient(35deg, transparent 0 22px, rgba(18, 51, 42, 0.025) 22px 23px);
  box-shadow: 0 18px 45px rgba(18, 51, 42, 0.07);
}

.route-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 0.75rem;
  margin-bottom: 1.1rem;
  padding-bottom: 0.85rem;
  border-bottom: 1px solid rgba(18, 51, 42, 0.08);
}

.route-kicker {
  color: var(--tm-forest);
  font-size: 0.63rem;
  font-weight: 700;
  letter-spacing: 0.22em;
}

.route-head h2 {
  margin: 0.12rem 0 0;
  color: var(--tm-forest-deep);
  font-size: 1.05rem;
}

.progress-copy {
  color: #75877e;
  font-size: 0.7rem;
  text-align: right;
}

.progress-copy strong {
  display: block;
  color: var(--tm-forest);
  font-size: 1.12rem;
}

.route-list {
  position: relative;
  display: grid;
  gap: 0.38rem;
}

.route-line {
  position: absolute;
  top: 1.45rem;
  bottom: 1.45rem;
  left: 1.35rem;
  z-index: 0;
  width: 3px;
  border-radius: 99px;
}

.route-line.base {
  background: #d7ddd7;
}

.route-line.active {
  height: var(--active-line-height);
  bottom: auto;
  background: linear-gradient(180deg, #789c76, var(--tm-forest));
  transition: height 0.7s cubic-bezier(0.22, 1, 0.36, 1);
}

.route-stop {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: 2.75rem minmax(0, 1fr) 3.35rem;
  align-items: center;
  gap: 0.55rem;
  min-height: 4.25rem;
  padding: 0.42rem 0.38rem;
  border: 1px solid transparent;
  border-radius: 0.85rem;
  background: transparent;
  color: inherit;
  font: inherit;
  text-align: left;
  cursor: pointer;
  transition:
    border-color 0.2s ease,
    background 0.2s ease,
    transform 0.2s ease;
}

.route-stop:hover {
  background: rgba(18, 51, 42, 0.045);
  transform: translateX(2px);
}

.route-stop.current {
  border-color: rgba(47, 107, 86, 0.18);
  background: rgba(216, 237, 154, 0.2);
}

.route-stop.selected:not(.current) {
  border-color: rgba(47, 107, 86, 0.14);
  background: rgba(47, 107, 86, 0.07);
}

.route-marker {
  position: relative;
  display: grid;
  width: 2.15rem;
  height: 2.15rem;
  margin: 0 auto;
  place-items: center;
  border: 4px solid #fffdf7;
  border-radius: 50%;
  background: #bdc8c1;
  color: #fff;
  box-shadow: 0 0 0 1px rgba(18, 51, 42, 0.13);
  font-size: 0.64rem;
  font-weight: 700;
}

.route-stop.visited .route-marker {
  background: #5f8568;
}

.route-stop.current .route-marker {
  width: 2.5rem;
  height: 2.5rem;
  background: var(--tm-forest-deep);
  box-shadow:
    0 0 0 0.35rem rgba(47, 107, 86, 0.13),
    0 0.35rem 0.8rem rgba(18, 51, 42, 0.2);
}

.route-stop.current .route-marker::after {
  position: absolute;
  width: 3.25rem;
  height: 3.25rem;
  border: 1px solid rgba(47, 107, 86, 0.27);
  border-radius: 50%;
  content: '';
  animation: current-pulse 2.2s ease-out infinite;
}

.route-copy {
  min-width: 0;
}

.route-title-line {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 0.5rem;
}

.route-title-line strong {
  overflow: hidden;
  color: var(--tm-forest-deep);
  font-size: 0.84rem;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.route-title-line small {
  flex: 0 0 auto;
  color: #93a098;
  font-size: 0.6rem;
}

.route-state {
  display: block;
  margin-top: 0.08rem;
  color: #89988f;
  font-size: 0.65rem;
}

.route-stop.visited .route-state {
  color: var(--tm-forest);
}

.route-stop.current .route-state {
  color: #bd7433;
  font-weight: 700;
}

.node-preview {
  display: grid;
  width: 3.35rem;
  height: 3rem;
  overflow: hidden;
  place-items: center;
  border: 1px solid rgba(18, 51, 42, 0.12);
  border-radius: 0.62rem;
  background: rgba(18, 51, 42, 0.06);
  color: #91a097;
  font-size: 0.58rem;
}

.node-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.node-preview.empty {
  background:
    linear-gradient(135deg, rgba(18, 51, 42, 0.06), rgba(18, 51, 42, 0.02)),
    repeating-linear-gradient(45deg, transparent 0 8px, rgba(18, 51, 42, 0.04) 8px 9px);
}

.route-note {
  margin: 0.9rem 0 0;
  padding-top: 0.75rem;
  border-top: 1px dashed rgba(18, 51, 42, 0.12);
  color: #89988f;
  font-size: 0.66rem;
  line-height: 1.6;
}

@keyframes current-pulse {
  0% {
    opacity: 0.7;
    transform: scale(0.82);
  }

  80%,
  100% {
    opacity: 0;
    transform: scale(1.25);
  }
}

@media (prefers-reduced-motion: reduce) {
  .route-line.active,
  .route-stop {
    transition: none;
  }

  .route-stop.current .route-marker::after {
    animation: none;
  }
}
</style>
