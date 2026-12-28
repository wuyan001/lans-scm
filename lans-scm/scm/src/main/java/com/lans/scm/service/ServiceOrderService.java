package com.lans.scm.service;

import com.lans.scm.servicedesk.dto.*;

/**
 * 工单流转。每个方法是一个事务:更新工单并写处理记录,返回工单 id
 */
public interface ServiceOrderService {
    long create(OrderForm form);

    /**
     * @return false 表示没有任何改动,什么都没写
     */
    boolean updateInfo(OrderForm form);

    long assign(AssignRequest request);

    long process(ProcessRequest request);

    long changeMeasure(MeasureRequest request);

    long ship(ShipRequest request);

    long returnNode(ReturnNodeRequest request);

    long newRound(RoundRequest request);

    long voidRound(RoundRequest request);

    long finish(NoteRequest request);

    long reopen(NoteRequest request);

    long saveSummary(SummaryRequest request);

    long close(SummaryRequest request);

    long correct(CorrectRequest request);

    long voidOrder(NoteRequest request);
}
