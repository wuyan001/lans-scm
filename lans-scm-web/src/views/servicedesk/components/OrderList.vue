<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from "vue";
import { useRouter } from "vue-router";
import ServiceIcon from "./ServiceIcon.vue";
import SieveArt from "./SieveArt.vue";
import PageState from "./PageState.vue";
import {
  errorText,
  isForbidden,
  serviceOrderApi,
  type DrillKey,
  type ListScope,
  type ListSort,
  type ServiceOrder,
  type ViewCounts
} from "@/api/servicedesk";
import { useUserStoreHook } from "@/store/modules/user";
import { TYPE_NAME, dateTime, mdOf, nextStep, normSerial, urgentClass } from "../utils/domain";
import { listState, loadListState, type ViewId } from "../utils/listState";
import { scroller } from "../utils/scroll";
import { useMedia } from "../utils/useMedia";

const props = defineProps<{
  drill?: DrillKey | null;
  drillMonth?: string | null;
  drillLabel?: string | null;
}>();
const emit = defineEmits<{ create: []; denied: [] }>();
const router = useRouter();
const uid = useUserStoreHook().uid;
const PAGE_SIZE = 20;

const VIEWS: { id: ViewId; name: string; scope: ListScope }[] = [
  { id: "mine", name: "我的待办", scope: "MINE" },
  { id: "all", name: "全部", scope: "ALL" },
  { id: "overdue", name: "到期未寄", scope: "SHIP_OVERDUE" },
  { id: "transit", name: "返厂在途", scope: "RETURN_TRANSIT" },
  { id: "closed", name: "已关闭", scope: "CLOSED" }
];
const TAB_COUNT: ViewId[] = ["mine", "overdue", "transit"];
const SORTS: Record<ListSort, string> = {
  urgent: "紧急工单优先",
  updated_desc: "最后更新：新到旧",
  updated_asc: "最后更新：旧到新",
  code_desc: "工单号：大到小",
  code_asc: "工单号：小到大"
};
const DRILL_NAME: Record<DrillKey, string> = {
  total: "总起数",
  unclosed: "未关闭",
  quality: "质量问题",
  training: "培训问题",
  calibration: "需要校准",
  repair: "需要维修",
  parts: "卖出配件",
  repairTime: "维修时间"
};
const SCOPE_LEAD: Record<ViewId, string> = {
  mine: "我负责的未关闭工单",
  all: "全企业工单，含已关闭和已作废",
  overdue: "全企业到期未寄",
  transit: "全企业返厂在途",
  closed: "全企业已关闭"
};

loadListState();
/* 从报表进来时看全部工单 */
if (props.drill) Object.assign(listState, { view: "all", page: 1 });

const view = computed(() => VIEWS.find(v => v.id === listState.view) || VIEWS[0]);
const counts = ref<ViewCounts | null>(null);
const rows = ref<ServiceOrder[]>([]);
const total = ref(0);
const loading = ref(true);
const loaded = ref(false);
const failed = ref("");
const narrow = useMedia("(max-width: 1199px)");
const filtersOpen = ref(false);
const moreOpen = ref(false);
const search = ref<HTMLInputElement>();
const tabs = ref<HTMLElement>();

const filtersOn = computed(
  () => !!(listState.q.trim() || listState.serial.trim() || listState.type || listState.status)
);
const filtered = computed(() => !!(filtersOn.value || props.drill));
/* 筛选计数只算机器号、类型和状态，主搜索框和排序不算 */
const filterCount = computed(() => [listState.serial.trim(), listState.type, listState.status].filter(Boolean).length);
const pages = computed(() => Math.max(1, Math.ceil(total.value / PAGE_SIZE)));
const mine = computed(() => listState.view === "mine");
const scopeText = computed(() => {
  if (!loaded.value || loading.value) return "";
  const verb = filtered.value ? "筛选出" : "共";
  return `${SCOPE_LEAD[listState.view]}，${verb} ${total.value} 张`;
});

