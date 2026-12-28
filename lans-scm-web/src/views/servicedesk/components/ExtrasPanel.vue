<script setup lang="ts">
/** 服务历史和关联单据：都没有就整段不出现 */
import { computed, onMounted, ref, watch } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import { serviceOrderApi, type DocLink, type ServiceOrder } from "@/api/servicedesk";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { ask } from "../utils/feedback";
import { DOC_TYPE_NAME, STATUS_NAME, dateTime, isOpen, normSerial } from "../utils/domain";

const emit = defineEmits<{ link: []; doc: [link: DocLink] }>();
const { order, detail, assignee, act } = useOrder();
const open = ref(false);
const bySerial = ref<ServiceOrder[]>([]);
const byCustomer = ref<ServiceOrder[]>([]);
const loaded = ref(false);
const by = ref<"serial" | "customer">("serial");
const showAll = ref(false);
const { busy, error, run } = useAction();

async function loadHistory() {
  const o = order.value;
  const none = Promise.resolve([] as ServiceOrder[]);
  loaded.value = false;
  try {
    [bySerial.value, byCustomer.value] = await Promise.all([
      o.serialCode ? serviceOrderApi.history({ serialCode: o.serialCode, excludeId: o.id }) : none,
      serviceOrderApi.history({ customerId: o.customerId, customerName: o.customerName, excludeId: o.id })
    ]);
  } catch {
    /* 历史取不到不影响处理工单 */
  } finally {
    loaded.value = true;
  }
}
/* 改过客户或机器号才重新查 */
watch(() => `${order.value.serialCode}|${order.value.customerId}|${order.value.customerName}`, loadHistory);
onMounted(loadHistory);

const view = computed(() => {
  if (by.value === "serial" && !bySerial.value.length) return "customer";
  if (by.value === "customer" && !byCustomer.value.length) return "serial";
  return by.value;
});
const list = computed(() => (view.value === "serial" ? bySerial.value : byCustomer.value));
const serialHint = computed(() => {
  if (!loaded.value || bySerial.value.length) return "";
  return order.value.serialCode ? "这台机器没有其他工单" : "这张工单没有填机器号";
});
const sameMachine = (x: ServiceOrder) =>
  view.value === "customer" &&
  !!order.value.serialCode &&
  normSerial(x.serialCode) === normSerial(order.value.serialCode);
const hasHistory = computed(() => bySerial.value.length + byCustomer.value.length > 0);
const linkable = computed(() => (assignee.value || detail.value.isAdmin) && isOpen(order.value));
/* 已关闭的工单只有管理员能撤销关联(作废前要先撤) */
const unlinkable = computed(() => linkable.value || (detail.value.isAdmin && order.value.status === "CLOSED"));
const links = computed(() => detail.value.docs.filter(d => !d.revoked));
const hasDocs = computed(() => linkable.value || links.value.length > 0);
const title = computed(() =>
  hasHistory.value && hasDocs.value ? "服务历史与关联单据" : hasHistory.value ? "服务历史" : "关联单据"
);
async function unlink(l: DocLink) {
  const ok = await ask({
    title: `撤销关联 ${l.docCode}？`,
    text: "处理记录会保留关联和撤销两条。",
    okText: "撤销关联",
    cancelText: "取消"
  });
  if (!ok) return;
  run(() => act("unlinkDoc", { linkId: l.id }, `已撤销关联 ${l.docCode}`));
}
</script>

<template>
  <section
    v-if="hasHistory || hasDocs"
    class="sec sec-extra"
    :class="{ open, single: !(hasHistory && hasDocs) }"
    :aria-label="title">
    <button type="button" class="m-toggle" :aria-expanded="open" @click="open = !open">
      <span>{{ title }}</span>
      <ServiceIcon :name="open ? 'chevron-down' : 'chevron-right'" />
    </button>
    <div class="m-body">
      <div v-if="hasHistory" class="sub-sec sec-history">
        <div class="sec-head">
          <h2>服务历史</h2>
          <select
            class="plain"
            aria-label="服务历史按什么查"
            :value="view"
            @change="by = ($event.target as HTMLSelectElement).value as 'serial' | 'customer'">
            <option value="serial" :disabled="!bySerial.length">按机器号</option>
            <option value="customer" :disabled="!byCustomer.length">按客户</option>
          </select>
        </div>
        <p v-if="serialHint" class="field-note history-hint">{{ serialHint }}</p>
        <ul class="history">
          <li v-for="x in showAll ? list : list.slice(0, 3)" :key="x.id">
            <router-link class="h-row" :to="{ path: '/servicedesk/order', query: { id: x.id } }">
              <span class="h-top">
                <b class="num">{{ x.code }}</b>
                <span class="h-status">{{ STATUS_NAME[x.status] }}</span>
                <span class="num date">{{ dateTime(x.createTime).slice(0, 10) }}</span>
                <span class="h-serial num">{{ x.serialCode || "未填机器号" }}</span>
                <span v-if="sameMachine(x)" class="tag">同一台机器</span>
              </span>
              <span class="clip2">{{ x.problem }}</span>
              <span class="chev"><ServiceIcon name="chevron-right" :size="14" /></span>
            </router-link>
          </li>
        </ul>
        <button
          v-if="list.length > 3"
          type="button"
          class="btn link"
          :aria-expanded="showAll"
          @click="showAll = !showAll">
          {{ showAll ? "收起" : "显示更多" }}
        </button>
      </div>
      <div v-if="hasDocs" class="sub-sec sec-docs">
        <div class="sec-head">
          <h2>关联单据</h2>
          <button v-if="linkable" type="button" class="btn link" data-testid="act-linkdoc" @click="emit('link')">
            <ServiceIcon name="plus" />
            <span>关联单据</span>
          </button>
        </div>
        <ul v-if="links.length" class="docs">
          <li v-for="l in links" :key="l.id">
            <button type="button" class="doc-row" @click="emit('doc', l)">
              <span class="doc-main">
                <span>{{ DOC_TYPE_NAME[l.docType] }}</span>
                <b class="num">{{ l.docCode }}</b>
              </span>
              <span v-if="l.remark" class="hint">{{ l.remark }}</span>
            </button>
            <span class="doc-end">
              <button
                v-if="unlinkable"
                type="button"
                class="btn link"
                data-testid="doc-unlink"
                :aria-label="`撤销关联 ${l.docCode}`"
                :disabled="busy"
                @click="unlink(l)">
                <ServiceIcon name="unlink" />
                <span>撤销关联</span>
              </button>
              <span class="chev"><ServiceIcon name="chevron-right" :size="14" /></span>
            </span>
          </li>
        </ul>
        <p v-else class="empty doc-empty">还没有关联单据</p>
        <FormError :message="error" />
      </div>
    </div>
  </section>
</template>
