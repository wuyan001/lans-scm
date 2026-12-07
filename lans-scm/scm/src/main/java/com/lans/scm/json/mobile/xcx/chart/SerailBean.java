package com.lans.scm.json.mobile.xcx.chart;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class SerailBean {
    private  String name;
    private List<String> data = new ArrayList<>();
}
