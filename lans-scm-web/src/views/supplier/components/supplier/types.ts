interface SupplierItemFormProps {
  id: number;
  supplierName: string;
  code: string;
  address: string;
  detailAddress: string;
  list_shop_ids: number[];
  linkman: string;
  mobile: string;
  status: number;
  supplierTypeId: number;
  type: number;
  ps: string;
  account: string;
  password: string;
}

interface SupplierFormProps {
  formInline: SupplierItemFormProps;
}

export type { SupplierFormProps, SupplierItemFormProps };
