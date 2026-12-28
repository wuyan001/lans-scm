/**
 * 列表的筛选、页码和滚动位置。路由按完整地址重建页面组件，所以放在模块里；
 * 同时写进 sessionStorage,刷新后还原。按登录用户分开存。
 */
import { reactive, watch } from "vue";
import type { ListSort, ServiceType } from "@/api/servicedesk";
import { useUserStoreHook } from "@/store/modules/user";

export type ViewId = "mine" | "all" | "overdue" | "transit" | "closed";
export type ListStatus = "PROCESSING" | "SUMMARIZING" | "VOIDED" | "";

export interface ListState {
  view: ViewId;
  q: string;
  serial: string;
  type: ServiceType | "";
  status: ListStatus;
  sort: ListSort;
  page: number;
  /** 从列表进详情时记下，回来时还原一次 */
  scroll: number;
}

const fresh = (): ListState => ({
  view: "mine",
  q: "",
  serial: "",
  type: "",
  status: "",
  sort: "urgent",
  page: 1,
  scroll: 0
});
let owner: number | null = null;
export const listState = reactive<ListState>(fresh());
const storageKey = () => `service-desk:list:${owner}`;

export function loadListState() {
  const uid = useUserStoreHook().uid;
  if (owner === uid) return;
  owner = uid;
  let saved: Partial<ListState> = {};
  try {
    saved = JSON.parse(sessionStorage.getItem(storageKey()) || "{}");
  } catch {
    saved = {};
  }
  Object.assign(listState, fresh(), saved);
  if (listState.view === "closed" || (listState.view !== "all" && listState.status === "VOIDED")) {
    listState.status = "";
  }
}

watch(listState, value => {
  if (owner !== null) sessionStorage.setItem(storageKey(), JSON.stringify(value));
});
