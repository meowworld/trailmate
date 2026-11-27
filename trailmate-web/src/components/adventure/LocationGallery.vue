<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { JourneyRouteNode } from '@/api/adventure'

const props = defineProps<{
  node: JourneyRouteNode | null
  unlocked: boolean
  nodeNumber?: number
}>()

const selectedIndex = ref(0)
const showMotion = ref(false)

const photos = computed(() => props.node?.location.photos ?? [])
const selectedPhoto = computed(() => photos.value[selectedIndex.value] ?? null)
const hasPhotos = computed(() => photos.value.length > 0)
const canBrowse = computed(() => photos.value.length > 1)

watch(
  () => props.node?.location.id,
  () => {
    selectedIndex.value = 0
    showMotion.value = false
  },
)

/**
 * 切换相册图片；锁定节点不允许通过缩略图绕过解锁。
 *
 * @param index 目标图片序号
 */
function selectPhoto(index: number) {
  if (!props.unlocked) return
  selectedIndex.value = index
  showMotion.value = false
}

/**
 * 在静态照片与本地动态影像之间切换。
 */
function toggleMotion() {
  if (!selectedPhoto.value?.motionUrl) return
  showMotion.value = !showMotion.value
}

/**
 * 查看上一张照片；到达首张时循环到末张。
 */
function showPreviousPhoto() {
  if (!props.unlocked || !canBrowse.value) return
  selectedIndex.value = (selectedIndex.value - 1 + photos.value.length) % photos.value.length
  showMotion.value = false
}

/**
 * 查看下一张照片；到达末张时循环到首张。
 */
function showNextPhoto() {
  if (!props.unlocked || !canBrowse.value) return
  selectedIndex.value = (selectedIndex.value + 1) % photos.value.length
  showMotion.value = false
}
</script>

<template>
  <section v-if="node" class="location-gallery" :class="{ locked: !unlocked }">
    <div
      class="gallery-stage"
      tabindex="0"
      :aria-label="`${node.location.name}相册，${selectedIndex + 1} / ${photos.length}`"
      @keydown.left.prevent="showPreviousPhoto"
      @keydown.right.prevent="showNextPhoto"
    >
      <template v-if="hasPhotos">
        <video
          v-if="showMotion && selectedPhoto?.motionUrl"
          :key="selectedPhoto.motionUrl"
          class="gallery-media"
          :src="selectedPhoto.motionUrl"
          autoplay
          loop
          muted
          playsinline
          controls
        ></video>
        <img
          v-else
          class="gallery-media"
          :src="selectedPhoto!.imageUrl"
          :alt="selectedPhoto!.altText ?? `${node.location.name}游戏意境参考图`"
        />
      </template>
      <div v-else class="gallery-empty">该节点还没有配置相册</div>

      <div class="gallery-badges">
        <span class="gallery-badge current">
          {{ node.current ? '当前节点' : '已到访节点' }}
        </span>
        <span class="gallery-badge reference">本地导入 · 游戏意境参考</span>
      </div>

      <button
        v-if="unlocked && selectedPhoto?.motionUrl"
        type="button"
        class="motion-toggle"
        @click="toggleMotion"
      >
        {{ showMotion ? '查看照片' : '播放动图' }}
      </button>

      <template v-if="unlocked && canBrowse">
        <button
          type="button"
          class="photo-nav previous"
          aria-label="查看上一张照片"
          @click="showPreviousPhoto"
        >
          ‹
        </button>
        <button
          type="button"
          class="photo-nav next"
          aria-label="查看下一张照片"
          @click="showNextPhoto"
        >
          ›
        </button>
        <span class="photo-counter">{{ selectedIndex + 1 }} / {{ photos.length }}</span>
      </template>

      <div class="gallery-copy">
        <p class="gallery-index">
          NODE {{ String(nodeNumber ?? 0).padStart(2, '0') }} ·
          {{ node.location.altitudeM ? `游戏设定 ${node.location.altitudeM} M` : '游戏路线节点' }}
        </p>
        <h2>{{ node.location.name }}</h2>
        <p v-if="selectedPhoto?.caption" class="gallery-caption">
          {{ selectedPhoto.caption }}
        </p>
        <p v-else-if="node.location.description" class="gallery-caption">
          {{ node.location.description }}
        </p>
      </div>

      <div v-if="!unlocked" class="gallery-lock">
        <span class="lock-icon">锁</span>
        <strong>到达「{{ node.location.name }}」后解锁</strong>
        <span>{{ photos.length }} 张旅途影像正在等待你</span>
      </div>
    </div>

    <div v-if="hasPhotos" class="gallery-thumbs" aria-label="地点相册缩略图">
      <button
        v-for="(photo, index) in photos"
        :key="photo.id"
        type="button"
        class="gallery-thumb"
        :class="{ active: index === selectedIndex }"
        :disabled="!unlocked"
        @click="selectPhoto(index)"
      >
        <img :src="photo.imageUrl" :alt="photo.altText ?? photo.caption ?? ''" />
        <span>{{ String(index + 1).padStart(2, '0') }}</span>
        <small v-if="photo.motionUrl">动图</small>
      </button>
      <p class="photo-source-note">
        照片来自本地导入素材，仅用于虚拟徒步练习，不代表实际地点实时画面。
      </p>
    </div>
  </section>
