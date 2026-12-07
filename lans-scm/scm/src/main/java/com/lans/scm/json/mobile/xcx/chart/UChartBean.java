package com.lans.scm.json.mobile.xcx.chart;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class UChartBean {
    private List<String> categories = new ArrayList<>();
    private List<SerailBean> series = new ArrayList<>();



}
