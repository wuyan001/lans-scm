// 验证手机的规则
export const checkMobile = (rule, value, callback) => {
  if (!value || value.length == 0) return callback();
  // 手机号正则表达式
  // const regMobile =
  //   /^(0|86|17951)?(13[0-9]|15[012356789]|166|17[3678]|18[0-9]|14[57])[0-9]{8}$/;

  const regMobile = /^(0|86|17951)?(13[0-9]|14[57]|15[012356789]|166|17[3678]|18[0-9]|19[012356789])[0-9]{8}$/;

  if (regMobile.test(value)) {
    // 合法的手机号
    return callback();
  }
  callback(new Error("请输入合法的手机号"));
};

// 验证固话的规则
export const checkTelephone = (rule, value, callback) => {
  if (!value) return callback();
  // 手机号正则表达式
  const regMobile = /(^\d{4}-?\d{7}$)/;
  if (regMobile.test(value)) {
    // 合法的手机号
    return callback();
  }
  callback(new Error("请输入合法的固话号码"));
};

// 验证邮箱的规则
export const checkEmail = (rule, value, callback) => {
  // 邮箱正则表达式
  const regEmail = /^\w+([-+.]\w+)*@\w+([-.]\w+)*\.\w+([-.]\w+)*$/;
  if (regEmail.test(value)) {
    // True 合法的邮箱
    return callback();
  }
  callback(new Error("请输入合法的邮箱"));
};
