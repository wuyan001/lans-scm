<script setup lang="ts">
/** 详情页头：两行；桌面端下滚后收成 56px 吸顶条，同一套元素 */
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { NODE_NAME, STATUS_NAME, TYPE_NAME, isOpen, nextStep, openLogisticsReason, type Step } from "../utils/domain";
import { onScroll, scroller } from "../utils/scroll";

const emit = defineEmits<{ assign: []; measure: []; correct: []; voidOrder: []; finished: [] }>();
const { order, detail, records, assignee, act, form, openForm } = useOrder();
const { busy, error, run } = useAction();

const open = computed(() => isOpen(order.value));
const closed = computed(() => order.value.status === "CLOSED");
const voided = computed(() => order.value.status === "VOIDED");
const processing = computed(() => order.value.status === "PROCESSING");
const step = computed(() => nextStep(order.value));
const primary = computed<Step | null>(() =>
  assignee.value && processing.value && step.value.action && step.value.action !== "close" ? step.value : null
);
/* 同一个动作的表单开着时，页头不再放它的按钮 */
const FORM_OF: Record<string, string> = { ship: "ship", returnNode: "node" };
const headPrimary = computed(() =>
  primary.value && !(form.value && form.value.type === FORM_OF[primary.value.action]) ? primary.value : null
);
const TESTID: Record<string, string> = {
  ship: "act-ship",
  returnNode: "act-node",
  changeMeasure: "act-measure",
  finish: "act-finish"
};

const measureBlock = computed(() => openLogisticsReason(order.value, "更换对策"));
const finishBlock = computed(
  () => openLogisticsReason(order.value, "处理完成") || (order.value.measureId ? "" : "请先选择处理对策。")
);
/* "更换"可用时摘要里有链接 */
const changeLink = computed(
  () =>
    assignee.value &&
    processing.value &&
    !!order.value.measureId &&
    !measureBlock.value &&
    primary.value?.action !== "changeMeasure"
);
interface MenuItem {
  id: string;
  label: string;
  icon: string;
  reason: string;
  testid?: string;
}
/* 页面别处没有入口的操作放进"更多" */
const menuItems = computed<MenuItem[]>(() => {
  if (!assignee.value || !processing.value) return [];
  const items: MenuItem[] = [];
  if (order.value.measureId && primary.value?.action !== "changeMeasure")
    items.push({
      id: "measure",
      label: "更换对策",
      icon: "tag",
      reason: measureBlock.value,
      testid: changeLink.value ? undefined : "act-measure"
    });
  if (primary.value?.action !== "finish")
    items.push({
      id: "finish",
      label: "处理完成",
      icon: "circle-check",
      reason: finishBlock.value,
      testid: "act-finish"
    });
  return items;
});
/* 只剩一个可用项、没有别的入口且没有原因要展示时，直接把这一项露成外框按钮，不折叠进"更多" */
const directItem = computed(() => {
  const item = menuItems.value.length === 1 ? menuItems.value[0] : null;
  return item && !item.reason && item.testid ? item : null;
});
/* 不能操作时说明原因，不再只靠悬停提示 */
const readonlyNote = computed(() => {
  const o = order.value;
  if (o.status === "VOIDED") {
    const reason = records.value.find(r => r.action === "VOID_ORDER")?.content;
    return `工单已作废，只能查看，不计入月报。${reason ? `原因：${reason}` : ""}`;
  }
  if (assignee.value) return "";
  if (o.status === "CLOSED") {
    return detail.value.isAdmin ? "" : `工单已关闭，更正由 ${o.assigneeName} 或管理员追加。`;
  }
  return detail.value.isAdmin
    ? `这张工单由 ${o.assigneeName} 处理。你可以转派或关联单据。`
    : `这张工单由 ${o.assigneeName} 处理，你只能查看。`;
});

async function finish() {
  if (await run(() => act("finish", {}, "已处理完成，接着填写总结"))) emit("finished");
}
function runPrimary() {
  const action = primary.value.action;
  if (action === "ship") openForm("ship");
  else if (action === "returnNode") openForm("node", { correcting: false });
  else if (action === "changeMeasure") emit("measure");
  else if (action === "finish") finish();
}

const menuOpen = ref(false);
const more = ref<HTMLElement>();
function activate(item: MenuItem) {
  if (item.id === "measure") emit("measure");
  else finish();
}
function pick(item: MenuItem) {
  /* 不能点的项保持菜单打开，说明一直在按钮里 */
  if (item.reason) return;
  menuOpen.value = false;
  activate(item);
}
function onMenuKey(e: KeyboardEvent) {
  if (!menuOpen.value || !more.value) return;
  if (e.key === "Escape") {
    e.preventDefault();
    menuOpen.value = false;
    more.value.querySelector("button")?.focus();
  } else if (e.key === "ArrowDown" || e.key === "ArrowUp") {
    e.preventDefault();
    const items = Array.from(more.value.querySelectorAll<HTMLButtonElement>(".menu button"));
    if (!items.length) return;
    const at = items.indexOf(document.activeElement as HTMLButtonElement);
    items[(at + (e.key === "ArrowDown" ? 1 : items.length - 1) + (at < 0 ? 1 : 0)) % items.length]?.focus();
  }
}
function onPointerDown(e: Event) {
  if (menuOpen.value && !more.value?.contains(e.target as Node)) menuOpen.value = false;
}

