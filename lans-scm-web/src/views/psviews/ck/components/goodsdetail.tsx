import { onMounted, ref } from "vue";
import { useDetail } from "@/utils/routerskip";
import { http_get_array, http_post } from "@/api/system";
import { message } from "@/utils/message";

export function useGoodsDetail() {
  const { initToDetail, getParameter } = useDetail();
  const plainTime = getParameter.plainTime;
  const goodsId = getParameter.goodsId;
  initToDetail("params");
  const loading = ref(false);
  const bean = ref<any>({});
  const list_data = ref([]);
  const list_fj_user = ref([]);
  const selectNum = ref(0);
  const select_userId = ref();
  const ref_table = ref();
  const columns: TableColumnList = [
    {
      type: "selection",
      align: "left"
    },
    {
      type: "index",
      label: "序号"
    },
    {
      label: "门店名称",
      prop: "mdName",
      width: 200
    },
    {
      label: "订货量",
      prop: "orderCount",
      width: 200
    },
    {
      label: "门店联系人",
      prop: "mdLinkman",
      width: 200
    },
    {
      label: "门店联系电话",
      prop: "mdLinMobile",
      width: 200
    },
    {
      label: "分拣员",
      prop: "fjInfo.uname",
      width: 200,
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

  onMounted(() => {
    onSearch();
    getFenJianUser();
  });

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

  const getFenJianUser = async () => {
    const { data } = await http_get_array("/user/getUserForPszx");
    list_fj_user.value = data;
  };
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array("/psview/fenjian/getGoodsDetail", {
      plainTime: plainTime,
      goodsId: goodsId
    });
    list_data.value = data;
    bean.value = data[0];
    loading.value = false;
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
    list_data,
    bean,
    changeUsers,
    onSearch,
    columns,
    list_fj_user,
    handleSelectionChange,
    selectNum,
    select_userId,
    onSelectionCancel,
    ref_table
  };
}
