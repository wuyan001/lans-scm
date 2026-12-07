package com.lans.scm;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import lombok.Data;
import org.springframework.scheduling.annotation.Async;

import java.math.BigInteger;
import java.security.MessageDigest;

import java.security.NoSuchAlgorithmException;
import java.sql.Timestamp;
import java.util.*;
import java.util.function.Consumer;
//原文: 142322198809173015
//编码: MTQyMzIyMTk4ODA5MTczMDE1    MTQyMzIyMTk4ODA5MTczMDE2
//还原: 142322198809173015
public class Test {
    public static void main(String[] args) {
        System.out.println("say::"+Thread.currentThread().getName());

        Test3 test3 = new Test3();
        test3.say(1);
    }


}