</template>

<style scoped>
.location-gallery {
  display: grid;
  gap: 0.75rem;
  margin-bottom: 1.35rem;
}

.gallery-stage {
  position: relative;
  min-height: clamp(20rem, 53vw, 30rem);
  overflow: hidden;
  border-radius: 1.15rem;
  background: #15221d;
  box-shadow: 0 1.25rem 3rem rgba(12, 45, 37, 0.18);
}

.gallery-stage::after {
  position: absolute;
  inset: 0;
  z-index: 1;
  background:
    linear-gradient(180deg, transparent 42%, rgba(8, 28, 22, 0.8) 100%),
    linear-gradient(90deg, rgba(8, 28, 22, 0.18), transparent 48%);
  pointer-events: none;
  content: '';
}

.gallery-media {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

video.gallery-media {
  object-position: center;
}

.gallery-empty {
  display: grid;
  min-height: 24rem;
  place-items: center;
  color: rgba(255, 255, 255, 0.6);
}

.gallery-badges {
  position: absolute;
  z-index: 3;
  top: 1rem;
  left: 1rem;
  display: flex;
  flex-wrap: wrap;
  gap: 0.45rem;
}

.gallery-badge {
  padding: 0.36rem 0.7rem;
  border: 1px solid rgba(255, 255, 255, 0.28);
  border-radius: 999px;
  color: #fff;
  background: rgba(8, 28, 22, 0.42);
  backdrop-filter: blur(10px);
  font-size: 0.66rem;
  font-weight: 600;
}

.gallery-badge.current {
  border-color: transparent;
  color: var(--tm-forest-deep);
  background: #d8e7a7;
}

.motion-toggle {
  position: absolute;
  z-index: 4;
  top: 0.95rem;
  right: 1rem;
  padding: 0.42rem 0.8rem;
  border: 1px solid rgba(255, 255, 255, 0.4);
  border-radius: 999px;
  color: #fff;
  background: rgba(8, 28, 22, 0.46);
  font: inherit;
  font-size: 0.7rem;
  cursor: pointer;
  backdrop-filter: blur(10px);
}

.photo-nav {
  position: absolute;
  z-index: 4;
  top: 50%;
  display: grid;
  width: 2.35rem;
  height: 2.35rem;
  place-items: center;
  border: 1px solid rgba(255, 255, 255, 0.45);
  border-radius: 50%;
  color: #fff;
  background: rgba(8, 28, 22, 0.42);
  font: inherit;
  font-size: 1.55rem;
  line-height: 1;
  cursor: pointer;
  transform: translateY(-50%);
  backdrop-filter: blur(10px);
  transition:
    background 0.2s ease,
    transform 0.2s ease;
}

.photo-nav:hover {
  background: rgba(8, 28, 22, 0.68);
}

.photo-nav.previous {
  left: 1rem;
}

.photo-nav.next {
  right: 1rem;
}

.photo-nav.previous:hover {
  transform: translate(-2px, -50%);
}

.photo-nav.next:hover {
  transform: translate(2px, -50%);
}

.photo-counter {
  position: absolute;
  z-index: 4;
  right: 1rem;
  bottom: 1rem;
  padding: 0.32rem 0.6rem;
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 999px;
  color: rgba(255, 255, 255, 0.9);
  background: rgba(8, 28, 22, 0.46);
  font-size: 0.66rem;
  backdrop-filter: blur(8px);
}

.gallery-copy {
  position: absolute;
  z-index: 3;
  right: 1.3rem;
  bottom: 1.3rem;
  left: 1.5rem;
  max-width: 34rem;
  color: #fff;
}

.gallery-index {
  margin: 0 0 0.25rem;
  color: rgba(231, 243, 197, 0.9);
  font-size: 0.64rem;
  letter-spacing: 0.18em;
}

.gallery-copy h2 {
  margin: 0;
  font-size: clamp(1.9rem, 5vw, 2.7rem);
  line-height: 1.15;
}

.gallery-caption {
  margin: 0.35rem 0 0;
  color: rgba(255, 255, 255, 0.78);
  font-size: 0.82rem;
  line-height: 1.7;
}

.gallery-lock {
  position: absolute;
  z-index: 5;
  inset: 0;
  display: grid;
  align-content: center;
  justify-items: center;
  gap: 0.35rem;
  color: #fff;
  background: rgba(12, 34, 28, 0.48);
  backdrop-filter: blur(8px);
}

.lock-icon {
  display: grid;
  width: 3.25rem;
  height: 3.25rem;
  margin-bottom: 0.35rem;
  place-items: center;
  border: 1px solid rgba(255, 255, 255, 0.4);
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.11);
  font-size: 0.72rem;
}

