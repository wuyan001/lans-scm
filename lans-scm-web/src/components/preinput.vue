<script setup lang="ts">
import { Search } from "@element-plus/icons-vue";
import { useAttrs, computed, onMounted, useSlots } from "vue";
const props = defineProps({
  title: String,
  showIcon: {
    type: Boolean,
    default: true
  },
  edited: {
    type: Boolean,
    default: true
  },
  required: {
    type: Boolean,
    default: false
  },
  width: {
    type: Number,
    default: 220
  },
  modelValue: String,
  hintText: String
});
const computedShowIcon = computed(() => props.edited && props.showIcon); //当edited是false时,不要显示icon
const emits = defineEmits(["callback", "update:modelValue"]);
// const attrs = useAttrs();
// console.log("==============");
// console.log(attrs);
const callback = () => {
  emits("callback");
};
const handleInput = (e: Event) => {
  const target = e.target as HTMLInputElement;
  emits("update:modelValue", target.value); // 触发更新事件
};
</script>

<template>
  <div class="relative">
    <div class="search-container" :style="{ width: width + 'px' }" :class="{ 'not-editable': !edited }">
      <span v-if="required" style="font-family: monospace; color: red; margin-right: 4px">*</span>
      <span class="search-label">{{ title }}</span>
      <div class="content">
        <input
          :value="modelValue"
          type="text"
          class="search-input"
          :title="modelValue"
          :placeholder="hintText"
          :readonly="!edited"
          :tabindex="edited ? undefined : -1"
          :aria-label="title"
          @input="handleInput" />
        <Search
          v-if="computedShowIcon"
          class="img"
          color="gray"
          style="width: 16px; height: 16px; display: inline-block"
          @click="callback" />
      </div>
    </div>
    <div class="slot">
      <slot name="default" />
    </div>
  </div>
</template>

<style scoped lang="scss">
.search-container {
  display: flex;
  font-size: 13px;
  //align-items: center;
  align-items: flex-end; //关键：让所有子元素底部对齐
  width: 220px;
  overflow: hidden;
  background-color: white !important;
  .search-label {
    margin-right: 10px;
    flex-shrink: 0; //设置不能缩小---或者设置最小宽度
    /* 默认颜色 */
    background-color: white;
    &:hover {
      cursor: default;
    }
  }
  .content {
    border-bottom: 2px solid gray;
    box-sizing: border-box;
    display: flex; //input和img--保证在一行上
    flex: 1;
    /* 默认无边框颜色 */
    transition: border-bottom-color 0.5s;
    min-width: 0; // 允许收缩
    .search-input {
      border: none;
      outline: none;
      flex: 1;
      min-width: 0; // 允许收缩
      overflow: hidden;
      padding-left: 8px;
    }
    .img {
      display: none;
      opacity: 0; // 透明但占据空间
      visibility: hidden; // 不响应鼠标事件
      flex-shrink: 0; //不允许压缩
      transition:
        opacity 0.3s,
        visibility 0.3s; // 平滑过渡
      &:hover {
        cursor: pointer;
      }
    }
  }
  &:hover {
    .content {
      border-bottom-color: #409eff; // 悬停时底部边框变蓝
    }
    .img {
      //display: inline-block;
      opacity: 1; // 显示
      visibility: visible; // 响应鼠标事
    }
  }

  //当不可编辑时----让container的hover失效
  &.not-editable {
    .content {
      border-bottom-color: gray; // 悬停时底部边框变蓝
    }
  }

  //&:focus-within {//内部有input获取焦点时,触发这里
  //  border-bottom-color: #409eff; // 聚焦时底部边框变蓝
  //}
}
.slot {
  position: absolute;
  top: 20px;
  left: 0;
  z-index: 9999;
}
</style>
