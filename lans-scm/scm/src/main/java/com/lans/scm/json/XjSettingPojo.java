package com.lans.scm.json;

import com.lans.scm.bean.User;
import lombok.Data;

import java.util.List;

@Data
public class XjSettingPojo {
    private int mdId;
    private String mdName;
    private List<Integer> list_uid_sp;
    private List<Integer> list_uid_add;
    private List<Integer> list_uid_ck;
    private boolean mfbj;
    private int type;//1:审批者  2:管理者  3:观察者
    private List<User> list_md_users;


    public final static  int  type_sp = 1;
    public final static  int type_add = 2;
    public final static  int  type_ck = 3;
}