.gallery-lock strong {
  font-size: 1.05rem;
}

.gallery-lock span:last-child {
  color: rgba(255, 255, 255, 0.7);
  font-size: 0.76rem;
}

.locked .gallery-media {
  filter: blur(3px) saturate(0.65);
  transform: scale(1.03);
}

.gallery-thumbs {
  display: grid;
  grid-template-columns: repeat(3, 5.6rem) minmax(10rem, 1fr);
  align-items: center;
  gap: 0.55rem;
}

.gallery-thumb {
  position: relative;
  height: 4.2rem;
  overflow: hidden;
  padding: 0;
  border: 2px solid transparent;
  border-radius: 0.7rem;
  background: #d9dfda;
  cursor: pointer;
}

.gallery-thumb.active {
  border-color: var(--tm-forest);
  box-shadow: 0 0 0 2px rgba(47, 107, 86, 0.13);
}

.gallery-thumb:disabled {
  cursor: not-allowed;
}

.gallery-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.gallery-thumb span,
.gallery-thumb small {
  position: absolute;
  right: 0.25rem;
  bottom: 0.22rem;
  padding: 0.1rem 0.28rem;
  border-radius: 0.25rem;
  color: #fff;
  background: rgba(8, 28, 22, 0.62);
  font-size: 0.56rem;
}

.gallery-thumb small {
  top: 0.25rem;
  right: 0.25rem;
  bottom: auto;
  background: rgba(47, 107, 86, 0.82);
}

.photo-source-note {
  margin: 0;
  color: #8a9a91;
  font-size: 0.66rem;
  line-height: 1.6;
}

@media (prefers-reduced-motion: reduce) {
  .gallery-media {
    transition: none;
  }
}
</style>
