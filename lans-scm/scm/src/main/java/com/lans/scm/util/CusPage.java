package com.lans.scm.util;

import lombok.Data;

import java.util.List;

@Data
public class CusPage<T> {
    private int current;
    private  int pages;
    private List<T> records;
    private int size;
    private int total;
}
