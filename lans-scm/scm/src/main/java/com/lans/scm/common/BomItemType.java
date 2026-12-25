package com.lans.scm.common;

/**
 * BOM项属性(餐饮)：主料/辅料/调料/油气
 */
public class BomItemType {
    public static final int MAIN = 1;//主料
    public static final int SUB = 2;//辅料
    public static final int SEASONING = 3;//调料
    public static final int OIL = 4;//油气

    /**
     * 属性为空视为合法，非空必须是 1~4
     */
    public static boolean isValid(Integer type) {
        if (type == null) {
            return true;
        }
        return type == MAIN || type == SUB || type == SEASONING || type == OIL;
    }
}