/* 后端按"工单号"精确查；客户参数同时匹配客户名称、联系人和电话 */
function searchParams() {
  const q = listState.q.trim();
  if (!q) return {};
  return /^fw\d+$/i.test(q) ? { code: q.toUpperCase() } : { customer: q };
}

/* 报表下钻：把月份和指标交给后端现算并分页，不再把工单编号塞进地址 */
const drillMonth = computed(() => (props.drill && props.drillMonth ? props.drillMonth : undefined));
const drillMetric = computed(() => (props.drill && props.drillMonth ? props.drill : undefined));
let sequence = 0;
async function load() {
  const mySequence = ++sequence;
  loading.value = true;
  failed.value = "";
  try {
    const page = await serviceOrderApi.page({
      scope: view.value.scope,
      reportMonth: drillMonth.value,
      reportMetric: drillMetric.value,
      serviceType: listState.type,
      status: listState.status || undefined,
      serialCode: normSerial(listState.serial),
      ...searchParams(),
      sort: listState.sort,
      currentPage: listState.page,
      pageSize: PAGE_SIZE
    });
    const nextRows = page.records;
    const nextTotal = page.total;
    if (mySequence !== sequence) return;
    /* 删掉或关闭之后页码可能超出 */
    const last = Math.max(1, Math.ceil(nextTotal / PAGE_SIZE));
    if (listState.page > last) {
      listState.page = last;
      return load();
    }
    rows.value = nextRows;
    total.value = nextTotal;
    loaded.value = true;
  } catch (e) {
    if (mySequence !== sequence) return;
    if (isForbidden(e)) return emit("denied");
    failed.value = errorText(e);
  } finally {
    if (mySequence === sequence) loading.value = false;
  }
}
async function loadCounts() {
  try {
    counts.value = await serviceOrderApi.viewCounts();
  } catch (e) {
    if (isForbidden(e)) emit("denied");
  }
}

let typing = 0;
function onType(key: "q" | "serial", value: string) {
  listState[key] = value;
  listState.page = 1;
  clearTimeout(typing);
  typing = window.setTimeout(load, 300);
}
function onSelect() {
  listState.page = 1;
  load();
}
function selectView(id: ViewId) {
  moreOpen.value = false;
  if (listState.view === id) return;
  Object.assign(listState, { view: id, page: 1 });
  if (id === "closed" || (id !== "all" && listState.status === "VOIDED")) listState.status = "";
  load();
}
function clearFilters() {
  Object.assign(listState, { q: "", serial: "", type: "", status: "", page: 1 });
  load();
}
function turn(delta: number) {
  listState.page += delta;
  load();
  scroller().scrollTop = 0;
}

function open(o: ServiceOrder, action?: string) {
  listState.scroll = scroller().scrollTop;
  /* 要直接打开的操作放在历史记录状态里，不进地址 */
  router.push({ path: "/servicedesk/order", query: { id: o.id }, state: action ? { sdTodo: action } : {} });
}
function onRowClick(e: MouseEvent, o: ServiceOrder) {
  if ((e.target as HTMLElement).closest("a,button") || window.getSelection()?.toString()) return;
  open(o);
}
const cells = computed(() =>
  rows.value.map(o => {
    const step = nextStep(o);
    const actionable = !!step.action && o.assigneeId === uid;
    return {
      o,
      step,
      urgent: urgentClass(o),
      actionable,
      /* 不是自己处理时，下一步读成"待…"，不再是可点的蓝色链接 */
      label: !actionable && step.action ? `待${step.label}` : step.label,
      hint: o.status === "CLOSED" ? "" : step.hint
    };
  })
);

function onKeydown(e: KeyboardEvent) {
  const el = e.target as HTMLElement;
  if (e.key !== "/" || e.metaKey || e.ctrlKey || e.altKey) return;
  if (el.matches("input,textarea,select,[contenteditable]") || document.querySelector("dialog[open]")) return;
  e.preventDefault();
  search.value?.focus();
}
function onPointerDown(e: Event) {
  if (moreOpen.value && !tabs.value?.contains(e.target as Node)) moreOpen.value = false;
}

