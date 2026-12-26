export const OrderType = {
  ALL: -1,
  SG: 1,
  CG: 2,
  CGYS: 3,
  DZ: 4,
  RK: 5,
  PICK: 6
};
export const ReconcileItemState = {
  UNSTART: 0, //未开始
  AWAITOTHERSURE: 1, //待对方确认
  AWAITSELFSURE: 2, //待自己确认
  FINISHED: 3 //已对账
};
export const getReconcileState = (state: number): string => {
  switch (state) {
    case ReconcileItemState.UNSTART:
      return "未开始";
    case ReconcileItemState.AWAITOTHERSURE:
      return "待对方确认";
    case ReconcileItemState.AWAITSELFSURE:
      return "待己方确认";
    case ReconcileItemState.FINISHED:
      return "已对账";
    default:
      return "未知";
  }
};
export const ReconcileOrderState = {
  UNSTART: 0, //未开始 //只要供应商没有都点完同意，那么就是未开始
  DOING: 1, //对账中  //供应商都点了同意，但是nc还没全部签完字
  FINISHED: 2 //已对账  //供应商都点了同意，nc全部签完字
};
export const OrderState = {
  INIT: 1,
  /**
   * 生成验收单--生成电子秤单据了--门店下的原始单据才有这个状态
   */
  WEIGHTDJ: 7,
  /**
   * 电子秤回传了单据--门店的单据与生成的电子秤单据都有此状态
   */
  WEIGHTBACKDJ: 8
  /**
   * 电子秤验收单,对账结束
   */
  // DZEDN:9,
};
export const CustomerAttr = {
  ZHOGNDUAN: 1,
  QUDAO: 2,
  HEZUO: 3
};
export const OrderItemState = {
  INIT: 1,
  /**
   * 生成验收单--生成电子秤单据了--门店下的原始单据才有这个状态
   */
  WEIGHTDJ: 5,
  /**
   * 电子秤回传了单据--门店的单据与生成的电子秤单据都有此状态
   */
  WEIGHTBACKDJ: 6
};
export const DeptType = {
  QY: 0,
  DK: 1,
  MD: 2,
  PSZX: 3,
  CK: 4,
  CGZX: 5,
  ProcessingCenter: 6,
  ProcessingWorkshop: 7,
  OTHER: 99
};

export const goodsSource = {
  DIRECT: 1,
  FORWARD: 2
};

export const goodsUnitTypes = {
  BASE: 1,
  SECOND: 3
};

export const SupplierType = {
  NORMAL: 1,
  PSZX: 2,
  ZB: 3,
  TEMP: 99
};

/** 企业所属行业，与后端 com.lans.scm.common.EnterpriseType 保持一致 */
export const EnterpriseType = {
  CANYIN: 1, //餐饮业
  ZHIZAO: 2 //制造业
};
export const list_enterprise_types = [
  {
    label: "餐饮业",
    value: EnterpriseType.CANYIN
  },
  {
    label: "制造业",
    value: EnterpriseType.ZHIZAO
  }
];
export const getEnterpriseType = (type: number) => {
  if (type == EnterpriseType.CANYIN) {
    return "餐饮业";
  } else if (type == EnterpriseType.ZHIZAO) {
    return "制造业";
  }
  return "-";
};

/** BOM项属性(餐饮)，与后端 com.lans.scm.common.BomItemType 保持一致 */
export const BomItemType = {
  MAIN: 1, //主料
  SUB: 2, //辅料
  SEASONING: 3, //调料
  OIL: 4 //油气
};
export const list_bom_item_types = [
  {
    label: "主料",
    value: BomItemType.MAIN
  },
  {
    label: "辅料",
    value: BomItemType.SUB
  },
  {
    label: "调料",
    value: BomItemType.SEASONING
  },
  {
    label: "油气",
    value: BomItemType.OIL
  }
];
export const getBomItemType = (type: number) => {
  if (type == BomItemType.MAIN) {
    return "主料";
  } else if (type == BomItemType.SUB) {
    return "辅料";
  } else if (type == BomItemType.SEASONING) {
    return "调料";
  } else if (type == BomItemType.OIL) {
    return "油气";
  }
  return "-";
};

export const MaterilialTypes = {
  PROCESSSELF: 1,
  PROCESSOUT: 2,
  SALE: 3,
  PURCHASE: 4,
  SALE_ATTACH: 5,
  CUTPRODUCT: 6
};
export const InventoryFlowType = {
  YSRK: 1,
  PICK: 2,
  PD: 3,
  TUIHUO: 4,
  DayilCareChuku: 5,
  SALECHUKU: 6,
  PURCHASERUKU: 7,
  SCLLCK: 8,
  SCRk: 9,
  SALETUIHUO: 10,
  LENDCHUKU: 11,
  LENDRUKU: 12,
  EXCHANGEIN: 13,
  EXCHANGEOUT: 14,
  PICKRETURN: 15
};
export const getInventoryFlowType = (type: number) => {
  if (type == InventoryFlowType.YSRK) {
    return "验收入库";
  } else if (type == InventoryFlowType.PICK) {
    return "领料出库";
  } else if (type == InventoryFlowType.PD) {
    return "盘点";
  } else if (type == InventoryFlowType.TUIHUO) {
    return "退货";
  } else if (type == InventoryFlowType.DayilCareChuku) {
    return "日配的自动出库";
  } else if (type == InventoryFlowType.SALECHUKU) {
    return "销售出库";
  } else if (type == InventoryFlowType.PURCHASERUKU) {
    return "采购入库";
  } else if (type == InventoryFlowType.SCLLCK) {
    return "生产领料出库";
  } else if (type == InventoryFlowType.SCRk) {
    return "生产入库";
  } else if (type == InventoryFlowType.SALETUIHUO) {
    return "销售退货";
  } else if (type == InventoryFlowType.LENDCHUKU) {
    return "借出出库";
  } else if (type == InventoryFlowType.LENDRUKU) {
    return "借出归还入库";
  } else if (type == InventoryFlowType.EXCHANGEIN) {
    return "换货退回入库";
  } else if (type == InventoryFlowType.EXCHANGEOUT) {
    return "换货出库";
  } else if (type == InventoryFlowType.PICKRETURN) {
    return "领料退料入库";
  } else {
    return "未知";
  }
};

