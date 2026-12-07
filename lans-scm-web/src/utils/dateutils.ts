export function getStartAndEndOfWeek() {
  const today = new Date();
  const dayOfWeek = today.getDay(); // 获取今天是周几，0 表示周日，1 表示周一，依此类推

  // 计算本周的起始日期（周一）
  let startOfWeek = new Date(today);
  startOfWeek.setDate(today.getDate() - dayOfWeek + (dayOfWeek === 0 ? -6 : 1)); // 如果今天是周日，需要减去 6 天，否则减去 dayOfWeek - 1 天

  // 计算本周的截止日期（周日）
  let endOfWeek = new Date(startOfWeek);
  endOfWeek.setDate(startOfWeek.getDate() + 6);

  // 格式化日期为字符串（可选）
  const startOfWeekString = startOfWeek.toISOString().split("T")[0];
  const endOfWeekString = endOfWeek.toISOString().split("T")[0];

  return {
    startOfWeek: startOfWeekString,
    endOfWeek: endOfWeekString
  };
}
