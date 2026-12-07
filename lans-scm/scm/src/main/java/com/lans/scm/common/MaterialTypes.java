package com.lans.scm.common;

import cn.hutool.core.util.StrUtil;

import java.util.Arrays;
import java.util.List;

public class MaterialTypes {
    //自加工
    public static final int PROCESSSELF = 1;
    //外加工
    public static final int PROCESSOUT = 2;
    //销售
    public static final int SALE = 3;
    //采购
    public static final int PURCHASE = 4;
    //销售时的附带品
    public static final int SALE_ATTACH = 5;
    //分割品
    public static final int CUTPRODUCT = 6;


    public static String getSaleMaterialTypes(String materialType) {
        if (StrUtil.isEmptyIfStr(materialType)) {
            return "未知";
        }
        //设置单据属性
        if (materialType.contains(MaterialTypes.PURCHASE + "")
                && (materialType.contains(MaterialTypes.PROCESSSELF + "")
                || materialType.contains(MaterialTypes.PROCESSOUT + ""))) {
            return "采购/制造";
        } else if (materialType.contains(MaterialTypes.PURCHASE + "")) {
            return "采购";
        } else if (materialType.contains(MaterialTypes.PROCESSSELF + "")
                || materialType.contains(MaterialTypes.PROCESSOUT + "")) {
            return "制造";
        } else {
            return "其他";
        }
    }
    public static String getGoodsMaterialTypes(String materialType) {
        if (StrUtil.isEmptyIfStr(materialType)) {
            return "";
        }else{
            List<Integer> list = Arrays.stream(materialType.split(",")).map(Integer::valueOf).toList();
            List<String> list_str = list.stream().map(type -> {
                switch (type) {
                    case PROCESSSELF:
                        return "自加工";
                    case PROCESSOUT:
                        return "外加工";
                    case CUTPRODUCT:
                        return "分割品";
                    case SALE:
                        return "销售";
                    case PURCHASE:
                        return "采购";
                    case SALE_ATTACH:
                        return "配件";
                    default:
                        return "";
                }
            }).toList();
            return String.join(",", list_str);
        }

    }

    public  static  boolean isPurchase(String materialTypes){
        if (!StrUtil.isEmptyIfStr(materialTypes) ){
            if (materialTypes.contains(MaterialTypes.PURCHASE + "")){
                return  true;
            }
        }
        return  false;
    }
    public  static  boolean isProcess(String materialTypes){
        if (!StrUtil.isEmptyIfStr(materialTypes) ){
            if (materialTypes.contains(MaterialTypes.PROCESSSELF + "") || materialTypes.contains(MaterialTypes.PROCESSOUT + "")){
                return  true;
            }
        }
        return  false;
    }
}
