package com.lans.scm.json;

import lombok.Data;

import java.util.List;

@Data
public class MenuRolePerm {
    private Integer id;

    private List<Integer> roles;

    private List<Integer> perms;
}