export const getSaleMaterialTypes = (materialTypes: string) => {
  if (materialTypes == null || materialTypes.length == 0) {
    return "未知";
  }
  if (
    (materialTypes.includes(MaterilialTypes.PURCHASE.toString()) &&
      materialTypes.includes(MaterilialTypes.PROCESSSELF.toString())) ||
    (materialTypes.includes(MaterilialTypes.PURCHASE.toString()) &&
      materialTypes.includes(MaterilialTypes.PROCESSOUT.toString()))
  ) {
    return "采购/制造";
  } else if (materialTypes.includes(MaterilialTypes.PURCHASE.toString())) {
    return "采购";
  } else if (
    materialTypes.includes(MaterilialTypes.PROCESSSELF.toString()) ||
    materialTypes.includes(MaterilialTypes.PROCESSOUT.toString())
  ) {
    return "制造";
  } else {
    return "其他";
  }
};

export const OrderExecuteState = {
  NOT: 0,
  executing: 1,
  executed: 2
};

export const list_material_types = [
  {
    label: "自加工",
    value: MaterilialTypes.PROCESSSELF
  },
  {
    label: "外加工",
    value: MaterilialTypes.PROCESSOUT
  },
  {
    label: "分割品",
    value: MaterilialTypes.CUTPRODUCT
  },
  {
    label: "销售",
    value: MaterilialTypes.SALE
  },
  {
    label: "采购",
    value: MaterilialTypes.PURCHASE
  },
  {
    label: "配件",
    value: MaterilialTypes.SALE_ATTACH
  }
];

export const SaleTypes = {
  CCP: 1,
  ATTACH: 2,
  BCP: 3,
  GIFT: 4,
  OTHER: 5
};
export const list_sale_types = [
  {
    label: "产成品",
    value: SaleTypes.CCP
  },
  {
    label: "配件",
    value: SaleTypes.ATTACH
  },
  {
    label: "半成品",
    value: SaleTypes.BCP
  },
  {
    label: "赠品",
    value: SaleTypes.GIFT
  },
  {
    label: "其他",
    value: SaleTypes.OTHER
  }
];
export const getSaleType = (type: number) => {
  if (type == SaleTypes.CCP) {
    return "产成品";
  } else if (type == SaleTypes.ATTACH) {
    return "配件";
  } else if (type == SaleTypes.BCP) {
    return "半成品";
  } else if (type == SaleTypes.GIFT) {
    return "赠品";
  } else if (type == SaleTypes.OTHER) {
    return "其他";
  }
};

export function getType(type: number, _state: number = null) {
  if (type == OrderType.SG) {
    return "档口订货单";
  } else if (type == OrderType.CG) {
    return "采购订单";
  } else if (type == OrderType.CGYS) {
    return "验收单";
  }
}
export const UrgentLevel = {
  normal: 0, //普通
  urgent: 1, //加急
  highurgent: 2 //特急
};
export function getUrgentLevelStr(urgentLevel: number) {
  if (urgentLevel == UrgentLevel.normal) {
    return "普通";
  } else if (urgentLevel == UrgentLevel.urgent) {
    return "加急";
  } else if (urgentLevel == UrgentLevel.highurgent) {
    return "特急";
  }
}
export const TaskStatus = {
  notstart: 0, //未开始
  processing: 1, //生产中
  pause: 2, //已挂起
  finish: 3 //已完成
  // notPushDown: 99 //未下推
};
export function getTaskStatus(status: number) {
  // if (status == TaskStatus.notPushDown) {
  //   return "未下推";
  // } else

  if (status == TaskStatus.notstart) {
    return "未开始";
  } else if (status == TaskStatus.processing) {
    return "生产中";
  } else if (status == TaskStatus.pause) {
    return "暂停";
  } else if (status == TaskStatus.finish) {
    return "已完成";
  }
}

export function getCurrentDateTime() {
  const now = new Date();
  const year = now.getFullYear();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0"); // 确保是两位数
  const hours = String(now.getHours()).padStart(2, "0"); // 确保是两位数，24小时制
  const minutes = String(now.getMinutes()).padStart(2, "0"); // 确保是两位数
  const seconds = String(now.getSeconds()).padStart(2, "0"); // 确保是两位数
  const formattedDateTime = `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`;
  return formattedDateTime;
}
