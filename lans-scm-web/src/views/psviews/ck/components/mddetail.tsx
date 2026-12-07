import { ref, onMounted } from "vue";
import { useDetail } from "@/utils/routerskip";
import { http_get, http_get_array, http_post } from "@/api/system";
import { DeptType } from "@/utils/Common";
import { message } from "@/utils/message";

export function useMdDetail() {
  const { getParameter, initToDetail } = useDetail();
  const orderId = getParameter.orderId;
  const select_userId = ref();
  initToDetail("params");
  const selectNum = ref(0);
  const loading = ref(false);
  const order = ref<any>({});
  const list_fj_user = ref([]);
  const ref_table = ref();
  onMounted(() => {
    onSearch();
    getFenJianUser();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get("/psview/fenjian/queryOrderById", { orderId });
    order.value = data;
    loading.value = false;
  };
  const getFenJianUser = async () => {
    const { data } = await http_get_array("/user/getUserForPszx");
    list_fj_user.value = data;
  };
  const columns: TableColumnList = [
    {
      type: "selection",
      align: "left"
    },
    {
      label: "序号",
      type: "index",
      width: 80,
      align: "center"
    },
    {
      label: "货品名称",
      prop: "goodsName"
    },

    {
      label: "规格",
      width: 120,
      prop: "goodsSpec"
    },
    {
      label: "订货单位",
      width: 120,
      prop: "unit"
    },
    {
      label: "称重单位",
      width: 120,
      prop: "unitWeight"
    },
    {
      label: "订货量",
      width: 120,
      prop: "orderCount"
    },
    {
      label: "分拣员",
      align: "left",
      cellRenderer: ({ row }) => (
        <div>
          <el-select size="small" v-model={row.fjInfo.uname} placeholder="请选择" onChange={val => changeFj(val, row)}>
            {list_fj_user.value.map(item => (
              <el-option label={item.nickname} value={item.nickname} key={item.id}></el-option>
            ))}
          </el-select>
        </div>
      )
    }
  ];

  const changeFj = async (nickname, row) => {
    let user = list_fj_user.value.find(item => item.nickname == nickname);
    row.fjInfo.uid = user.id;
    row.fjInfo.uname = user.nickname;
    row.fjInfo.plainTime = row.plainTime;
    //是否要进行提交
    const { data } = await http_post("/psview/fenjian/saveOrUpdate", row.fjInfo);
    row.fjInfo.id = data;
    message("保存成功", { type: "success" });
  };

  function onSelectionCancel() {
    selectNum.value = 0;
    // 用于多选表格，清空用户的选择
    ref_table.value.getTableRef().clearSelection();
  }

  const handleSelectionChange = val => {
    selectNum.value = val.length;
    // 重置表格高度
    ref_table.value.setAdaptive();
  };
  const changeUsers = uid => {
    let user = list_fj_user.value.find(item => item.id == uid);
    // 返回当前选中的行
    const selectRows = ref_table.value.getTableRef().getSelectionRows();
    //将分拣信息取出来---返回来
    let list = [];
    selectRows.forEach(row => {
      let fjInfo = row.fjInfo;
      fjInfo.uid = user.id;
      fjInfo.uname = user.nickname;
      fjInfo.plainTime = row.plainTime;
      list.push(fjInfo);
    });

    http_post("/psview/fenjian/saveOrUpdates", list).then(res => {
      if (res.code == 200) {
        message("保存成功", { type: "success" });
        onSearch();
      }
    });
  };

  return {
    loading,
    columns,
    changeUsers,
    select_userId,
    order,
    onSearch,
    selectNum,
    ref_table,
    onSelectionCancel,
    handleSelectionChange,
    list_fj_user
  };
}
