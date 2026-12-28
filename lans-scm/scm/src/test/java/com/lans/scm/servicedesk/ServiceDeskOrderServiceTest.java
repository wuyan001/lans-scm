package com.lans.scm.servicedesk;

import com.lans.scm.bean.*;
import com.lans.scm.mapper.*;
import com.lans.scm.service.impl.ServiceOrderServiceImpl;
import com.lans.scm.service.impl.ServiceOrderTransitions;
import com.lans.scm.service.impl.ServiceSerialLookup;
import com.lans.scm.servicedesk.dto.AssignRequest;
import com.lans.scm.servicedesk.dto.CorrectRequest;
import com.lans.scm.servicedesk.dto.NoteRequest;
import com.lans.scm.servicedesk.dto.MeasureRequest;
import com.lans.scm.servicedesk.dto.OrderForm;
import com.lans.scm.servicedesk.dto.ReturnNodeRequest;
import com.lans.scm.servicedesk.dto.ShipRequest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ServiceDeskOrderServiceTest {
    private static final ServiceActor ACTOR = new ServiceActor(1001, "王主管", 9001, true);

    private ServicePermissionGuard guard;
    private ServiceOrderTransitions transitions;
    private ServiceSerialLookup serialLookup;
    private ServiceOrderMapper orderMapper;
    private ServiceRecordMapper recordMapper;
    private ServiceDictMapper dictMapper;
    private CustomerMapper customerMapper;
    private UserMapper userMapper;
    private ServiceOrderDocMapper docMapper;
    private ServiceOrderServiceImpl service;

    @BeforeAll
    static void initTableInfo() {
        ServiceDeskTestSupport.initTableInfo();
    }

    @BeforeEach
    void setUp() {
        guard = mock(ServicePermissionGuard.class);
        transitions = mock(ServiceOrderTransitions.class);
        serialLookup = mock(ServiceSerialLookup.class);
        orderMapper = mock(ServiceOrderMapper.class);
        recordMapper = mock(ServiceRecordMapper.class);
        dictMapper = mock(ServiceDictMapper.class);
        customerMapper = mock(CustomerMapper.class);
        userMapper = mock(UserMapper.class);
        docMapper = mock(ServiceOrderDocMapper.class);

        service = new ServiceOrderServiceImpl();
        ReflectionTestUtils.setField(service, "guard", guard);
        ReflectionTestUtils.setField(service, "transitions", transitions);
        ReflectionTestUtils.setField(service, "serialLookup", serialLookup);
        ReflectionTestUtils.setField(service, "orderMapper", orderMapper);
        ReflectionTestUtils.setField(service, "recordMapper", recordMapper);
        ReflectionTestUtils.setField(service, "dictMapper", dictMapper);
        ReflectionTestUtils.setField(service, "customerMapper", customerMapper);
        ReflectionTestUtils.setField(service, "userMapper", userMapper);
        ReflectionTestUtils.setField(service, "docMapper", docMapper);

        when(guard.require(ServiceMenu.ORDER)).thenReturn(ACTOR);
    }

    private static ServiceOrder order(long id, int assigneeId, Long measureId) {
        ServiceOrder order = new ServiceOrder();
        order.setId(id);
        order.setEnterpriseId(9001);
        order.setStatus(ServiceOrderStatus.PROCESSING);
        order.setAssigneeId(assigneeId);
        order.setAssigneeName("原责任人");
        order.setMeasureId(measureId);
        order.setMeasureName("原对策");
        return order;
    }

    private static ServiceOrder copy(ServiceOrder before) {
        ServiceOrder after = new ServiceOrder();
        BeanUtils.copyProperties(before, after);
        return after;
    }

    private static User activeUser(int id, int enterpriseId) {
        User user = new User();
        user.setId(id);
        user.setNickname("陈芳");
        user.setUsername("chenfang");
        user.setEnterpriseId(enterpriseId);
        user.setDeleteStatus(0);
        ReflectionTestUtils.setField(user, "enabled", true);
        return user;
    }

    private static ServiceDict measure(long id, boolean needShip, boolean needReturn) {
        ServiceDict dict = new ServiceDict();
        dict.setId(id);
        dict.setName("对策" + id);
        dict.setType(ServiceDictType.MEASURE);
        dict.setEnabled(true);
        dict.setNeedShip(needShip);
        dict.setNeedReturn(needReturn);
        return dict;
    }

    private void arrangeAssign(ServiceOrder before, AssignRequest request) {
        when(transitions.begin(eq(ServiceAction.ASSIGN), eq(request), eq(ACTOR), isNull()))
                .thenReturn(new ServiceOrderTransitions.Transition(ServiceAction.ASSIGN, ACTOR, before, copy(before)));
    }

    private void arrangeMeasure(ServiceOrder before, MeasureRequest request, ServiceDict measure) {
        when(transitions.begin(eq(ServiceAction.CHANGE_MEASURE), eq(request), eq(ACTOR), isNull()))
                .thenReturn(new ServiceOrderTransitions.Transition(ServiceAction.CHANGE_MEASURE, ACTOR, before, copy(before)));
        when(dictMapper.selectOne(any())).thenReturn(measure);
    }

    @Test
    void assignRejectsCurrentAssignee() {
        ServiceOrder before = order(1L, 1002, null);
        AssignRequest request = new AssignRequest(1L, 0, 1002, "再派一次");
        arrangeAssign(before, request);

        ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.assign(request));
        assertEquals("该工单当前已由该员工负责", ex.getMessage());
        verify(transitions, never()).commit(any());
        verify(userMapper, never()).selectById(any());
    }

    @Test
    void assignRejectsInactiveDeletedOrOtherTenantUser() {
        for (User bad : new User[]{null, activeUser(1002, 9002), inactive(activeUser(1002, 9001)),
                deleted(activeUser(1002, 9001))}) {
            ServiceOrder before = order(1L, 1001, null);
            AssignRequest request = new AssignRequest(1L, 0, 1002, "改派");
            arrangeAssign(before, request);
            when(userMapper.selectById(1002)).thenReturn(bad);

            ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.assign(request));
            assertEquals("请选择本企业在职的责任人", ex.getMessage());
            verify(transitions, never()).commit(any());
        }
        verify(guard, never()).userHasMenu(any(), any(), any());
    }

    private static User inactive(User user) {
        ReflectionTestUtils.setField(user, "enabled", false);
        return user;
    }

    private static User deleted(User user) {
        user.setDeleteStatus(1);
        return user;
    }

    @Test
    void assignRejectsUserWithoutServiceOrderMenuEvenIfRoleExists() {
        ServiceOrder before = order(1L, 1001, null);
        AssignRequest request = new AssignRequest(1L, 0, 1005, "改派给周婷");
        arrangeAssign(before, request);
        when(userMapper.selectById(1005)).thenReturn(activeUser(1005, 9001));
        when(guard.userHasMenu(1005, 9001, ServiceMenu.ORDER)).thenReturn(false);

        ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.assign(request));
        assertEquals("接手人没有服务工单权限", ex.getMessage());
        verify(guard).userHasMenu(1005, 9001, ServiceMenu.ORDER);
        verify(transitions, never()).commit(any());
    }

    @Test
    void assignAcceptsActiveUserWithServiceOrderMenu() {
        ServiceOrder before = order(1L, 1001, null);
        AssignRequest request = new AssignRequest(1L, 0, 1002, "请跟进");
        arrangeAssign(before, request);
        when(userMapper.selectById(1002)).thenReturn(activeUser(1002, 9001));
        when(guard.userHasMenu(1002, 9001, ServiceMenu.ORDER)).thenReturn(true);
        ServiceOrderTransitions.Transition transition =
                new ServiceOrderTransitions.Transition(ServiceAction.ASSIGN, ACTOR, before, copy(before));
        when(transitions.begin(eq(ServiceAction.ASSIGN), eq(request), eq(ACTOR), isNull())).thenReturn(transition);

        assertEquals(1L, service.assign(request));
        assertEquals(1002, transition.after().getAssigneeId());
        assertEquals("陈芳", transition.after().getAssigneeName());
        verify(transitions).commit(transition);
    }

    @Test
    void changeMeasureRejectsSameLogisticsMeasureWithRoundHint() {
        for (ServiceDict same : new ServiceDict[]{measure(5L, true, false), measure(5L, false, true),
                measure(5L, true, true)}) {
            ServiceOrder before = order(1L, 1001, 5L);
            MeasureRequest request = new MeasureRequest(1L, 0, 5L, null, "再选一次");
            arrangeMeasure(before, request, same);

            ServiceDomainException ex = assertThrows(ServiceDomainException.class,
                    () -> service.changeMeasure(request));
            assertEquals("当前已是该对策，如需再次办理请使用「再来一轮」", ex.getMessage());
            verify(transitions, never()).commit(any());
        }
    }

    @Test
    void changeMeasureRejectsSamePlainMeasure() {
        ServiceOrder before = order(1L, 1001, 5L);
        MeasureRequest request = new MeasureRequest(1L, 0, 5L, null, "再选一次");
        arrangeMeasure(before, request, measure(5L, false, false));

        ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.changeMeasure(request));
        assertEquals("当前已是该处理对策", ex.getMessage());
        verify(transitions, never()).commit(any());
    }

    @Test
    void changeMeasureStillAllowsSwitchingToAnotherMeasure() {
        ServiceOrder before = order(1L, 1001, 5L);
        MeasureRequest request = new MeasureRequest(1L, 0, 6L, null, null);
        arrangeMeasure(before, request, measure(6L, false, false));
        ServiceOrderTransitions.Transition transition =
                new ServiceOrderTransitions.Transition(ServiceAction.CHANGE_MEASURE, ACTOR, before, copy(before));
        when(transitions.begin(eq(ServiceAction.CHANGE_MEASURE), eq(request), eq(ACTOR), isNull())).thenReturn(transition);

        assertEquals(1L, service.changeMeasure(request));
        assertEquals(6L, transition.after().getMeasureId());
        verify(transitions).commit(transition);
    }

    private static OrderForm infoForm(long id, String serialCode, String goodsName) {
        return new OrderForm(id, 0, null, "客户", "张伟", "13957100001", serialCode, goodsName,
                ServiceType.REPAIR, "问题", null, null);
    }

    private static ServiceOrder infoOrder(long id, String serialCode, String goodsName, Long serialProductId) {
        ServiceOrder order = order(id, 1001, null);
        order.setVersion(0);
        order.setSerialCode(serialCode);
        order.setGoodsName(goodsName);
        order.setSerialProductId(serialProductId);
        order.setCustomerName("客户");
        order.setLinkman("张伟");
        order.setLinkphone("13957100001");
        order.setServiceType(ServiceType.REPAIR);
        order.setProblem("问题");
        return order;
    }

    private ServiceOrderTransitions.Transition arrangeUpdateInfo(ServiceOrder before, OrderForm request) {
        ServiceOrderTransitions.Transition transition = new ServiceOrderTransitions.Transition(
                ServiceAction.UPDATE_INFO, ACTOR, before, copy(before));
        when(transitions.begin(eq(ServiceAction.UPDATE_INFO), eq(request), eq(ACTOR), isNull())).thenReturn(transition);
        return transition;
    }

    @Test
    void updateInfoRelinksNullSerialProductWhenNormalizedSerialUnchanged() {
        ServiceOrder before = infoOrder(1L, "SN240888", "手填货品", null);
        OrderForm request = infoForm(1L, "sn 240888", "手填货品");
        ServiceOrderTransitions.Transition transition = arrangeUpdateInfo(before, request);
        TaskSerialProduct product = new TaskSerialProduct();
        product.setId(8102L);
        product.setGoodsName("TCS-150 工业台秤");
        when(serialLookup.findUnique("sn 240888", "SN240888", 9001)).thenReturn(product);

        assertTrue(service.updateInfo(request), "补上货品档案关联应算真实改动并持久化");
        assertEquals(8102L, transition.after().getSerialProductId());
        assertEquals("手填货品", transition.after().getGoodsName(), "已有货品名称不被覆盖");
        verify(transitions).commit(transition);
        verify(transitions).addRecord(eq(transition), anyString());
    }

    @Test
    void updateInfoFillsBlankGoodsNameWhenRelinkingNullSerialProduct() {
        ServiceOrder before = infoOrder(1L, "SN240888", null, null);
        OrderForm request = infoForm(1L, "sn 240888", "");
        ServiceOrderTransitions.Transition transition = arrangeUpdateInfo(before, request);
        TaskSerialProduct product = new TaskSerialProduct();
        product.setId(8102L);
        product.setGoodsName("TCS-150 工业台秤");
        when(serialLookup.findUnique("sn 240888", "SN240888", 9001)).thenReturn(product);

        assertTrue(service.updateInfo(request));
        assertEquals(8102L, transition.after().getSerialProductId());
        assertEquals("TCS-150 工业台秤", transition.after().getGoodsName());
        verify(transitions).commit(transition);
    }

    @Test
    void updateInfoKeepsExistingSerialProductWhenNormalizedSerialUnchanged() {
        ServiceOrder before = infoOrder(1L, "SN240888", "原货品", 8102L);
        OrderForm request = infoForm(1L, "sn 240888", "另一个货品");
        ServiceOrderTransitions.Transition transition = arrangeUpdateInfo(before, request);

        assertFalse(service.updateInfo(request));
        assertEquals(8102L, transition.after().getSerialProductId());
        assertEquals("原货品", transition.after().getGoodsName());
        verify(serialLookup, never()).findUnique(any(), any(), anyInt());
        verify(transitions, never()).commit(any());
    }

    private static OrderForm form(Integer customerId) {
        return createForm(customerId, "手填客户", null);
    }

    private static OrderForm createForm(Integer customerId, String customerName, AssignRequest assign) {
        return new OrderForm(null, null, customerId, customerName, null, null, null, null,
                ServiceType.REPAIR, "问题", null, assign);
    }

    @Test
    void createRejectsNonPositiveCustomerIdInsteadOfSilentlyFallingBackToManualName() {
        for (Integer bad : new Integer[]{0, -1, -500}) {
            ServiceDomainException ex = assertThrows(ServiceDomainException.class,
                    () -> service.create(form(bad)));
            assertEquals("客户不存在", ex.getMessage());
            verify(customerMapper, never()).selectOne(any());
            verify(orderMapper, never()).insert(any(ServiceOrder.class));
        }
    }

    @Test
    void createRejectsPositiveCustomerIdOutsideCurrentEnterprise() {
        when(customerMapper.selectOne(any())).thenReturn(null);
        ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.create(form(6001)));
        assertEquals("客户不存在", ex.getMessage());
        verify(orderMapper, never()).insert(any(ServiceOrder.class));
    }

    @Test
    void createStillResolvesValidArchiveCustomer() {
        Customer customer = new Customer();
        customer.setId(5001);
        customer.setName("杭州精衡仪器有限公司");
        when(customerMapper.selectOne(any())).thenReturn(customer);
        doAnswer(inv -> {
            inv.getArgument(0, ServiceOrder.class).setId(88L);
            return 1;
        }).when(orderMapper).insert(any(ServiceOrder.class));

        assertEquals(88L, service.create(form(5001)));
        verify(orderMapper).insert(argThat(o -> o.getCustomerId() != null && o.getCustomerId() == 5001
                && "杭州精衡仪器有限公司".equals(o.getCustomerName())));
    }

    private void stubCreatedId(long id) {
        doAnswer(inv -> {
            inv.getArgument(0, ServiceOrder.class).setId(id);
            return 1;
        }).when(orderMapper).insert(any(ServiceOrder.class));
    }

    @Test
    void createWithColleagueAssignsFinalOwnerAndWritesCreateThenAssignRecords() {
        when(userMapper.selectById(1002)).thenReturn(activeUser(1002, 9001));
        when(guard.userHasMenu(1002, 9001, ServiceMenu.ORDER)).thenReturn(true);
        stubCreatedId(88L);

        assertEquals(88L, service.create(createForm(null, "手填客户",
                new AssignRequest(null, null, 1002, " 请跟进 "))));

        ArgumentCaptor<ServiceOrder> inserted = ArgumentCaptor.forClass(ServiceOrder.class);
        verify(orderMapper, times(1)).insert(inserted.capture());
        assertEquals(1002, inserted.getValue().getAssigneeId());
        assertEquals("陈芳", inserted.getValue().getAssigneeName());

        InOrder flow = inOrder(orderMapper, transitions);
        flow.verify(orderMapper).insert(any(ServiceOrder.class));
        flow.verify(transitions).addRecord(any(ServiceOrder.class), eq(ServiceAction.CREATE), eq(ACTOR),
                eq("问题"), anyList(), any());
        flow.verify(transitions).addRecord(any(ServiceOrder.class), eq(ServiceAction.ASSIGN), eq(ACTOR),
                eq("责任人：王主管 → 陈芳\n请跟进"), anyList(), any());
        verify(guard).userHasMenu(1002, 9001, ServiceMenu.ORDER);
    }

    @Test
    void createWithSelfAsAssigneeTreatsAsOwnAndWritesNoAssignRecord() {
        stubCreatedId(88L);

        assertEquals(88L, service.create(createForm(null, "手填客户",
                new AssignRequest(null, null, 1001, "自己跟进"))));

        ArgumentCaptor<ServiceOrder> inserted = ArgumentCaptor.forClass(ServiceOrder.class);
        verify(orderMapper, times(1)).insert(inserted.capture());
        assertEquals(1001, inserted.getValue().getAssigneeId());
        assertEquals("王主管", inserted.getValue().getAssigneeName());
        verify(userMapper, never()).selectById(any());
        verify(guard, never()).userHasMenu(any(), any(), any());
        verify(transitions).addRecord(any(ServiceOrder.class), eq(ServiceAction.CREATE), eq(ACTOR),
                eq("问题"), anyList(), any());
        verify(transitions, never()).addRecord(any(ServiceOrder.class), eq(ServiceAction.ASSIGN),
                any(), anyString(), anyList(), any());
    }

    @Test
    void createWithInvalidOrCrossTenantAssigneeInsertsNothing() {
        for (User bad : new User[]{null, activeUser(1002, 9002), inactive(activeUser(1002, 9001)),
                deleted(activeUser(1002, 9001))}) {
            when(userMapper.selectById(1002)).thenReturn(bad);
            ServiceDomainException ex = assertThrows(ServiceDomainException.class,
                    () -> service.create(createForm(null, "手填客户",
                            new AssignRequest(null, null, 1002, "改派"))));
            assertEquals("请选择本企业在职的责任人", ex.getMessage());
        }
        verify(guard, never()).userHasMenu(any(), any(), any());
        verify(orderMapper, never()).insert(any(ServiceOrder.class));
        verifyNoInteractions(transitions);
    }

    @Test
    void createWithAssigneeLackingOrderMenuInsertsNothing() {
        when(userMapper.selectById(1002)).thenReturn(activeUser(1002, 9001));
        when(guard.userHasMenu(1002, 9001, ServiceMenu.ORDER)).thenReturn(false);

        ServiceDomainException ex = assertThrows(ServiceDomainException.class,
                () -> service.create(createForm(null, "手填客户",
                        new AssignRequest(null, null, 1002, "改派"))));
        assertEquals("接手人没有服务工单权限", ex.getMessage());
        verify(orderMapper, never()).insert(any(ServiceOrder.class));
        verifyNoInteractions(transitions);
    }

    @Test
    void shipClampsOccurTimeSlightlyAheadOfServerClock() {
        ServiceOrder before = order(1L, 1001, null);
        LocalDateTime earliest = ServiceClock.now();
        LocalDateTime slightlyAhead = earliest.plusSeconds(90);
        ShipRequest request = new ShipRequest(1L, 0, "SF123", false, slightlyAhead, null);
        ServiceOrderTransitions.Transition transition = new ServiceOrderTransitions.Transition(
                ServiceAction.SHIP, ACTOR, before, copy(before));
        when(transitions.begin(eq(ServiceAction.SHIP), eq(request), eq(ACTOR), isNull())).thenReturn(transition);

        assertEquals(1L, service.ship(request));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Consumer<ServiceRecord>> logistics = ArgumentCaptor.forClass(Consumer.class);
        verify(transitions).addRecord(eq(transition), isNull(), logistics.capture());
        ServiceRecord record = new ServiceRecord();
        logistics.getValue().accept(record);
        LocalDateTime recorded = record.getOccurTime();
        assertNotNull(recorded);
        assertFalse(recorded.isBefore(earliest), recorded + " vs " + earliest);
        assertFalse(recorded.isAfter(ServiceClock.now()), "clamped occurrence must not be in the future");
        assertTrue(recorded.isBefore(slightlyAhead), "server now replaced the 90s-ahead client value");
        verify(transitions).commit(transition);
    }

    @Test
    void shipRejectsOccurTimeMoreThanTwoMinutesAhead() {
        ServiceOrder before = order(1L, 1001, null);
        ShipRequest request = new ShipRequest(1L, 0, "SF123", false,
                ServiceClock.now().plusSeconds(300), null);
        when(transitions.begin(eq(ServiceAction.SHIP), eq(request), eq(ACTOR), isNull()))
                .thenReturn(new ServiceOrderTransitions.Transition(ServiceAction.SHIP, ACTOR, before, copy(before)));

        ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.ship(request));
        assertEquals("发生时间不能晚于当前时间", ex.getMessage());
        verify(transitions, never()).commit(any());
        verify(transitions, never()).addRecord(any(), any(), any());
    }

    @Test
    void returnNodeClampsOccurTimeSlightlyAheadOfServerClock() {
        ServiceOrder before = order(1L, 1001, null);
        before.setStatus(ServiceOrderStatus.PROCESSING);
        before.setReturnNode(ServiceReturnNode.WAITING);
        before.setReturnRound(1);
        LocalDateTime earliest = ServiceClock.now();
        LocalDateTime slightlyAhead = earliest.plusSeconds(90);
        ReturnNodeRequest request = new ReturnNodeRequest(1L, 0, ServiceReturnNode.TRANSIT, "YT200", false,
                slightlyAhead, null, null);
        ServiceOrderTransitions.Transition transition = new ServiceOrderTransitions.Transition(
                ServiceAction.RETURN_NODE, ACTOR, before, copy(before));
        when(transitions.begin(eq(ServiceAction.RETURN_NODE), eq(request), eq(ACTOR), isNull()))
                .thenReturn(transition);
        when(recordMapper.selectList(any())).thenReturn(List.of());

        assertEquals(1L, service.returnNode(request));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Consumer<ServiceRecord>> logistics = ArgumentCaptor.forClass(Consumer.class);
        verify(transitions).addRecord(eq(transition.after()), eq(ServiceAction.RETURN_NODE), eq(ACTOR),
                isNull(), anyList(), logistics.capture());
        ServiceRecord record = new ServiceRecord();
        logistics.getValue().accept(record);
        LocalDateTime recorded = record.getOccurTime();
        assertNotNull(recorded);
        assertFalse(recorded.isBefore(earliest), recorded + " vs " + earliest);
        assertFalse(recorded.isAfter(ServiceClock.now()), "clamped occurrence must not be in the future");
        assertTrue(recorded.isBefore(slightlyAhead), "server now replaced the 90s-ahead client value");
    }

    @Test
    void returnNodeRejectsOccurTimeMoreThanTwoMinutesAhead() {
        ServiceOrder before = order(1L, 1001, null);
        before.setStatus(ServiceOrderStatus.PROCESSING);
        before.setReturnNode(ServiceReturnNode.WAITING);
        before.setReturnRound(1);
        ReturnNodeRequest request = new ReturnNodeRequest(1L, 0, ServiceReturnNode.TRANSIT, "YT200", false,
                ServiceClock.now().plusSeconds(300), null, null);
        when(transitions.begin(eq(ServiceAction.RETURN_NODE), eq(request), eq(ACTOR), isNull()))
                .thenReturn(new ServiceOrderTransitions.Transition(ServiceAction.RETURN_NODE, ACTOR, before,
                        copy(before)));
        when(recordMapper.selectList(any())).thenReturn(List.of());

        ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.returnNode(request));
        assertEquals("发生时间不能晚于当前时间", ex.getMessage());
        verify(transitions, never()).commit(any());
        verify(transitions, never()).addRecord(any(), any(), any());
    }

    private static ServiceOrder closedOrder() {
        ServiceOrder order = order(1L, 1002, null);
        order.setStatus(ServiceOrderStatus.CLOSED);
        order.setFaultCause("传感器进水");
        order.setSummary("更换传感器");
        order.setWarranty(ServiceWarranty.OUT);
        order.setFeeAmount(new BigDecimal("85.00"));
        return order;
    }

    private static CorrectRequest correction(CorrectRequest.Amend amend) {
        return new CorrectRequest(1L, 0, "费用录错", null, null, null, null, null, null, amend);
    }

    private ServiceOrderTransitions.Transition arrange(ServiceAction action, Object request, ServiceActor actor,
                                                       ServiceOrder before) {
        ServiceOrderTransitions.Transition transition =
                new ServiceOrderTransitions.Transition(action, actor, before, copy(before));
        when(transitions.begin(eq(action), eq((com.lans.scm.servicedesk.dto.OrderCommand) request), eq(actor),
                isNull())).thenReturn(transition);
        return transition;
    }

    private String recordedContent(ServiceOrderTransitions.Transition transition) {
        ArgumentCaptor<String> content = ArgumentCaptor.forClass(String.class);
        verify(transitions).addRecord(eq(transition.after()), eq(ServiceAction.CORRECT), any(), content.capture(),
                anyList(), any());
        return content.getValue();
    }

    @Test
    void adminCorrectionKeepsOldAndNewValuesIncludingLineBreaks() {
        CorrectRequest request = correction(new CorrectRequest.Amend("传感器进水", "更换传感器\n另换密封圈；复测",
                ServiceWarranty.IN, new BigDecimal("0"), "保修内免费"));
        var transition = arrange(ServiceAction.CORRECT, request, ACTOR, closedOrder());

        service.correct(request);

        assertEquals(ServiceWarranty.IN, transition.after().getWarranty());
        assertEquals("更换传感器\n另换密封圈；复测", transition.after().getSummary());
        verify(transitions).commit(transition);
        String[] content = recordedContent(transition).split("\n");
        assertEquals(2, content.length, "原因一行,改动 JSON 一行");
        assertEquals("费用录错", content[0]);
        var changes = com.alibaba.fastjson.JSON.parseArray(content[1]);
        assertEquals(List.of("总结", "保修", "费用", "费用说明"), changes.stream()
                .map(c -> ((com.alibaba.fastjson.JSONObject) c).getString("field")).toList());
        assertEquals("85.00", changes.getJSONObject(2).getString("before"));
        assertEquals("0.00", changes.getJSONObject(2).getString("after"));
        assertEquals("更换传感器", changes.getJSONObject(0).getString("before"));
    }

    @Test
    void unchangedFeeIsNotRecordedAsAChange() {
        CorrectRequest request = correction(new CorrectRequest.Amend("传感器进水", "更换传感器",
                ServiceWarranty.OUT, new BigDecimal("85"), null));
        var transition = arrange(ServiceAction.CORRECT, request, ACTOR, closedOrder());

        service.correct(request);

        assertEquals("费用录错", recordedContent(transition));
    }

    @Test
    void correctionCannotEmptyTheSummary() {
        CorrectRequest request = correction(new CorrectRequest.Amend(null, "  ", null, null, null));
        arrange(ServiceAction.CORRECT, request, ACTOR, closedOrder());

        assertThrows(ServiceDomainException.class, () -> service.correct(request));
        verify(transitions, never()).commit(any());
    }

    @Test
    void assigneeWhoIsNotAdminCannotAmendFeeOrSummary() {
        ServiceActor assignee = new ServiceActor(1002, "陈芳", 9001, false);
        when(guard.require(ServiceMenu.ORDER)).thenReturn(assignee);
        CorrectRequest request = correction(new CorrectRequest.Amend(null, "改总结", null, null, null));
        arrange(ServiceAction.CORRECT, request, assignee, closedOrder());

        ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.correct(request));
        assertEquals("只有管理员可以更正故障原因、总结、保修和费用", ex.getMessage());
        verify(transitions, never()).commit(any());
    }

    @Test
    void voidOrderNeedsAReasonAndNoActiveDocLink() {
        NoteRequest blank = new NoteRequest(1L, 0, " ");
        arrange(ServiceAction.VOID_ORDER, blank, ACTOR, closedOrder());
        assertThrows(ServiceDomainException.class, () -> service.voidOrder(blank));

        NoteRequest request = new NoteRequest(1L, 0, "客户选错了");
        var transition = arrange(ServiceAction.VOID_ORDER, request, ACTOR, closedOrder());
        when(docMapper.selectCount(any())).thenReturn(1L);
        ServiceDomainException ex = assertThrows(ServiceDomainException.class, () -> service.voidOrder(request));
        assertEquals("请先撤销关联单据，才能作废工单", ex.getMessage());
        verify(transitions, never()).commit(any());

        when(docMapper.selectCount(any())).thenReturn(0L);
        service.voidOrder(request);
        verify(transitions).commit(transition);
        verify(transitions).addRecord(transition, "客户选错了");
    }
}
