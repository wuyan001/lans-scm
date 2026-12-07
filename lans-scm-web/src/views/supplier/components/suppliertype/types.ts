interface FormItemProps {
  id: number;
  name: string;
  //状态（1正常 0停用）
  status: number;
  parentId: number;
  ps: string;
  // path:string;
}

interface FormProps {
  formInline: FormItemProps;
}

export type { FormItemProps, FormProps };
