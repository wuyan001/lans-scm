package com.lans.scm.controller.inventory;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.lans.scm.bean.InventoryFlow;
import com.lans.scm.bean.OrderItemSale;
import com.lans.scm.bean.OrderItemSaleOut;
import com.lans.scm.bean.OrdersSale;
import com.lans.scm.bean.Pretask;
import com.lans.scm.bean.Pretaskmain;
import com.lans.scm.bean.Task;
import com.lans.scm.bean.TaskLlCkItem;
import com.lans.scm.bean.User;
import com.lans.scm.common.InventoryFlowType;
import com.lans.scm.json.FlowDetail;
import com.lans.scm.service.InventoryFlowService;
import com.lans.scm.service.OrderItemSaleService;
import com.lans.scm.service.OrderItemSaleinvoutService;
import com.lans.scm.service.OrdersSaleService;
import com.lans.scm.service.PretaskService;
import com.lans.scm.service.PretaskmainService;
import com.lans.scm.service.TaskLlCkItemService;
import com.lans.scm.service.TaskService;
import com.lans.scm.util.Result;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * InventoryFlowerController#getFlowDetail 单元测试
 * 只 mock service，不启动 Spring 容器
 */
class InventoryFlowerControllerTest {

    private static final int ENTERPRISE_ID = 10;

