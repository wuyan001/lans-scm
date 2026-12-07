interface FormItemProps {
  //主键ID
  id: number;
  //角色名称
  name: string;
  //角色标签
  tag: string;
  //创建者
  createBy: string;
  //更新者
  updateBy: string;
  //角色描述
  remark: string;
  //是否可编辑
  editable: boolean;
  cateId: number;
  deptTypes_int: number[];
}

interface FormProps {
  formInline: FormItemProps;
}

interface RolePerm {
  //角色ID
  id: number;
  //角色
  role: string;
  //权限ID数组
  perms: Array<any>;
}

interface FormRolePermProps {
  formInline: RolePerm;
}

export type { FormItemProps, FormProps, RolePerm, FormRolePermProps };
