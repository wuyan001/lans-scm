package com.lans.scm.common;

import org.springframework.scheduling.support.SimpleTriggerContext;

public class TaskStatus {
    public static final int notstart = 0; //未开始
    public static final int processing = 1;//生产中
    public static final int pause = 2;//已挂起-------下班,挂起,提交生产--之后都是暂停状态
    public static final int finish = 3;//已完成
//    public static final int xiaban = 4;//下班
//    public static final int notPushDown = 99;//未下推-----task中pushdowntime为null


    public static String getTaskStatusName(int status) {
        switch (status) {
            case 0:
                return "未开始";
            case 1:
                return "生产中";
            case 2:
                return "暂停";
            case 3:
                return "已完成";
//            case 4:
//                return "下班";
            default:
                return "未知";
        }
    }
}
