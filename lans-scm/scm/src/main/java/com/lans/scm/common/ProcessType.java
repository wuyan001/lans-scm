package com.lans.scm.common;

//存货属性
public class ProcessType {

    //虚拟件----生产加工时使用--比如配件包--不参与生产,但他有用
    public static final int VIRTUAL = 1;
    //委外件----委托给第三方加工的部件
    public static final int THIRDPART = 2;
}
