package com.lans.scm.json;

import lombok.Data;

import java.util.List;

@Data
public class OptionBatchBean {
    private boolean dailyXj;
    private int goodsSource;
    private List<Integer> list_suppliergoodsIds;
}
