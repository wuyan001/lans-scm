package com.lans.scm.common;

public class OrderState {
    /**
     * 订单的初始状态--刚下的订单
     */
    public final static  int INIT = 1 ;

    /**
     * 表示已处理---转成下一个单据了
     * 生成验收单--生成电子秤单据了--门店下的原始单据才有这个状态
     */
    public final static  int WEIGHTDJ = 7 ;
    /**
     * 验收单使用
     * 电子秤回传了单据--门店的单据与生成的电子秤单据都有此状态
     */
    public final static  int WEIGHTBACKDJ = 8 ;

    /**
     * 电子秤验收单,对账结束
     */
//    public final static  int DZEDN = 9 ;

    /**
     * 订单关闭,结束
     */
    public final static  int END = 99 ;
}
