package com.lans.scm.common;

public class DeptType {
    /**
     * 1.企业下是门店与配送中心
     * 2.门店下是仓库
     * 3.配送中心下是仓库
     */

    /**
     * 总部
     */
    public final static int  QY = 0;
    /**
     * 档口
     */
    public final static int  DK = 1;
    /**
     * 门店
     */
    public final static int MD = 2;
    /**
     * 配送中心
     */
    public final static int PSZX = 3;
    /**
     * 仓库
     */
    public final static int CK = 4;


    /**
     * 采购中心
     */
    public final static int CGZX = 5;

    /**
     *  加工中心
     */
    public final static int ProcessingCenter = 6;

    /**
     *  加工车间
     */
    public final static int ProcessingWorkshop = 7;

    /**
     * 其他
     */
    public final static int  OTHER = 99;

}
