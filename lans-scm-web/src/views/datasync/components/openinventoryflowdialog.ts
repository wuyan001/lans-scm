import { h } from "vue";
import { addDialog } from "@/components/ReDialog";
import InventoryFlowDialog from "./inventoryflowdialog.vue";

/** 打开库存流水弹窗 */
export function openInventoryFlowDialog(inventoryItemId: number) {
  addDialog({
    title: "流水",
    width: "60%",
    draggable: true,
    fullscreenIcon: true,
    hideFooter: true,
    props: { inventoryItemId },
    contentRenderer: () => h(InventoryFlowDialog)
  });
}
