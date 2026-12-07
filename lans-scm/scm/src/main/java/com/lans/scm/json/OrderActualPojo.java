package com.lans.scm.json;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderActualPojo {
    private BigDecimal actualCount;
    private  BigDecimal orderCount;
    private  BigDecimal actualMoney;
    private  BigDecimal orderMoney;
}