    @BeforeAll
    static void initTableInfo() {
        // LambdaQueryWrapper 需要实体元信息，不启动 Spring 容器时手动初始化
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, Pretask.class);
    }

    private InventoryFlowerController controller;
    private InventoryFlowService inventoryFlowService;
    private OrderItemSaleinvoutService orderItemSaleinvoutService;
    private OrderItemSaleService orderItemSaleService;
    private OrdersSaleService ordersSaleService;
    private TaskLlCkItemService taskLlCkItemService;
    private TaskService taskService;
    private PretaskService pretaskService;
    private PretaskmainService pretaskmainService;

    @BeforeEach
    void setUp() {
        inventoryFlowService = mock(InventoryFlowService.class);
        orderItemSaleinvoutService = mock(OrderItemSaleinvoutService.class);
        orderItemSaleService = mock(OrderItemSaleService.class);
        ordersSaleService = mock(OrdersSaleService.class);
        taskLlCkItemService = mock(TaskLlCkItemService.class);
        taskService = mock(TaskService.class);
        pretaskService = mock(PretaskService.class);
        pretaskmainService = mock(PretaskmainService.class);

        controller = new InventoryFlowerController();
        ReflectionTestUtils.setField(controller, "inventoryFlowService", inventoryFlowService);
        ReflectionTestUtils.setField(controller, "orderItemSaleinvoutService", orderItemSaleinvoutService);
        ReflectionTestUtils.setField(controller, "orderItemSaleService", orderItemSaleService);
        ReflectionTestUtils.setField(controller, "ordersSaleService", ordersSaleService);
        ReflectionTestUtils.setField(controller, "taskLlCkItemService", taskLlCkItemService);
        ReflectionTestUtils.setField(controller, "taskService", taskService);
        ReflectionTestUtils.setField(controller, "pretaskService", pretaskService);
        ReflectionTestUtils.setField(controller, "pretaskmainService", pretaskmainService);

        login(ENTERPRISE_ID);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ------------------------------------------------------------------
    // 销售出库
    // ------------------------------------------------------------------

    @Test
    @DisplayName("销售出库：按 流水itemId -> 出库详单 -> 销售详单 -> 原销售订单 返回订单")
    void saleFlow_shouldReturnOriginalSaleOrder() {
        InventoryFlow flow = flow(1L, InventoryFlowType.SALECHUKU, 300L);
        when(inventoryFlowService.getById(1L)).thenReturn(flow);

        OrderItemSaleOut saleOutItem = new OrderItemSaleOut();
        saleOutItem.setId(300L);
        saleOutItem.setSaleItemId(400L);
        // 出库详单上的orderId不是原销售订单，不应被使用
        saleOutItem.setOrderId(999L);
        when(orderItemSaleinvoutService.getById(300L)).thenReturn(saleOutItem);

        OrderItemSale saleItem = saleItem(400L, 500L, ENTERPRISE_ID);
        when(orderItemSaleService.getById(400L)).thenReturn(saleItem);

        OrdersSale saleOrder = new OrdersSale();
        saleOrder.setId(500L);
        saleOrder.setEnterpriseId(ENTERPRISE_ID);
        saleOrder.setCustomerName("门店A");
        saleOrder.setCreateTime(new java.util.Date());
        saleOrder.setCount(new BigDecimal("12.50"));
        when(ordersSaleService.getById(500L)).thenReturn(saleOrder);

        Result result = controller.getFlowDetail(1L);

        assertEquals(200, result.getCode());
        FlowDetail detail = (FlowDetail) result.getData();
        assertNotNull(detail);
        assertEquals(Long.valueOf(1L), detail.getFlowId());
        assertEquals(Integer.valueOf(InventoryFlowType.SALECHUKU), detail.getType());
        assertSame(saleOrder, detail.getSaleOrder());
        assertNull(detail.getTask());
        assertNull(detail.getPretask());
        assertNull(detail.getPretaskmain());

        verify(ordersSaleService).getById(500L);
        verify(ordersSaleService, never()).getById(999L);
        verifyNoInteractions(taskLlCkItemService, taskService, pretaskService, pretaskmainService);
    }

    @Test
    @DisplayName("销售出库：出库详单只有itemId前缀时不会把流水itemId当销售订单")
    void saleFlow_shouldNotTreatFlowItemIdAsSaleOrder() {
        InventoryFlow flow = flow(2L, InventoryFlowType.SALECHUKU, 300L);
        when(inventoryFlowService.getById(2L)).thenReturn(flow);
        when(orderItemSaleinvoutService.getById(300L)).thenReturn(null);

        Result result = controller.getFlowDetail(2L);

        assertEquals(200, result.getCode());
        FlowDetail detail = (FlowDetail) result.getData();
        assertNull(detail.getSaleOrder());
        verify(ordersSaleService, never()).getById(anyLong());
        verifyNoInteractions(orderItemSaleService);
    }

    @Test
    @DisplayName("销售出库：销售详单缺失时返回部分DTO")
    void saleFlow_shouldReturnPartialDetailWhenSaleItemMissing() {
        InventoryFlow flow = flow(3L, InventoryFlowType.SALECHUKU, 300L);
        when(inventoryFlowService.getById(3L)).thenReturn(flow);

        OrderItemSaleOut saleOutItem = new OrderItemSaleOut();
        saleOutItem.setId(300L);
        saleOutItem.setSaleItemId(null);
        when(orderItemSaleinvoutService.getById(300L)).thenReturn(saleOutItem);

        Result result = controller.getFlowDetail(3L);

        assertEquals(200, result.getCode());
        FlowDetail detail = (FlowDetail) result.getData();
        assertEquals(Long.valueOf(3L), detail.getFlowId());
        assertEquals(Integer.valueOf(InventoryFlowType.SALECHUKU), detail.getType());
        assertNull(detail.getSaleOrder());
        verifyNoInteractions(orderItemSaleService, ordersSaleService);
    }

    @Test
    @DisplayName("销售出库：流水itemId为空时返回部分DTO且不查询任何关联")
    void saleFlow_shouldReturnPartialDetailWhenFlowItemIdMissing() {
        InventoryFlow flow = flow(4L, InventoryFlowType.SALECHUKU, null);
        when(inventoryFlowService.getById(4L)).thenReturn(flow);

        Result result = controller.getFlowDetail(4L);

        assertEquals(200, result.getCode());
        FlowDetail detail = (FlowDetail) result.getData();
        assertEquals(Long.valueOf(4L), detail.getFlowId());
        assertNull(detail.getSaleOrder());
        verifyNoInteractions(orderItemSaleinvoutService, orderItemSaleService, ordersSaleService);
    }

    @Test
    @DisplayName("销售出库：数量为0时原样返回，不做计算")
    void saleFlow_shouldKeepZeroCountAsIs() {
        InventoryFlow flow = flow(5L, InventoryFlowType.SALECHUKU, 300L);
        when(inventoryFlowService.getById(5L)).thenReturn(flow);

        OrderItemSaleOut saleOutItem = new OrderItemSaleOut();
        saleOutItem.setId(300L);
        saleOutItem.setSaleItemId(400L);
        when(orderItemSaleinvoutService.getById(300L)).thenReturn(saleOutItem);

        OrderItemSale saleItem = saleItem(400L, 500L, ENTERPRISE_ID);
        when(orderItemSaleService.getById(400L)).thenReturn(saleItem);

        OrdersSale saleOrder = new OrdersSale();
        saleOrder.setId(500L);
        saleOrder.setEnterpriseId(ENTERPRISE_ID);
        saleOrder.setCount(BigDecimal.ZERO);
        when(ordersSaleService.getById(500L)).thenReturn(saleOrder);

        Result result = controller.getFlowDetail(5L);

        FlowDetail detail = (FlowDetail) result.getData();
        assertSame(BigDecimal.ZERO, detail.getSaleOrder().getCount());
    }

    // ------------------------------------------------------------------
    // 生产领料出库
    // ------------------------------------------------------------------

    @Test
    @DisplayName("生产领料出库：ptId有效时优先返回Pretask且不再查Pretaskmain")
    void pickFlow_shouldPreferPretaskWhenPtIdValid() {
        InventoryFlow flow = flow(11L, InventoryFlowType.SCLLCK, 600L);
        when(inventoryFlowService.getById(11L)).thenReturn(flow);

        TaskLlCkItem llCkItem = new TaskLlCkItem();
        llCkItem.setId(600);
        llCkItem.setTid(700L);
        when(taskLlCkItemService.getById(600)).thenReturn(llCkItem);

        Task task = task(700L, 800L, 900L, ENTERPRISE_ID);
        when(taskService.getById(700L)).thenReturn(task);

        Pretask pretask = new Pretask();
        pretask.setId(800L);
        pretask.setName("独立需求A");
        pretask.setEnterpriseId(ENTERPRISE_ID);
        when(pretaskService.getById(800L)).thenReturn(pretask);

        Pretaskmain pretaskmain = new Pretaskmain();
        pretaskmain.setId(900L);
        pretaskmain.setName("主生产计划B");
        pretaskmain.setEnterpriseId(ENTERPRISE_ID);
        when(pretaskmainService.getById(900L)).thenReturn(pretaskmain);

        Result result = controller.getFlowDetail(11L);

        assertEquals(200, result.getCode());
        FlowDetail detail = (FlowDetail) result.getData();
        assertSame(task, detail.getTask());
        assertSame(pretask, detail.getPretask());
        assertNull(detail.getPretaskmain());
        verify(pretaskmainService, never()).getById(anyLong());
        //ptId优先，不查询子计划列表
        verify(pretaskService, never()).list(ArgumentMatchers.<Wrapper<Pretask>>any());
        verifyNoInteractions(orderItemSaleinvoutService, orderItemSaleService, ordersSaleService);
    }

    @Test
    @DisplayName("生产领料出库：ptId为空时返回Pretaskmain及其全部子计划，不查单Pretask")
    void pickFlow_shouldFallbackToPretaskmainWhenPtIdMissing() {
        InventoryFlow flow = flow(12L, InventoryFlowType.SCLLCK, 600L);
        when(inventoryFlowService.getById(12L)).thenReturn(flow);

        TaskLlCkItem llCkItem = new TaskLlCkItem();
        llCkItem.setId(600);
        llCkItem.setTid(700L);
        when(taskLlCkItemService.getById(600)).thenReturn(llCkItem);

        Task task = task(700L, null, 900L, ENTERPRISE_ID);
        when(taskService.getById(700L)).thenReturn(task);

        Pretaskmain pretaskmain = new Pretaskmain();
        pretaskmain.setId(900L);
        pretaskmain.setName("主生产计划B");
        pretaskmain.setEnterpriseId(ENTERPRISE_ID);
        when(pretaskmainService.getById(900L)).thenReturn(pretaskmain);

        List<Pretask> children = new ArrayList<>();
        children.add(childPretask(1001L, 900L, "子计划一"));
        children.add(childPretask(1002L, 900L, "子计划二"));
        children.add(childPretask(1003L, 900L, "子计划三"));
        when(pretaskService.list(ArgumentMatchers.<Wrapper<Pretask>>any())).thenReturn(children);

        Result result = controller.getFlowDetail(12L);

        assertEquals(200, result.getCode());
        FlowDetail detail = (FlowDetail) result.getData();
        assertSame(task, detail.getTask());
        assertNull(detail.getPretask());
        assertSame(pretaskmain, detail.getPretaskmain());
        List<Pretask> list_pretasks = detail.getPretaskmain().getList_pretasks();
        assertEquals(3, list_pretasks.size());
        assertEquals("子计划一", list_pretasks.get(0).getName());
        assertEquals("子计划二", list_pretasks.get(1).getName());
        assertEquals("子计划三", list_pretasks.get(2).getName());
        verify(pretaskService, never()).getById(anyLong());
    }

    @Test
    @DisplayName("生产领料出库：主计划存在但没有子计划时返回空列表")
    void pickFlow_shouldReturnEmptyChildListWhenPretaskmainHasNoChildren() {
        InventoryFlow flow = flow(18L, InventoryFlowType.SCLLCK, 600L);
        when(inventoryFlowService.getById(18L)).thenReturn(flow);

        TaskLlCkItem llCkItem = new TaskLlCkItem();
        llCkItem.setId(600);
        llCkItem.setTid(700L);
        when(taskLlCkItemService.getById(600)).thenReturn(llCkItem);

        Task task = task(700L, null, 900L, ENTERPRISE_ID);
        when(taskService.getById(700L)).thenReturn(task);

        Pretaskmain pretaskmain = new Pretaskmain();
        pretaskmain.setId(900L);
        pretaskmain.setName("主生产计划B");
        pretaskmain.setEnterpriseId(ENTERPRISE_ID);
        when(pretaskmainService.getById(900L)).thenReturn(pretaskmain);
        when(pretaskService.list(ArgumentMatchers.<Wrapper<Pretask>>any())).thenReturn(new ArrayList<>());

        Result result = controller.getFlowDetail(18L);

        assertEquals(200, result.getCode());
        FlowDetail detail = (FlowDetail) result.getData();
        assertSame(task, detail.getTask());
        assertNotNull(detail.getPretaskmain());
        assertNotNull(detail.getPretaskmain().getList_pretasks());
        assertTrue(detail.getPretaskmain().getList_pretasks().isEmpty());
    }

    @Test
    @DisplayName("生产领料出库：主计划缺失时保留task且不查询子计划")
    void pickFlow_shouldKeepTaskAndNotQueryChildrenWhenPretaskmainMissing() {
        InventoryFlow flow = flow(19L, InventoryFlowType.SCLLCK, 600L);
        when(inventoryFlowService.getById(19L)).thenReturn(flow);

        TaskLlCkItem llCkItem = new TaskLlCkItem();
        llCkItem.setId(600);
        llCkItem.setTid(700L);
        when(taskLlCkItemService.getById(600)).thenReturn(llCkItem);

        Task task = task(700L, null, 900L, ENTERPRISE_ID);
        when(taskService.getById(700L)).thenReturn(task);
        when(pretaskmainService.getById(900L)).thenReturn(null);

        Result result = controller.getFlowDetail(19L);

        assertEquals(200, result.getCode());
        FlowDetail detail = (FlowDetail) result.getData();
        assertSame(task, detail.getTask());
        assertNull(detail.getPretask());
        assertNull(detail.getPretaskmain());
        verify(pretaskService, never()).list(ArgumentMatchers.<Wrapper<Pretask>>any());
        verify(pretaskService, never()).getById(anyLong());
    }

    @Test
    @SuppressWarnings("unchecked")
    @DisplayName("生产领料出库：子计划查询同时约束ptmId与当前企业id")
    void pickFlow_shouldQueryChildrenWithPtmIdAndEnterpriseId() {
        InventoryFlow flow = flow(20L, InventoryFlowType.SCLLCK, 600L);
        when(inventoryFlowService.getById(20L)).thenReturn(flow);

        TaskLlCkItem llCkItem = new TaskLlCkItem();
        llCkItem.setId(600);
        llCkItem.setTid(700L);
        when(taskLlCkItemService.getById(600)).thenReturn(llCkItem);

        Task task = task(700L, null, 900L, ENTERPRISE_ID);
        when(taskService.getById(700L)).thenReturn(task);

        Pretaskmain pretaskmain = new Pretaskmain();
        pretaskmain.setId(900L);
        pretaskmain.setName("主生产计划B");
        pretaskmain.setEnterpriseId(ENTERPRISE_ID);
        when(pretaskmainService.getById(900L)).thenReturn(pretaskmain);
        when(pretaskService.list(ArgumentMatchers.<Wrapper<Pretask>>any())).thenReturn(new ArrayList<>());

        controller.getFlowDetail(20L);

        ArgumentCaptor<AbstractWrapper<Pretask, ?, ?>> captor = ArgumentCaptor.forClass(AbstractWrapper.class);
        verify(pretaskService).list(captor.capture());
        AbstractWrapper<Pretask, ?, ?> wrapper = captor.getValue();
        assertTrue(wrapper.getSqlSegment().contains("ptmId"));
        assertTrue(wrapper.getSqlSegment().contains("enterpriseId"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(900L));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(ENTERPRISE_ID));
    }

    @Test
    @DisplayName("生产领料出库：ptId存在但Pretask查不到时不回退ptmId，返回部分详情")
    void pickFlow_shouldNotFallbackToPretaskmainWhenPtIdExists() {
        InventoryFlow flow = flow(13L, InventoryFlowType.SCLLCK, 600L);
        when(inventoryFlowService.getById(13L)).thenReturn(flow);

        TaskLlCkItem llCkItem = new TaskLlCkItem();
        llCkItem.setId(600);
        llCkItem.setTid(700L);
        when(taskLlCkItemService.getById(600)).thenReturn(llCkItem);

        Task task = task(700L, 800L, 900L, ENTERPRISE_ID);
        when(taskService.getById(700L)).thenReturn(task);
        when(pretaskService.getById(800L)).thenReturn(null);

        Pretaskmain pretaskmain = new Pretaskmain();
        pretaskmain.setId(900L);
        pretaskmain.setName("主生产计划B");
        pretaskmain.setEnterpriseId(ENTERPRISE_ID);
        when(pretaskmainService.getById(900L)).thenReturn(pretaskmain);

        Result result = controller.getFlowDetail(13L);

        assertEquals(200, result.getCode());
        FlowDetail detail = (FlowDetail) result.getData();
        assertSame(task, detail.getTask());
        assertNull(detail.getPretask());
        assertNull(detail.getPretaskmain());
        verify(pretaskmainService, never()).getById(anyLong());
    }

    @Test
    @DisplayName("生产领料出库：任务实体与其数量字段原样返回，不做计算与额外查询")
    void pickFlow_shouldReturnEntitiesAsIsWithoutCalculation() {
        InventoryFlow flow = flow(14L, InventoryFlowType.SCLLCK, 600L);
        when(inventoryFlowService.getById(14L)).thenReturn(flow);

        TaskLlCkItem llCkItem = new TaskLlCkItem();
        llCkItem.setId(600);
        llCkItem.setTid(700L);
        when(taskLlCkItemService.getById(600)).thenReturn(llCkItem);

        Task task = task(700L, 800L, null, ENTERPRISE_ID);
        when(taskService.getById(700L)).thenReturn(task);

        Pretask pretask = new Pretask();
        pretask.setId(800L);
        pretask.setName("独立需求A");
        pretask.setEnterpriseId(ENTERPRISE_ID);
        when(pretaskService.getById(800L)).thenReturn(pretask);

        Result result = controller.getFlowDetail(14L);

        FlowDetail detail = (FlowDetail) result.getData();
        assertSame(task, detail.getTask());
        assertSame(pretask, detail.getPretask());
        assertEquals(new BigDecimal("50.00"), detail.getTask().getTaskCount());
        assertEquals(new BigDecimal("20.00"), detail.getTask().getProducedCount());
        assertSame(BigDecimal.ZERO, detail.getTask().getInboundCount());
        // 除必要的关联查询外没有任何额外查询（不查领料详单、不查当前物料、不汇总）
        verify(inventoryFlowService).getById(14L);
        verify(taskLlCkItemService).getById(600);
        verify(taskService).getById(700L);
        verify(pretaskService).getById(800L);
        verifyNoMoreInteractions(inventoryFlowService, taskLlCkItemService, taskService, pretaskService,
                pretaskmainService, orderItemSaleinvoutService, orderItemSaleService, ordersSaleService);
    }

    @Test
    @DisplayName("生产领料出库：关联缺失时返回部分DTO")
    void pickFlow_shouldReturnPartialDetailWhenRelatedMissing() {
        InventoryFlow flow = flow(15L, InventoryFlowType.SCLLCK, 600L);
        when(inventoryFlowService.getById(15L)).thenReturn(flow);

        TaskLlCkItem llCkItem = new TaskLlCkItem();
        llCkItem.setId(600);
        llCkItem.setTid(null);
        when(taskLlCkItemService.getById(600)).thenReturn(llCkItem);

        Result result = controller.getFlowDetail(15L);

        assertEquals(200, result.getCode());
        FlowDetail detail = (FlowDetail) result.getData();
        assertEquals(Long.valueOf(15L), detail.getFlowId());
        assertEquals(Integer.valueOf(InventoryFlowType.SCLLCK), detail.getType());
        assertNull(detail.getTask());
        verifyNoInteractions(taskService, pretaskService, pretaskmainService);
    }

    @Test
    @DisplayName("生产领料出库：流水itemId对应的领料详单不存在时返回部分DTO")
    void pickFlow_shouldReturnPartialDetailWhenLlCkItemNotExists() {
        InventoryFlow flow = flow(16L, InventoryFlowType.SCLLCK, 600L);
        when(inventoryFlowService.getById(16L)).thenReturn(flow);
        when(taskLlCkItemService.getById(600)).thenReturn(null);

        Result result = controller.getFlowDetail(16L);

        assertEquals(200, result.getCode());
        FlowDetail detail = (FlowDetail) result.getData();
        assertNull(detail.getTask());
        verifyNoInteractions(taskService, pretaskService, pretaskmainService);
    }

    @Test
    @DisplayName("生产领料出库：itemId超出int范围时视为无效ID，不查询")
    void pickFlow_shouldIgnoreOutOfRangeItemId() {
        InventoryFlow flow = flow(17L, InventoryFlowType.SCLLCK, 5000000000L);
        when(inventoryFlowService.getById(17L)).thenReturn(flow);

        Result result = controller.getFlowDetail(17L);

        assertEquals(200, result.getCode());
        FlowDetail detail = (FlowDetail) result.getData();
        assertNull(detail.getTask());
        verifyNoInteractions(taskLlCkItemService, taskService, pretaskService, pretaskmainService);
    }

    // ------------------------------------------------------------------
    // 参数 / 租户归属 / 类型 / 越权
    // ------------------------------------------------------------------

    @Test
    @DisplayName("flowId为空时返回错误")
    void shouldReturnErrorWhenFlowIdMissing() {
        Result result = controller.getFlowDetail(null);

        assertEquals(500, result.getCode());
        assertNull(result.getData());
        verifyNoInteractions(inventoryFlowService);
    }

    @Test
    @DisplayName("流水不存在时返回错误")
    void shouldReturnErrorWhenFlowNotExists() {
        when(inventoryFlowService.getById(1L)).thenReturn(null);

        Result result = controller.getFlowDetail(1L);

        assertEquals(500, result.getCode());
        assertNotNull(result.getMsg());
        assertNull(result.getData());
    }

    @Test
    @DisplayName("租户id为0（非正数）不触发登录过期提示，归属匹配时可正常查询")
    void shouldAllowQueryWhenTenantIdNotPositiveButOwnershipMatches() {
        login(0);
        InventoryFlow flow = flow(31L, InventoryFlowType.SALECHUKU, 300L);
        flow.setEnterpriseId(0);
        when(inventoryFlowService.getById(31L)).thenReturn(flow);

        OrderItemSaleOut saleOutItem = new OrderItemSaleOut();
        saleOutItem.setId(300L);
        saleOutItem.setSaleItemId(400L);
        when(orderItemSaleinvoutService.getById(300L)).thenReturn(saleOutItem);

        OrderItemSale saleItem = saleItem(400L, 500L, 0);
        when(orderItemSaleService.getById(400L)).thenReturn(saleItem);

        OrdersSale saleOrder = new OrdersSale();
        saleOrder.setId(500L);
        saleOrder.setEnterpriseId(0);
        when(ordersSaleService.getById(500L)).thenReturn(saleOrder);

        Result result = controller.getFlowDetail(31L);

        assertEquals(200, result.getCode());
        FlowDetail detail = (FlowDetail) result.getData();
        assertSame(saleOrder, detail.getSaleOrder());
    }

    @Test
    @DisplayName("租户id为非正数且归属不匹配时按越权拒绝，提示不涉及登录状态")
    void shouldRejectByOwnershipWhenTenantIdNotPositiveAndOwnershipMismatch() {
        login(0);
        // 流水归属企业10，与当前租户0不匹配
        InventoryFlow flow = flow(32L, InventoryFlowType.SALECHUKU, 300L);
        when(inventoryFlowService.getById(32L)).thenReturn(flow);

        Result result = controller.getFlowDetail(32L);

        assertEquals(500, result.getCode());
        assertNull(result.getData());
        assertEquals("无权查看该库存流水", result.getMsg());
        assertFalse(result.getMsg().contains("登录"));
        assertFalse(result.getMsg().contains("过期"));
        verifyNoInteractions(orderItemSaleinvoutService, orderItemSaleService, ordersSaleService);
    }

    @Test
    @DisplayName("无认证上下文时只按租户等值匹配拒绝，不产生登录过期提示")
    void shouldRejectByOwnershipWithoutLoginStateMessageWhenNoAuthentication() {
        SecurityContextHolder.clearContext();
        InventoryFlow flow = flow(33L, InventoryFlowType.SALECHUKU, 300L);
        when(inventoryFlowService.getById(33L)).thenReturn(flow);

        Result result = controller.getFlowDetail(33L);

        assertEquals(500, result.getCode());
        assertNull(result.getData());
        assertEquals("无权查看该库存流水", result.getMsg());
        assertFalse(result.getMsg().contains("登录"));
        assertFalse(result.getMsg().contains("过期"));
        verifyNoInteractions(orderItemSaleinvoutService, orderItemSaleService, ordersSaleService);
    }

    @Test
    @DisplayName("流水类型为空时返回错误")
    void shouldReturnErrorWhenFlowTypeNull() {
        InventoryFlow flow = flow(1L, null, 300L);
        when(inventoryFlowService.getById(1L)).thenReturn(flow);

        Result result = controller.getFlowDetail(1L);

        assertEquals(500, result.getCode());
        assertNull(result.getData());
    }

    @Test
    @DisplayName("暂不支持的流水类型返回错误且不返回关联内容")
    void shouldReturnErrorWhenFlowTypeNotSupported() {
        InventoryFlow flow = flow(1L, InventoryFlowType.PURCHASERUKU, 300L);
        when(inventoryFlowService.getById(1L)).thenReturn(flow);

        Result result = controller.getFlowDetail(1L);

        assertEquals(500, result.getCode());
        assertNull(result.getData());
        assertNotNull(result.getMsg());
        verifyNoInteractions(orderItemSaleinvoutService, orderItemSaleService, ordersSaleService,
                taskLlCkItemService, taskService, pretaskService, pretaskmainService);
    }

    @Test
    @DisplayName("流水属于其他企业时返回错误且不返回关联内容")
    void shouldReturnErrorWhenFlowBelongsToOtherEnterprise() {
        InventoryFlow flow = flow(1L, InventoryFlowType.SALECHUKU, 300L);
        flow.setEnterpriseId(ENTERPRISE_ID + 1);
        when(inventoryFlowService.getById(1L)).thenReturn(flow);

        Result result = controller.getFlowDetail(1L);

        assertEquals(500, result.getCode());
        assertNull(result.getData());
        verifyNoInteractions(orderItemSaleinvoutService, orderItemSaleService, ordersSaleService);
    }

    @Test
    @DisplayName("流水企业字段为空时按越权处理")
    void shouldReturnErrorWhenFlowEnterpriseIdNull() {
        InventoryFlow flow = flow(1L, InventoryFlowType.SALECHUKU, 300L);
        flow.setEnterpriseId(null);
        when(inventoryFlowService.getById(1L)).thenReturn(flow);

        Result result = controller.getFlowDetail(1L);

        assertEquals(500, result.getCode());
        assertNull(result.getData());
        verifyNoInteractions(orderItemSaleinvoutService, orderItemSaleService, ordersSaleService);
    }

    @Test
    @DisplayName("销售详单属于其他企业时返回错误，不返回订单内容")
    void shouldReturnErrorWhenSaleItemBelongsToOtherEnterprise() {
        InventoryFlow flow = flow(1L, InventoryFlowType.SALECHUKU, 300L);
        when(inventoryFlowService.getById(1L)).thenReturn(flow);

        OrderItemSaleOut saleOutItem = new OrderItemSaleOut();
        saleOutItem.setId(300L);
        saleOutItem.setSaleItemId(400L);
        when(orderItemSaleinvoutService.getById(300L)).thenReturn(saleOutItem);

        OrderItemSale saleItem = saleItem(400L, 500L, ENTERPRISE_ID + 1);
        when(orderItemSaleService.getById(400L)).thenReturn(saleItem);

        Result result = controller.getFlowDetail(1L);

        assertEquals(500, result.getCode());
        assertNull(result.getData());
        assertTrue(result.getMsg().contains("无权"));
        verifyNoInteractions(ordersSaleService);
    }

    @Test
    @DisplayName("销售订单属于其他企业时返回错误，不返回订单内容")
    void shouldReturnErrorWhenOrderBelongsToOtherEnterprise() {
        InventoryFlow flow = flow(1L, InventoryFlowType.SALECHUKU, 300L);
        when(inventoryFlowService.getById(1L)).thenReturn(flow);

        OrderItemSaleOut saleOutItem = new OrderItemSaleOut();
        saleOutItem.setId(300L);
        saleOutItem.setSaleItemId(400L);
        when(orderItemSaleinvoutService.getById(300L)).thenReturn(saleOutItem);

        OrderItemSale saleItem = saleItem(400L, 500L, ENTERPRISE_ID);
        when(orderItemSaleService.getById(400L)).thenReturn(saleItem);

        OrdersSale saleOrder = new OrdersSale();
        saleOrder.setId(500L);
        saleOrder.setEnterpriseId(ENTERPRISE_ID + 1);
        when(ordersSaleService.getById(500L)).thenReturn(saleOrder);

        Result result = controller.getFlowDetail(1L);

        assertEquals(500, result.getCode());
        assertNull(result.getData());
        assertTrue(result.getMsg().contains("无权"));
    }

    @Test
    @DisplayName("生产任务属于其他企业时返回错误，不返回任务内容")
    void shouldReturnErrorWhenTaskBelongsToOtherEnterprise() {
        InventoryFlow flow = flow(1L, InventoryFlowType.SCLLCK, 600L);
        when(inventoryFlowService.getById(1L)).thenReturn(flow);

        TaskLlCkItem llCkItem = new TaskLlCkItem();
        llCkItem.setId(600);
        llCkItem.setTid(700L);
        when(taskLlCkItemService.getById(600)).thenReturn(llCkItem);

        Task task = task(700L, 800L, 900L, ENTERPRISE_ID + 1);
        when(taskService.getById(700L)).thenReturn(task);

        Result result = controller.getFlowDetail(1L);

        assertEquals(500, result.getCode());
        assertNull(result.getData());
        assertTrue(result.getMsg().contains("无权"));
        verifyNoInteractions(pretaskService, pretaskmainService);
    }

    @Test
    @DisplayName("生产计划Pretask属于其他企业时返回错误")
    void shouldReturnErrorWhenPretaskBelongsToOtherEnterprise() {
        InventoryFlow flow = flow(1L, InventoryFlowType.SCLLCK, 600L);
        when(inventoryFlowService.getById(1L)).thenReturn(flow);

        TaskLlCkItem llCkItem = new TaskLlCkItem();
        llCkItem.setId(600);
        llCkItem.setTid(700L);
        when(taskLlCkItemService.getById(600)).thenReturn(llCkItem);

        Task task = task(700L, 800L, null, ENTERPRISE_ID);
        when(taskService.getById(700L)).thenReturn(task);

        Pretask pretask = new Pretask();
        pretask.setId(800L);
        pretask.setName("独立需求A");
        pretask.setEnterpriseId(ENTERPRISE_ID + 1);
        when(pretaskService.getById(800L)).thenReturn(pretask);

        Result result = controller.getFlowDetail(1L);

        assertEquals(500, result.getCode());
        assertNull(result.getData());
        assertTrue(result.getMsg().contains("无权"));
    }

    @Test
    @DisplayName("主生产计划Pretaskmain属于其他企业时返回错误")
    void shouldReturnErrorWhenPretaskmainBelongsToOtherEnterprise() {
        InventoryFlow flow = flow(1L, InventoryFlowType.SCLLCK, 600L);
        when(inventoryFlowService.getById(1L)).thenReturn(flow);

        TaskLlCkItem llCkItem = new TaskLlCkItem();
        llCkItem.setId(600);
        llCkItem.setTid(700L);
        when(taskLlCkItemService.getById(600)).thenReturn(llCkItem);

        Task task = task(700L, null, 900L, ENTERPRISE_ID);
        when(taskService.getById(700L)).thenReturn(task);

        Pretaskmain pretaskmain = new Pretaskmain();
        pretaskmain.setId(900L);
        pretaskmain.setName("主生产计划B");
        pretaskmain.setEnterpriseId(ENTERPRISE_ID + 1);
        when(pretaskmainService.getById(900L)).thenReturn(pretaskmain);

        Result result = controller.getFlowDetail(1L);

        assertEquals(500, result.getCode());
        assertNull(result.getData());
        assertTrue(result.getMsg().contains("无权"));
        //主计划越权时不查询子计划
        verify(pretaskService, never()).list(ArgumentMatchers.<Wrapper<Pretask>>any());
    }

    // ------------------------------------------------------------------
    // 接口契约
    // ------------------------------------------------------------------

    @Test
    @DisplayName("GET /inventoryFlower/getFlowDetail?flowId= 参数与返回结构调整正确")
    void endpoint_shouldBindFlowIdAndReturnDetail() throws Exception {
        InventoryFlow flow = flow(1L, InventoryFlowType.SALECHUKU, 300L);
        when(inventoryFlowService.getById(1L)).thenReturn(flow);

        OrderItemSaleOut saleOutItem = new OrderItemSaleOut();
        saleOutItem.setId(300L);
        saleOutItem.setSaleItemId(400L);
        when(orderItemSaleinvoutService.getById(300L)).thenReturn(saleOutItem);

        OrderItemSale saleItem = saleItem(400L, 500L, ENTERPRISE_ID);
        when(orderItemSaleService.getById(400L)).thenReturn(saleItem);

        OrdersSale saleOrder = new OrdersSale();
        saleOrder.setId(500L);
        saleOrder.setEnterpriseId(ENTERPRISE_ID);
        saleOrder.setCustomerName("门店A");
        when(ordersSaleService.getById(500L)).thenReturn(saleOrder);

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(MockMvcRequestBuilders.get("/inventoryFlower/getFlowDetail").param("flowId", "1"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value(200))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data.flowId").value(1))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data.type").value(InventoryFlowType.SALECHUKU))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data.saleOrder.id").value(500))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data.saleOrder.customerName").value("门店A"));
    }

    @Test
    @DisplayName("GET /inventoryFlower/getFlowDetail：主计划的子计划列表按接口序列化返回")
    void endpoint_shouldSerializeNestedChildren() throws Exception {
        InventoryFlow flow = flow(21L, InventoryFlowType.SCLLCK, 600L);
        when(inventoryFlowService.getById(21L)).thenReturn(flow);

        TaskLlCkItem llCkItem = new TaskLlCkItem();
        llCkItem.setId(600);
        llCkItem.setTid(700L);
        when(taskLlCkItemService.getById(600)).thenReturn(llCkItem);

        Task task = task(700L, null, 900L, ENTERPRISE_ID);
        when(taskService.getById(700L)).thenReturn(task);

        Pretaskmain pretaskmain = new Pretaskmain();
        pretaskmain.setId(900L);
        pretaskmain.setName("主生产计划B");
        pretaskmain.setEnterpriseId(ENTERPRISE_ID);
        when(pretaskmainService.getById(900L)).thenReturn(pretaskmain);

        List<Pretask> children = new ArrayList<>();
        children.add(childPretask(1001L, 900L, "子计划一"));
        children.add(childPretask(1002L, 900L, "子计划二"));
        when(pretaskService.list(ArgumentMatchers.<Wrapper<Pretask>>any())).thenReturn(children);

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        mockMvc.perform(MockMvcRequestBuilders.get("/inventoryFlower/getFlowDetail").param("flowId", "21"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.code").value(200))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data.task.id").value(700))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data.pretaskmain.name").value("主生产计划B"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data.pretaskmain.list_pretasks.length()").value(2))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data.pretaskmain.list_pretasks[0].name").value("子计划一"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.data.pretaskmain.list_pretasks[1].name").value("子计划二"));
    }

    // ------------------------------------------------------------------
    // 辅助方法
    // ------------------------------------------------------------------

    private static void login(int enterpriseId) {
        User user = new User();
        user.setEnterpriseId(enterpriseId);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null));
    }

    private static InventoryFlow flow(long id, Integer type, Long itemId) {
        InventoryFlow flow = new InventoryFlow();
        flow.setId(id);
        flow.setType(type);
        flow.setItemId(itemId);
        flow.setEnterpriseId(ENTERPRISE_ID);
        return flow;
    }

    private static OrderItemSale saleItem(long id, long orderId, int enterpriseId) {
        OrderItemSale saleItem = new OrderItemSale();
        saleItem.setId(id);
        saleItem.setOrderId(orderId);
        saleItem.setEnterpriseId(enterpriseId);
        return saleItem;
    }

    private static Pretask childPretask(long id, long ptmId, String name) {
        Pretask pretask = new Pretask();
        pretask.setId(id);
        pretask.setPtmId(ptmId);
        pretask.setName(name);
        pretask.setEnterpriseId(ENTERPRISE_ID);
        pretask.setGoodsName("部件A");
        pretask.setUnit("袋");
        pretask.setCount(new BigDecimal("10.00"));
        return pretask;
    }

    private static Task task(long id, Long ptId, Long ptmId, int enterpriseId) {
        Task task = new Task();
        task.setId(id);
        task.setEnterpriseId(enterpriseId);
        task.setPtId(ptId);
        task.setPtmId(ptmId);
        task.setGoodsName("部件A");
        task.setSpec("1kg/袋");
        task.setUnit("袋");
        task.setTaskCount(new BigDecimal("50.00"));
        task.setProducedCount(new BigDecimal("20.00"));
        task.setInboundCount(BigDecimal.ZERO);
        return task;
    }
}
