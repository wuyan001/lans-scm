package com.lans.scm;

import org.springframework.scheduling.annotation.Async;

//原文: 142322198809173015
//编码: MTQyMzIyMTk4ODA5MTczMDE1    MTQyMzIyMTk4ODA5MTczMDE2
//还原: 142322198809173015
public class Test3 {

    @Async(value = "cachedExecutorService")
    public  void say(int type){
        System.out.println("say::"+Thread.currentThread().getName());

        if (type ==1){
            say1();
        }else{
            say2();;
        }
    }

    public  void say1(){
        System.out.println("say1::"+Thread.currentThread().getName());
    }
    public  void say2(){
        System.out.println("say2::"+Thread.currentThread().getName());
    }
}



