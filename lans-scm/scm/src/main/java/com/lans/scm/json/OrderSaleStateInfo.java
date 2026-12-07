package com.lans.scm.json;

import com.lans.scm.common.ProcessState;
import lombok.Data;

@Data
public class OrderSaleStateInfo {
    private int processState = ProcessState.NOT;//生产状态---单据的

    private   String allOrderStates;
}
