package com.lans.scm.util;

import cn.hutool.core.util.StrUtil;

import java.util.ArrayList;
import java.util.List;

public class AddressUtils {
//    public static String getAddressSplit(String address){
    public static List<String> getAddressSplit(String address){
//        String address = "云南省红河哈尼族彝族自治州红河县车古乡车古村委会小车古村一组";
//        String address = "山西省吕梁市文水县下曲镇是有村127号";
//        String address2 = "山西省太原市万柏林区小王村168号";
//        String address3 = "广西壮族自治区玉林市幅面区嘻嘻嘻村123号";
//        String address4 = "香港特别行政区九龙城区111";
        if (StrUtil.isEmptyIfStr(address)){
            return null;
        }
        String regex = "(?<=(省|市|区|县|自治州))";
        String[] parts = address.split(regex);

        // 过滤空字符串并拼接
//        StringBuilder result = new StringBuilder();
//        for (String part : parts) {
//            if (part != null && !part.isEmpty()) {
//                if (!result.isEmpty()) {
//                    result.append(",");
//                }
//                result.append(part);
//            }
//        }
//        return result.toString();
        List<String> list =new ArrayList<>();
        for (String part : parts) {
            if (part != null && !part.isEmpty()) {
                list.add(part);
            }
        }
        return list;
    }
}























