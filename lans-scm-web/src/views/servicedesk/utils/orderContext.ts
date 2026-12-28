/** 详情页向各分区提供当前工单和动作入口 */
import { computed, inject, provide, ref, type InjectionKey, type Ref } from "vue";
import { errorText, serviceOrderApi, type OrderAction, type OrderDetail } from "@/api/servicedesk";
import { useUserStoreHook } from "@/store/modules/user";
import { useServiceDeskTodoStoreHook } from "@/store/modules/serviceDeskTodo";
import { askDiscard, toast } from "./feedback";
import type { ReturnNode } from "@/api/servicedesk";

export type InlineForm = "ship" | "node" | "correct";

/** 版本冲突时先取最新内容，填写的内容保留在表单里 */
const STALE = "已被他人更新";

export function createOrderContext(detail: Ref<OrderDetail>) {
  const uid = useUserStoreHook().uid;
  const order = computed(() => detail.value.order);
  const fresh = ref<number[]>([]);

  function apply(next: OrderDetail) {
    const known = new Set(detail.value?.records.map(r => r.id));
    fresh.value = next.records.filter(r => !known.has(r.id)).map(r => r.id);
    detail.value = next;
  }
  async function reload() {
    apply(await serviceOrderApi.detail(order.value.id));
  }
  async function act(action: OrderAction, body: Record<string, unknown>, message: string) {
    try {
      apply(await serviceOrderApi.act(action, { ...body, id: order.value.id, version: order.value.version }));
    } catch (e) {
      if (errorText(e).includes(STALE)) await reload().catch(() => {});
      throw e;
    }
    toast(message);
    if (["assign", "close", "voidOrder"].includes(action)) useServiceDeskTodoStoreHook().refresh();
  }

  /* 右栏和正文里的就地表单，同一时间只开一个 */
  const form = ref<{ type: InlineForm; correcting?: boolean; node?: ReturnNode; key: number } | null>(null);
  let formDirty: (() => boolean) | null = null;
  let formSeq = 0;
  const setFormDirty = (isDirty: (() => boolean) | null) => (formDirty = isDirty);
  async function openForm(type: InlineForm, options?: { correcting?: boolean; node?: ReturnNode }) {
    if (formDirty?.() && !(await askDiscard())) return false;
    formDirty = null;
    form.value = { type, correcting: options?.correcting, node: options?.node, key: ++formSeq };
    return true;
  }
  function closeForm() {
    formDirty = null;
    form.value = null;
  }

  /* 粘贴图片落到哪个列表：打开的就地表单优先，否则处理记录 */
  const paste: { form: string[] | null; note: string[] | null } = { form: null, note: null };

  const context = {
    form,
    openForm,
    closeForm,
    setFormDirty,
    paste,
    detail,
    order,
    fresh,
    uid,
    records: computed(() => detail.value.records),
    assignee: computed(() => order.value.assigneeId === uid),
    act,
    apply,
    reload
  };
  provide(KEY, context);
  return context;
}

export type OrderContext = ReturnType<typeof createOrderContext>;
const KEY: InjectionKey<OrderContext> = Symbol("service-order");
export const useOrder = () => inject(KEY);
