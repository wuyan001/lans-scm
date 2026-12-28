<script setup lang="ts">
/** 详情已取到：页头、正文、右栏，以及从这里打开的抽屉和对话框 */
import { computed, nextTick, onBeforeUnmount, onMounted, ref, shallowRef, watch } from "vue";
import DetailHead from "./DetailHead.vue";
import SummaryForm from "./SummaryForm.vue";
import SummaryRead from "./SummaryRead.vue";
import CorrectForm from "./CorrectForm.vue";
import Composer from "./Composer.vue";
import Timeline from "./Timeline.vue";
import ShipPanel from "./ShipPanel.vue";
import ReturnPanel from "./ReturnPanel.vue";
import ClientPanel from "./ClientPanel.vue";
import ExtrasPanel from "./ExtrasPanel.vue";
import AssignModal from "./AssignModal.vue";
import MeasureModal from "./MeasureModal.vue";
import VoidModal from "./VoidModal.vue";
import VoidOrderModal from "./VoidOrderModal.vue";
import NewShipModal from "./NewShipModal.vue";
import LinkDocModal from "./LinkDocModal.vue";
import DocDetailModal from "./DocDetailModal.vue";
import OrderDrawer from "./OrderDrawer.vue";
import type { DocLink, OrderDetail } from "@/api/servicedesk";
import { createOrderContext } from "../utils/orderContext";
import { isOpen, returnPending, shipPending, type LogisticsKind } from "../utils/domain";
import { addImages, pastedImages } from "../utils/images";
import { anyDirty, askDiscard } from "../utils/feedback";
import { scroller } from "../utils/scroll";

const props = defineProps<{ initial: OrderDetail; todo?: string }>();
const detail = shallowRef(props.initial);
const { order, assignee, form, openForm, closeForm, paste, apply } = createOrderContext(detail);

type Dialog =
  | { kind: "assign" | "measure" | "newShip" | "link" | "edit" | "voidOrder" }
  | { kind: "void"; round: LogisticsKind }
  | { kind: "doc"; link: DocLink };
const dialog = ref<Dialog | null>(null);
const close = () => (dialog.value = null);
/* 重新派发可能让当前责任人失去编辑区，先确认再放弃未保存的草稿 */
async function openAssign() {
  if (anyDirty() && !(await askDiscard())) return;
  dialog.value = { kind: "assign" };
}

const summarizing = computed(() => order.value.status === "SUMMARIZING");
const closed = computed(() => order.value.status === "CLOSED");
const voided = computed(() => order.value.status === "VOIDED");
const canProcess = computed(() => assignee.value && isOpen(order.value));
async function openVoidOrder() {
  if (anyDirty() && !(await askDiscard())) return;
  closeForm();
  dialog.value = { kind: "voidOrder" };
}
/* 正在办的排前面 */
const shipFirst = computed(() => shipPending(order.value) && !returnPending(order.value));
const hasShip = computed(() => !!order.value.shipDueDate || order.value.shipRound > 0);
const hasReturn = computed(() => !!order.value.returnNode || order.value.returnRound > 0);

const root = ref<HTMLElement>();
/* 展开就地表单或跳到总结后，让焦点项露出来；滚动放到下一帧，表单标题和首项落在吸顶区与底栏之间 */
function reveal(selector: string) {
  return nextTick().then(() => {
    const el = root.value?.querySelector<HTMLElement>(selector);
    el?.focus({ preventScroll: true });
    const anchor = el?.closest<HTMLElement>(".inline-anchor") || el?.closest<HTMLElement>(".sec");
    if (!anchor) return;
    requestAnimationFrame(() => {
      const reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
      anchor.scrollIntoView({ block: "start", behavior: reduce ? "auto" : "smooth" });
    });
  });
}
const focusSummary = () => reveal('[data-testid="sum-cause"]');

