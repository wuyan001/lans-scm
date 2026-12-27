package com.lans.scm.common;

/**
 * 借出单状态
 */
public class LendOrderState {
    //未归还
    public final static int NOT_RETURN = 0;
    //已归还(一次性全量归还)
    public final static int RETURNED = 1;

    public static String getState(int state) {
        if (state == RETURNED) {
            return "已归还";
        }
        return "未归还";
    }
}
