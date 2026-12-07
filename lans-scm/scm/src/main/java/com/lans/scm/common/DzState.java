package com.lans.scm.common;

import lombok.Data;

@Data
public class DzState {
    //默认
    public static final int NORMAL = 0;

   //同意---原始单价同意了--审核过了
   public static final int AGREEN = 1;

   //有异议--拒绝了
   public static final int REJECT = 2;

    //被动有异议--对方先提出的有异议
   public static final int REJECT_BD = 3;

   //双方都同意了--对账完成
   public static final int AGREEN_ALL = 4;






   public  static  final int DZUN = 1; //对账未开始
   public  static  final int DZING = 2;//对账中
   public  static  final int DZEND = 3;//对账结束
   public  static  final int DZCY = 4;//有差异






  //对账结束
  public static final int  END = 99;
}