const stopRestore = watch(loaded, async () => {
  stopRestore();
  await nextTick();
  if (!listState.scroll) return;
  scroller().scrollTop = listState.scroll;
  listState.scroll = 0;
});

onMounted(() => {
  if (!listState.scroll) scroller().scrollTop = 0;
  load();
  loadCounts();
  document.addEventListener("keydown", onKeydown);
  document.addEventListener("pointerdown", onPointerDown);
});
onBeforeUnmount(() => {
  clearTimeout(typing);
  sequence++;
  document.removeEventListener("keydown", onKeydown);
  document.removeEventListener("pointerdown", onPointerDown);
});
</script>

<template>
  <div class="page page-list">
    <section class="panel list" aria-label="工单列表">
      <div class="panel-head">
        <div class="panel-head-title">
          <h1>服务工单</h1>
        </div>
        <nav ref="tabs" class="tabs" :class="{ open: moreOpen }" aria-label="工单视图" data-menu>
          <button
            v-for="v in VIEWS"
            :key="v.id"
            type="button"
            class="tab"
            :class="[v.id, { active: listState.view === v.id }]"
            :data-testid="`view-${v.id}`"
            :data-count="counts?.[v.id]"
            :aria-current="listState.view === v.id ? 'page' : undefined"
            @click="selectView(v.id)">
            {{ v.name }}
            <span
              v-if="TAB_COUNT.includes(v.id) && counts?.[v.id] > 0"
              class="count"
              :class="{ bad: v.id === 'overdue' }">
              {{ counts[v.id] }}
            </span>
          </button>
          <button
            type="button"
            class="tab tab-more"
            :class="{ active: ['transit', 'closed'].includes(listState.view) }"
            :aria-expanded="moreOpen"
            @click="moreOpen = !moreOpen">
            {{ ["transit", "closed"].includes(listState.view) ? view.name : "更多" }}
            <ServiceIcon name="chevron-down" :size="14" />
          </button>
          <div class="menu tabs-menu">
            <button v-for="v in VIEWS.slice(3)" :key="v.id" type="button" @click="selectView(v.id)">
              {{ v.name }}
              <span v-if="TAB_COUNT.includes(v.id) && counts?.[v.id] > 0" class="count">{{ counts[v.id] }}</span>
            </button>
          </div>
        </nav>
        <button type="button" class="btn primary" data-testid="new-order" @click="emit('create')">
          <ServiceIcon name="plus" />
          <span>新建工单</span>
        </button>
      </div>

      <div class="filters" :class="{ open: filtersOpen }" role="search" aria-label="筛选工单">
        <span class="field-ico f-q">
          <ServiceIcon name="search" />
          <input
            ref="search"
            type="text"
            data-testid="search"
            aria-label="按工单号、客户、电话或机器号搜索"
            placeholder="单号、客户、电话、机器号"
            autocomplete="off"
            :value="listState.q"
            @input="onType('q', ($event.target as HTMLInputElement).value)" />
        </span>
        <button
          type="button"
          class="btn filter-toggle"
          :aria-expanded="filtersOpen"
          @click="filtersOpen = !filtersOpen">
          <ServiceIcon name="filter" />
          <span>筛选{{ filterCount ? ` ${filterCount}` : "" }}</span>
        </button>
        <input
          type="text"
          class="f-sn num"
          data-testid="search-serial"
          aria-label="按机器号查询，可只填一部分"
          placeholder="机器号"
          autocomplete="off"
          :value="listState.serial"
          @input="onType('serial', ($event.target as HTMLInputElement).value)" />
        <select
          v-model="listState.type"
          class="f-type"
          data-testid="filter-type"
          aria-label="服务类型"
          @change="onSelect">
          <option value="">全部服务类型</option>
          <option v-for="(name, key) in TYPE_NAME" :key="key" :value="key">{{ name }}</option>
        </select>
        <select
          v-if="listState.view !== 'closed'"
          v-model="listState.status"
          class="f-status"
          data-testid="filter-status"
          aria-label="工单状态"
          @change="onSelect">
          <option value="">全部状态</option>
          <option value="PROCESSING">处理中</option>
          <option value="SUMMARIZING">待总结</option>
          <option v-if="listState.view === 'all'" value="VOIDED">已作废</option>
        </select>
        <button
          type="button"
          class="btn ghost f-clear"
          :class="{ off: !(listState.q || listState.serial || listState.type || listState.status) }"
          @click="clearFilters">
          清空
        </button>
        <span class="f-sort-wrap">
          <label for="list-sort" class="f-sort-label">排序</label>
          <select id="list-sort" v-model="listState.sort" class="f-sort" aria-label="排序方式" @change="onSelect">
            <option v-for="(name, key) in SORTS" :key="key" :value="key">{{ name }}</option>
          </select>
        </span>
      </div>

      <div v-if="drill" class="drill">
        <b class="num">{{ drillMonth }} {{ drillLabel || DRILL_NAME[drill] }}</b>
        <button type="button" class="btn link" aria-label="清除报表筛选" @click="router.push('/servicedesk/order')">
          清除
        </button>
        <router-link :to="{ path: '/servicedesk/report', query: { month: drillMonth } }">返回统计报表</router-link>
      </div>

      <p class="list-scope" data-testid="list-scope" role="status">{{ scopeText }}</p>

      <PageState v-if="failed" title="工单没有加载出来" :text="failed" @retry="load" />
      <div v-else-if="!loaded" class="sk-results" aria-busy="true">
        <span class="sr">加载中</span>
        <div v-for="i in 6" :key="i" class="sk-row" aria-hidden="true">
          <span><i class="bone" style="width: 104px; height: 14px" /></span>
          <span><i class="bone" style="width: 128px; height: 14px" /></span>
          <span class="sk-prob"><i class="bone" style="width: 72%; height: 14px" /></span>
          <span><i class="bone" style="width: 64px; height: 14px" /></span>
          <span><i class="bone" style="width: 96px; height: 14px" /></span>
          <span class="sk-time"><i class="bone" style="width: 40px; height: 12px" /></span>
        </div>
      </div>
      <div v-else-if="!rows.length" class="state" :class="{ 'empty-filtered': filtered }">
        <template v-if="filtered">
          <SieveArt />
          <h2>没有匹配的工单</h2>
          <button v-if="view.id === 'mine' && filtersOn" type="button" class="btn" @click="selectView('all')">
            在全部工单中查找
          </button>
        </template>
        <template v-else>
          <h2>
            {{
              view.id === "mine" ? "没有等你处理的工单" : view.id === "all" ? "还没有工单" : `没有${view.name}的工单`
            }}
          </h2>
          <button v-if="view.id === 'all'" type="button" class="btn" @click="emit('create')">新建工单</button>
        </template>
      </div>
      <div v-else :class="{ 'is-busy': loading }">
        <ul v-if="narrow" class="cards">
          <li
            v-for="{ o, step, urgent, actionable, hint, label } in cells"
            :key="o.id"
            :class="urgent"
            data-testid="row"
            :data-code="o.code"
            @click="onRowClick($event, o)">
            <div class="c-top">
              <span>
                <a class="code num" href="#" @click.prevent="open(o)">{{ o.code }}</a>
                <span v-if="!mine" class="c-owner">{{ o.assigneeName }}</span>
              </span>
              <span v-if="o.measureName" class="c-measure">{{ o.measureName }}</span>
            </div>
            <p class="c-cust">
              <b :title="o.customerName">{{ o.customerName }}</b>
              <span v-if="o.serialCode" class="num">{{ o.serialCode }}</span>
            </p>
            <p class="c-problem clip2">{{ o.problem }}</p>
            <p class="c-meta">
              <span>{{ TYPE_NAME[o.serviceType] }}</span>
              <time :datetime="o.updateTime" :title="dateTime(o.updateTime)">
                {{ dateTime(o.updateTime).slice(0, 10) }}
              </time>
            </p>
            <div class="c-bottom">
              <template v-if="hint">
                <span v-if="step.tone === 'mute'" class="hint">{{ hint }}</span>
                <span v-else class="tag signal" :class="step.tone">{{ hint }}</span>
              </template>
              <a v-if="actionable" class="ns-action" href="#" @click.prevent="open(o, step.action)">{{ label }}</a>
              <span
                v-else
                class="ns-action"
                :class="step.action ? 'other' : 'mute'"
                :title="step.action ? `由 ${o.assigneeName} 处理` : undefined">
                {{ label }}
              </span>
            </div>
            <span class="chev"><ServiceIcon name="chevron-right" :size="14" /></span>
          </li>
        </ul>
        <table v-else class="orders">
          <caption class="sr">
            服务工单
          </caption>
          <colgroup>
            <col class="col-code" />
            <col class="col-cust" />
            <col />
            <col class="col-measure" />
            <col class="col-next" />
            <col v-if="!mine" class="col-owner" />
            <col class="col-time" />
          </colgroup>
          <thead>
            <tr>
              <th scope="col">工单</th>
              <th scope="col">客户</th>
              <th scope="col">问题</th>
              <th scope="col">对策</th>
              <th scope="col">下一步</th>
              <th v-if="!mine" scope="col">责任人</th>
              <th scope="col" class="right">更新</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="{ o, step, urgent, actionable, hint, label } in cells"
              :key="o.id"
              :class="urgent"
              data-testid="row"
              :data-code="o.code"
              @click="onRowClick($event, o)">
              <td>
                <a class="code num" href="#" @click.prevent="open(o)">{{ o.code }}</a>
                <span class="sub">{{ TYPE_NAME[o.serviceType] }}</span>
              </td>
              <td>
                <span class="strong clip1" :title="o.customerName">{{ o.customerName }}</span>
                <span v-if="o.serialCode" class="sub num clip1" :title="o.serialCode">{{ o.serialCode }}</span>
              </td>
              <td>
                <span class="clip2" :title="o.problem">{{ o.problem }}</span>
              </td>
              <td>
                <span v-if="o.measureName" class="clip1" :title="o.measureName">{{ o.measureName }}</span>
              </td>
              <td>
                <span class="ns">
                  <a v-if="actionable" class="ns-action" href="#" @click.prevent="open(o, step.action)">
                    <span>{{ label }}</span>
                  </a>
                  <span
                    v-else
                    class="ns-action"
                    :class="step.action ? 'other' : 'mute'"
                    :title="step.action ? `由 ${o.assigneeName} 处理` : undefined">
                    {{ label }}
                  </span>
                  <template v-if="hint">
                    <span v-if="step.tone === 'mute'" class="hint">{{ hint }}</span>
                    <span v-else class="tag signal" :class="step.tone">{{ hint }}</span>
                  </template>
                </span>
              </td>
              <td v-if="!mine">
                <span class="clip1" :title="o.assigneeName">{{ o.assigneeName }}</span>
              </td>
              <td class="right num">
                <span class="go">
                  <time :datetime="o.updateTime" :title="dateTime(o.updateTime)">{{ mdOf(o.updateTime) }}</time>
                  <span class="chev"><ServiceIcon name="chevron-right" :size="14" /></span>
                </span>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-if="pages > 1" class="list-more">
          <span>
            共
            <span class="num">{{ total }}</span>
            张
          </span>
          <span class="pager">
            <button type="button" class="btn sm" :disabled="listState.page <= 1" @click="turn(-1)">上一页</button>
            <span class="num">{{ listState.page }} / {{ pages }}</span>
            <button type="button" class="btn sm" :disabled="listState.page >= pages" @click="turn(1)">下一页</button>
          </span>
        </div>
      </div>
    </section>
  </div>
</template>
