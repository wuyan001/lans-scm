package com.lans.scm.json.mobile.xcx;

import com.lans.scm.bean.OrderItem;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class DayChartPojo<T> {
    private String orderSum;
    private String actualSum;
    private String pzCount;
    private String gysCount;
    private String qhCount;
    private String mdCount;
    private List<T> list = new ArrayList<>();
}
