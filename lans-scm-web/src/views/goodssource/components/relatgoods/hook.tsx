// import { useRouter } from "vue-router";
import { useDetail } from "@/utils/routerskip";
import { SupplierType } from "@/utils/Common";
import { message } from "@/utils/message";
export function useSupplierList() {
  //useRouter 的触发时机--什么时候可以获取到
  // const router = useRouter();
  const { toDetail } = useDetail();
  const onChangeTab_goods = (supplier: any) => {
    toDetail(
      { supplierId: supplier.id, supplierType: supplier.type, supplierName: supplier.supplierName },
      "query",
      "SupplierGoods",
      "/goodssource/cust/relatgoods/suppliergoods",
      supplier.supplierName + "/商品"
    );
  };
  const onChangeTab_shop = (supplier: any) => {
    if (supplier.type != SupplierType.NORMAL) {
      return message("关联门店为默认", { type: "warning" });
    }
    toDetail(
      { supplierId: supplier.id },
      "query",
      "SupplierShop",
      "/goodssource/cust/relatgoods/suppliershops",
      supplier.supplierName + "/门店"
    );
  };

  const columns: TableColumnList = [
    {
      label: "供应商名称",
      prop: "supplierName",
      showOverflowTooltip: true,
      align: "left",
      minWidth: 140
    },

    {
      label: "供货品类",
      prop: "relaGoodsCount",
      minWidth: 80,
      cellRenderer: ({ row }) => (
        <span class="hover:underline hover:cursor-pointer text-sky-500" onClick={() => onChangeTab_goods(row)}>
          {row.relaGoodsCount}
        </span>
      )
    },
    {
      label: "供货门店",
      prop: "relaShopCount",
      minWidth: 120,
      cellRenderer: ({ row }) => (
        <span class="hover:underline hover:cursor-pointer text-sky-500" onClick={() => onChangeTab_shop(row)}>
          {row.relaShopCount}
        </span>
      )
    },
    {
      label: "属性",
      prop: "tag",
      minWidth: 130,
      cellRenderer: ({ row, props }) => (
        <el-tag
          type={
            row.type == SupplierType.NORMAL
              ? "info"
              : row.type == SupplierType.PSZX
                ? "success"
                : row.type == SupplierType.ZB
                  ? "warning"
                  : "danger"
          }
          effect="dark">
          {row.type == SupplierType.NORMAL
            ? "普通供应商"
            : row.type == SupplierType.PSZX
              ? "配 送 中 心 "
              : row.type == SupplierType.ZB
                ? "总部供应商"
                : row.type == SupplierType.TEMP
                  ? "临时供应商"
                  : "未知供应商"}
        </el-tag>
      )
    },
    {
      label: "联系人",
      prop: "linkman",
      align: "left",
      minWidth: 140
    },
    {
      label: "电话",
      prop: "mobile",
      align: "left",
      minWidth: 140
    }
    // {
    //   label: "标签",
    //   prop: "detailAddress",
    //   showOverflowTooltip: true,
    //   align: "left",
    //   minWidth: 140,
    //   formatter: row => {
    //     return row.address + row.detailAddress;
    //   }
    // }
  ];

  return { columns };
}
