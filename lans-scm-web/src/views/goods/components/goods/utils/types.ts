interface GoodsItemFormProps {
  id: number;
  name: string;
  code: string;
  goodsTypeId: number;
  goodsTypeName: string;
  updateTime: string;
  materialTypesArr: number[];
  saleType: number;
  materialTypes: string;
  updateBy: string;
  sn: boolean;
  order_num: number;
  workHour: number;
  list_supplier_ids: number[];
  list_mdSupplier_ids: number[];
  list_zbSupplier_ids: number[];
  expiration: number;
  taxrate: string;
  pi: string;
  barCode: string;
  sm: string;
  spec: string;
  // spuId: number;
  // price: number;
  status: number;
  list_units: GoodsUnit[] | null;
  unit_base_id: number;
  unit_order_id: number;
  // unit_weight_id: number;
  daycare: boolean;
  listSaleAttachGoods: object[];
  spuProduct: boolean;
  pid: number;
  list_skus: object[];
}
interface GoodsUnit {
  unitId: number;
  currUnitName: string;
  ratio: number;
  type: number;
}
interface GoodsFormProps {
  formInline: GoodsItemFormProps;
}

export type { GoodsItemFormProps, GoodsFormProps };
