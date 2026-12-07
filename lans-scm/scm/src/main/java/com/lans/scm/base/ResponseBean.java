package com.lans.scm.base;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

@Data
public class ResponseBean<T> {
     private  String code;
     private boolean result;
     private T data;
     private  String msg;
     private int total;



}
