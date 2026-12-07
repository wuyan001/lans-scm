package com.lans.scm.json.mobile;


import com.lans.scm.bean.Permission;
import com.lans.scm.bean.Role;
import lombok.Data;

import java.util.List;

@Data
public class UserInfoBean {
    private int uid;
    private long mdId;
    private int supplierId;//这个是用户，但他同时关联着供应商
    private long deptId;
    private String userName; //账号
    private String password;
    private String deptName;
    private boolean isAdmin;//用来表示是总部还是门店
    private String fullDeptName;//所属部门的全称(含上级部门名称)
    private  String mdName;//门店名称
    private String nickname;//昵称
    private int enterpriseId;//企业Id
    private String mobile;
    private List<String> list_permTags;//权限
    private List<String> list_roleTags;//角色
    private int roleType;
    private int supplierType;//供应商类型
    private Object data;

}