/* 表单打开时聚焦第一项，关掉后焦点回到打开它的按钮 */
let opener: HTMLElement | null = null;
watch(
  () => form.value?.key,
  async key => {
    if (key) {
      const active = document.activeElement as HTMLElement;
      if (!active?.closest(".inline-anchor")) opener = active;
      const first = {
        ship: "ship-no",
        node: "node-select",
        correct: "correct-text"
      }[form.value.type];
      return reveal(`[data-testid="${first}"]`);
    }
    await nextTick();
    const target = opener?.isConnected ? opener : root.value?.querySelector<HTMLElement>(".dh-actions .main-act");
    target?.focus({ preventScroll: true });
  }
);

function onPaste(e: ClipboardEvent) {
  if (document.querySelector("dialog[open]")) return;
  const files = pastedImages(e);
  if (!files.length) return;
  const list = paste.form || (canProcess.value ? paste.note : null);
  if (!list) return;
  e.preventDefault();
  addImages(list, files);
}

/* 列表里点"下一步"进来，直接打开对应操作；只做一次 */
async function runTodo() {
  if (props.todo === "ship") openForm("ship");
  else if (props.todo === "returnNode") openForm("node", { correcting: false });
  else if (props.todo === "changeMeasure") dialog.value = { kind: "measure" };
  else if (props.todo === "close") focusSummary();
  else if (props.todo === "finish") reveal('[data-testid="act-finish"]');
}
onMounted(() => {
  scroller().scrollTop = 0;
  document.addEventListener("paste", onPaste);
  runTodo();
});
onBeforeUnmount(() => document.removeEventListener("paste", onPaste));

function saved(next: OrderDetail) {
  apply(next);
  close();
}
</script>

<template>
  <div ref="root" class="page-detail" :class="`status-${order.status}`">
    <DetailHead
      @assign="openAssign"
      @measure="dialog = { kind: 'measure' }"
      @correct="openForm('correct')"
      @void-order="openVoidOrder"
      @finished="focusSummary" />
    <div class="cols panel">
      <div class="col-main">
        <SummaryForm v-if="summarizing && assignee" />
        <SummaryRead v-else-if="summarizing || closed || voided" />
        <CorrectForm v-if="closed && form?.type === 'correct'" :key="form.key" />
        <Timeline>
          <Composer v-if="canProcess" :collapsible="summarizing" />
        </Timeline>
      </div>
      <aside class="col-side" aria-label="物流与客户">
        <template v-for="kind in shipFirst ? ['ship', 'return'] : ['return', 'ship']" :key="kind">
          <ShipPanel
            v-if="kind === 'ship' && hasShip"
            @new-ship="dialog = { kind: 'newShip' }"
            @void-round="dialog = { kind: 'void', round: $event }" />
          <ReturnPanel
            v-else-if="kind === 'return' && hasReturn"
            @void-round="dialog = { kind: 'void', round: $event }" />
        </template>

        <ClientPanel @edit="dialog = { kind: 'edit' }" />
        <ExtrasPanel @link="dialog = { kind: 'link' }" @doc="dialog = { kind: 'doc', link: $event }" />
      </aside>
    </div>

    <AssignModal v-if="dialog?.kind === 'assign'" @close="close" />
    <MeasureModal v-if="dialog?.kind === 'measure'" @close="close" />
    <VoidModal v-if="dialog?.kind === 'void'" :kind="dialog.round" @close="close" />
    <VoidOrderModal v-if="dialog?.kind === 'voidOrder'" @close="close" />
    <NewShipModal v-if="dialog?.kind === 'newShip'" @close="close" />
    <LinkDocModal v-if="dialog?.kind === 'link'" @close="close" />
    <DocDetailModal
      v-if="dialog?.kind === 'doc'"
      :doc-type="dialog.link.docType"
      :doc-id="dialog.link.docId"
      :doc-code="dialog.link.docCode"
      @close="close" />
    <OrderDrawer v-if="dialog?.kind === 'edit'" :order="order" @close="close" @saved="saved" />
  </div>
</template>
