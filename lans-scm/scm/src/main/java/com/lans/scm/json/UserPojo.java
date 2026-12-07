package com.lans.scm.json;

import com.lans.scm.bean.Rolecate;
import com.lans.scm.bean.User;
import lombok.Data;

import java.util.List;

@Data
public class UserPojo {
    private List<User> list_user;
    private List<Rolecate> list_roleCate;
}
