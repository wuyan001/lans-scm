package com.lans.scm.common;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum GoodsUnitType {
    //1:标准单位(财务单位--也即:最小单位) 3:订货单位  4:称重单位
    BASE(1), SECOND(3),WEIGHT(4);
    private int type;
}
