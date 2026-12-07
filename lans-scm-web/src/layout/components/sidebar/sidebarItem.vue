<script setup lang="ts">
import path from "path";
import { getConfig } from "@/config";
import LinkItem from "./linkItem.vue";
import { menuType } from "../../types";
import extraIcon from "./extraIcon.vue";
import { ReText } from "@/components/ReText";
import { useNav } from "@/layout/hooks/useNav";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import { type PropType, type CSSProperties, ref, toRaw, computed, useAttrs, onMounted } from "vue";

import ArrowUp from "@iconify-icons/ep/arrow-up-bold";
import EpArrowDown from "@iconify-icons/ep/arrow-down-bold";
import ArrowLeft from "@iconify-icons/ep/arrow-left-bold";
import ArrowRight from "@iconify-icons/ep/arrow-right-bold";
import { useAppStoreHook } from "@/store/modules/app";

const attrs = useAttrs();
const { layout, isCollapse, tooltipEffect, getDivStyle } = useNav();

const props = defineProps({
  item: {
    type: Object as PropType<menuType>
  },
  isNest: {
    type: Boolean,
    default: false
  },
  basePath: {
    type: String,
    default: ""
  }
});

const getNoDropdownStyle = computed((): CSSProperties => {
  // 此处设置menuitem中的图标和字体的颜色
  return {
    width: "100%",
    display: "flex",
    alignItems: "center"
  };
});

const getSubMenuIconStyle = computed((): CSSProperties => {
  return {
    display: "flex",
    justifyContent: "center",
    alignItems: "center",
    margin: layout.value === "horizontal" ? "0 5px 0 0" : isCollapse.value ? "0 auto" : "0 5px 0 0"
  };
});

const expandCloseIcon = computed(() => {
  if (!getConfig()?.MenuArrowIconNoTransition) return "";
  return {
    "expand-close-icon": useRenderIcon(EpArrowDown),
    "expand-open-icon": useRenderIcon(ArrowUp),
    "collapse-close-icon": useRenderIcon(ArrowRight),
    "collapse-open-icon": useRenderIcon(ArrowLeft)
  };
});

const onlyOneChild: menuType = ref(null);

function hasOneShowingChild(children: menuType[] = [], parent: menuType) {
  const showingChildren = children.filter((item: any) => {
    onlyOneChild.value = item;
    return true;
  });

  if (showingChildren[0]?.meta?.showParent) {
    return false;
  }

  if (showingChildren.length === 1) {
    return true;
  }

  if (showingChildren.length === 0) {
    onlyOneChild.value = { ...parent, path: "", noShowingChildren: true };
    return true;
  }
  return false;
}

function resolvePath(routePath) {
  const httpReg = /^http(s?):\/\//;
  if (httpReg.test(routePath) || httpReg.test(props.basePath)) {
    return routePath || props.basePath;
  } else {
    // 使用path.posix.resolve替代path.resolve 避免windows环境下使用electron出现盘符问题
    return path.posix.resolve(props.basePath, routePath);
  }
}

const pureApp = useAppStoreHook();
const menuitemclick = e => {
  //查看当前是什么模式---然后再判断是否要关闭
  // if(layout.value == 'double' && !isCollapse.value){
  //     pureApp.toggleSideBar();
  // }
};
</script>

<template>
  <link-item
    v-if="
      hasOneShowingChild(props.item.children, props.item) && (!onlyOneChild.children || onlyOneChild.noShowingChildren)
    "
    :to="item">
    <!--    lsg-此处设置menuitem的字体和图标的颜色(style="color: yellow")-->
    <!--    @click="menuitemclick"-->
    <el-menu-item
      :index="resolvePath(onlyOneChild.path)"
      :class="{ 'submenu-title-noDropdown': !isNest }"
      :style="getNoDropdownStyle"
      @click="menuitemclick"
      v-bind="attrs">
      <!--      lsg-下面class,可以设置menuitem中图标的颜色-->
      <div v-if="toRaw(props.item.meta.icon)" class="sub-menu-icon" :style="getSubMenuIconStyle">
        <component
          :is="useRenderIcon(toRaw(onlyOneChild.meta.icon) || (props.item.meta && toRaw(props.item.meta.icon)))" />
      </div>
      <!--      <el-text-->
      <!--        v-if="-->
      <!--          (!props.item?.meta.icon &&-->
      <!--            isCollapse &&-->
      <!--            layout === 'vertical' &&-->
      <!--            props.item?.pathList?.length === 1) ||-->
      <!--          (!onlyOneChild.meta.icon &&-->
      <!--            isCollapse &&-->
      <!--            layout === 'mix' &&-->
      <!--            props.item?.pathList?.length === 2)-->
      <!--        "-->
      <!--        truncated-->
      <!--        class="!px-4 !text-inherit"-->
      <!--      >-->
      <!--        {{ onlyOneChild.meta.title }}-->
      <!--      </el-text>-->
      <el-text
        v-if="
          (!props.item?.meta.icon && isCollapse && layout === 'vertical' && props.item?.pathList?.length === 1) ||
          (!onlyOneChild.meta.icon && isCollapse && /mix|double/.test(layout) && props.item?.pathList?.length === 2)
        "
        truncated
        class="!w-full !pl-4 !text-inherit">
        {{ onlyOneChild.meta.title }}
      </el-text>

      <template #title>
        <div :style="getDivStyle">
          <ReText
            :tippyProps="{
              offset: [0, -10],
              theme: tooltipEffect
            }"
            class="!text-inherit">
            <!-- lsg-这里是el-menu-item的地方-->
            {{ onlyOneChild.meta.title }}
          </ReText>
          <extraIcon :extraIcon="onlyOneChild.meta.extraIcon" />
        </div>
      </template>
    </el-menu-item>
  </link-item>

  <el-sub-menu v-else ref="subMenu" teleported :index="resolvePath(props.item.path)" v-bind="expandCloseIcon">
    <template #title>
      <div v-if="toRaw(props.item.meta.icon)" :style="getSubMenuIconStyle" class="sub-menu-icon">
        <component :is="useRenderIcon(props.item.meta && toRaw(props.item.meta.icon))" />
      </div>
      <ReText
        v-if="!(layout === 'vertical' && isCollapse && toRaw(props.item.meta.icon) && props.item.parentId === null)"
        :tippyProps="{
          offset: [0, -10],
          theme: tooltipEffect
        }"
        :class="{
          '!text-inherit': true,
          '!pl-4': layout !== 'horizontal' && isCollapse && !toRaw(props.item.meta.icon) && props.item.parentId === null
        }">
        {{ props.item.meta.title }}
      </ReText>
      <extraIcon v-if="!isCollapse" :extraIcon="props.item.meta.extraIcon" />
    </template>

    <!--    一级标题的下划线-->
    <!--        <hr  style="margin: 0px 40px;color: lightgray"/>-->
    <!--        <hr v-if="props.item.pathList.length == 1 " style="margin: 0px 40px;color: lightgray"/>-->

    <sidebar-item
      v-for="child in props.item.children"
      :key="child.path"
      :is-nest="true"
      :item="child"
      :base-path="resolvePath(child.path)"
      class="nest-menu" />
  </el-sub-menu>
</template>
<style lang="scss" scoped></style>
