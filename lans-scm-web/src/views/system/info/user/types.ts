// 虽然字段很少 但是抽离出来 后续有扩展字段需求就很方便了

interface UserInfo {
  id: number;
  username: string;
  password: string;
  nickname: string;
  enabled: boolean;
  sex: number;
  mobile: string;
  // email: string;
  dept: any;
  deptId: number;
  type: number;
  inventoryId: number;
}

interface UserInline {
  formInline: UserInfo;
}

// type  FormProps2 = {[key in keyof FormItemProps]+?:FormItemProps[key]}

interface UserRolePerm {
  //用户ID
  id: number;
  //角色ID数组
  roles: Array<any>;
  username: string;
  nickname: string;
}

interface FormUserRolePermProps {
  formInline: UserRolePerm;
}

export type { UserInfo, UserInline, UserRolePerm, FormUserRolePermProps };