/* ---------- 吸顶 ---------- */
const head = ref<HTMLElement>();
const stuck = ref(false);
const headHeight = ref(0);
const STUCK_H = 56;
function measureHeight() {
  if (!head.value || stuck.value) return;
  headHeight.value = head.value.getBoundingClientRect().height;
}
function update() {
  if (!head.value) return;
  const box = scroller();
  const origin = box === document.documentElement ? 0 : box.getBoundingClientRect().top;
  const stopAt = STUCK_H - headHeight.value;
  stuck.value =
    window.innerWidth >= 1200 && box.scrollTop > 0 && head.value.getBoundingClientRect().top - origin <= stopAt + 0.5;
}
let stopScroll: () => void;
let observer: ResizeObserver;
onMounted(async () => {
  await nextTick();
  observer = new ResizeObserver(() => {
    measureHeight();
    update();
  });
  observer.observe(head.value);
  stopScroll = onScroll(update);
  document.addEventListener("pointerdown", onPointerDown);
});
onBeforeUnmount(() => {
  observer?.disconnect();
  stopScroll?.();
  document.removeEventListener("pointerdown", onPointerDown);
});
</script>

<template>
  <div
    ref="head"
    class="detail-head"
    :class="{ stuck }"
    :style="headHeight ? { '--head-h': `${headHeight}px` } : undefined">
    <div class="dh-top">
      <router-link class="icon-btn back" to="/servicedesk/order" aria-label="返回工单列表">
        <ServiceIcon name="arrow-left" />
      </router-link>
      <h1 class="num" data-testid="order-code">{{ order.code }}</h1>
      <span class="dh-status" data-testid="order-status">
        <span v-if="!open" data-testid="next-step">{{ STATUS_NAME[order.status] }}</span>
        <template v-else>{{ STATUS_NAME[order.status] }}</template>
      </span>
      <span class="dh-type">{{ TYPE_NAME[order.serviceType] }}</span>
      <div v-if="!voided" class="dh-actions">
        <button
          v-if="detail.isAdmin"
          type="button"
          class="btn ghost"
          data-testid="act-void-order"
          @click="emit('voidOrder')">
          <ServiceIcon name="ban" />
          <span>作废工单</span>
        </button>
        <button
          v-if="closed && (assignee || detail.isAdmin) && form?.type !== 'correct'"
          type="button"
          class="btn outline"
          data-testid="act-correct"
          @click="emit('correct')">
          <ServiceIcon name="pencil" />
          <span>追加更正</span>
        </button>
        <template v-if="open">
          <button
            v-if="detail.canAssign"
            type="button"
            class="btn outline"
            data-testid="act-assign"
            @click="emit('assign')">
            <ServiceIcon name="user-check" />
            <span>转派</span>
          </button>
          <button
            v-if="directItem"
            type="button"
            class="btn outline"
            :data-testid="directItem.testid"
            @click="activate(directItem)">
            <ServiceIcon :name="directItem.icon" />
            <span>{{ directItem.label }}</span>
          </button>
          <div
            v-else-if="menuItems.length"
            ref="more"
            class="more"
            :class="{ open: menuOpen }"
            data-menu
            @keydown="onMenuKey">
            <button type="button" class="btn outline" :aria-expanded="menuOpen" @click="menuOpen = !menuOpen">
              <span>更多</span>
              <ServiceIcon name="chevron-down" :size="14" />
            </button>
            <div class="menu">
              <button
                v-for="item in menuItems"
                :key="item.id"
                type="button"
                :data-testid="item.testid"
                :aria-disabled="item.reason ? 'true' : undefined"
                :aria-describedby="item.reason ? `more-${item.id}-why` : undefined"
                @click="pick(item)">
                <ServiceIcon :name="item.icon" />
                <span class="menu-label">
                  <span>{{ item.label }}</span>
                  <span v-if="item.reason" :id="`more-${item.id}-why`" class="menu-why">{{ item.reason }}</span>
                </span>
              </button>
            </div>
          </div>
          <button
            v-if="headPrimary"
            type="button"
            class="btn main-act"
            :class="{ primary: !form }"
            :data-testid="TESTID[headPrimary.action]"
            :disabled="busy"
            @click="runPrimary">
            <ServiceIcon :name="headPrimary.icon" />
            <span data-testid="next-step">{{ headPrimary.label }}</span>
          </button>
        </template>
      </div>
    </div>
    <div class="dh-second">
      <p class="dh-problem">{{ order.problem }}</p>
      <div class="dh-meta">
        <span class="meta owner">
          责任人
          <b data-testid="order-assignee">{{ order.assigneeName }}</b>
        </span>
        <span v-if="order.measureName" class="meta">
          对策
          <b>{{ order.measureName }}</b>
          <button
            v-if="changeLink"
            type="button"
            class="btn link change-measure"
            data-testid="act-measure"
            aria-label="更换对策"
            @click="emit('measure')">
            更换
          </button>
        </span>
        <template v-if="open">
          <span v-if="!assignee" class="meta next">
            下一步
            <b data-testid="next-step">{{ step.label }}</b>
          </span>
          <span v-else-if="!headPrimary" class="sr" data-testid="next-step">{{ step.label }}</span>
        </template>
      </div>
      <p v-if="readonlyNote" class="readonly-note" data-testid="readonly-note">{{ readonlyNote }}</p>
    </div>
    <FormError :message="error" />
  </div>
</template>
