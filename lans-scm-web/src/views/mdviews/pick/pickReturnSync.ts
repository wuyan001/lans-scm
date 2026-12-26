/** 领料退料同步标记：退料页提交成功后标记订单，详单页 onActivated 时据此刷新退料量 */
const updated = new Set<number>();

/** 标记某领料单发生过退料 */
export function markPickReturnUpdated(orderId: number) {
  if (Number.isNaN(orderId)) return;
  updated.add(orderId);
}

/** 是否发生过退料（读取后清除标记） */
export function consumePickReturnUpdated(orderId: number) {
  if (!updated.has(orderId)) return false;
  updated.delete(orderId);
  return true;
}
