package com.lans.scm.common;

public class OrderItemState {
    /**
     * 详单的初始状态--刚下的订单
     */
    public final static  int INIT = 1 ;
    /**
     * 表示已处理---已转成下一个单据了
     * 生成验收单--生成电子秤单据了
     */
    public final static  int WEIGHTDJ = 5 ;

    /**
     *
     * 电子秤单据已回传
     */
    public final static  int WEIGHTBACKDJ = 6 ;


}
