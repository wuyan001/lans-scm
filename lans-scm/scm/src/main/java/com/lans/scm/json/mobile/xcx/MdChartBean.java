package com.lans.scm.json.mobile.xcx;

import lombok.Data;

@Data
public class MdChartBean {
    private long mdId;
    private String MdName;
    private String actualAmount;//实收金额
    private String orderAmount;//订货金额
    private String dhCount;//订货次数
    private String pzCount;//订货品种数量
//    private int qhCount;//缺货次数
    private String jfRate;//交付率  实收金额/订货金额

}
