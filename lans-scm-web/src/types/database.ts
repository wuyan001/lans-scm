interface DeptInterface {
  id?: number;
  deptName?: string;
  manager?: string;
  phone?: string;
  type?: number;
  account?: string;
  password?: string;
}

interface OrderInterface {
  id: number;
  mdId: number;
  createTime: string;
  code: string;
  money: number;
  count: string;
  plainTime: string;
  linkman: string;
  supplierName: string;
  ps: string;
  supplierId: number;
  state: number;
  likmanmobile: string;
  updateTime: string;
  updateBy: string;
  shipped: boolean;
  deptName: string;
  orderChukuId: number;
  createBy: string;
  type: number;
  uid: number;
  ysTime: string;
  dzTime: string;
  yhSum: string;
  sum: string;
  inbound: boolean;
  actualSum: string;
  dzSum: string;
  mdName: string;
  djTitle: string;
  enterpriseId: number;
  address: string;
  list_items: OrderItemType[];
}
interface OrderItemType {
  id: number;
  image64: string;
  goodsName: string;
  goodsSpec: string;
  unit: string;
  sum: string;
  inventoryName: string;
  storeCount: string;
  tempStoreCount: string;
  orderCount: number;
  ratio: number;
  actualCount: number;
  psCount: number;
  goodsPrice: number;
  mdId: number;
  plainTime: string;
  actualPrice: number;
  priceEditing: boolean;
  goodsNameEditing: boolean;
  goodsPriceEditing: boolean;
  goodsId: number;
  state: number;
  orderType: number;
  enterpriseId: number;
  supplierId: number;
  supplierId2: number;
  orderCountEditing: boolean;
  inventoryItems: any;
  inventoryId: number;
}

interface OrdersPick {
  id: number;
  code: string;
  count: string;
  createTime: string;
  createBy: string;
  updateTime: string;
  uid: number;
  deptId: number;
  mdId: number;
  deptName: string;
  ps: string;
  state: number;
  orderChukuId: number;
  enterpriseId: number;
  mdName: string;
  address: string;
  list_items: OrderItemPick[];
}

interface OrderItemPick {
  id: number;
  orderId: number;
  goodsId: number;
  goodsName: string;
  goodsSpec: string;
  goodsCode: string;
  unit: string;
  orderCount: string;
  actualCount: string;
  returnCount: string;
  canReturnCount?: string;
  mdId: number;
  enterpriseId: number;
  updateTime: string;
  inventoryItems: any;
  storeCount: string;
  image64?: string;
}

interface OrderItemPickReturn {
  id: number;
  orderId: number;
  orderItemId: number;
  goodsId: number;
  goodsName: string;
  goodsSpec: string;
  goodsCode: string;
  unit: string;
  count: string;
  ps: string;
  mdId: number;
  enterpriseId: number;
  createTime: string;
  createBy: string;
}

interface SupplierBean {
  id: number;
  supplierName: string;
  type: number;
}

interface XyOrder {
  id: number;
  updateBy: string;
  createTime: string;
  publicTime: string;
  allQuote: boolean;
  sealQuote: boolean;
  orderBid: boolean;
  quoteStartTime: string;
  quoteEndTime: string;
  rangTime: string | string[];
  loseTime: string;
  pushdownTime: string;
  count: string;
  code: string;
  ps: string;
  state2: string;
  // publishType:number;
  uid: number;
  pid: number;
  enterpriseId: number;
  title: string;
  editable: boolean;
  list_items: XyItem[];
}
interface XyItem {
  id: number;
  goodsId: number;
  goodsName: string;
  goodsSpec: string;
  goodsUnit: string;
  orderCount: number;
  orderId: number;
  supplierId: number;
  supplierName: string;
  goodsPrice: number;
  ps: string;
  cgId: number;
  supplierIds: string;
  cgUserName: string;
  supplierNames: string;
}
interface UserBean {
  id: number;
  username: string;
  password: string;
  nickname: string;
  mobile: string;
  dept: any;
  deptId: number;
  deptType: number;
}

interface CgTemplate {
  id: number;
  name: string;
  cgName: string;
  updateTime: string;
  cgId: number;
  ps: string;
}

export type {
  DeptInterface,
  OrderInterface,
  OrderItemType,
  OrdersPick,
  OrderItemPick,
  OrderItemPickReturn,
  SupplierBean,
  UserBean,
  CgTemplate,
  XyOrder,
  XyItem
};
