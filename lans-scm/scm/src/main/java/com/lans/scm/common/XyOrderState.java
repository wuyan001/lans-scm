package com.lans.scm.common;

public class XyOrderState {
    public final static  int INIT = 1 ;//未发布
    public final static  int QUOTERECEIVED = 2 ; //报价中
    public final static  int QUOTEEND = 3 ;//报价截止----评标
    public final static  int  PUBLISHED= 4 ;//已公布-----授标
}
