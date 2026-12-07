package com.lans.scm.json;


import lombok.Data;

@Data
public class NoticeBean {
    private String title;
    private String content;
    private String url_xcx;
    private String url_pc;
    private String type;
    private int deptId;
    private int enterpriseId;
}
