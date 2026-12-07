interface FormItemProps {
  id: number;
  name: string;
  wd: string;
  parentId: number;
}
interface FormProps {
  formInline: FormItemProps;
}

export type { FormItemProps, FormProps };
