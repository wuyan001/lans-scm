package com.lans.scm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.mapper.*;
import com.lans.scm.service.ServiceOrderDocService;
import com.lans.scm.service.ServiceOrderQueryService;
import com.lans.scm.service.ServiceReportService;
import com.lans.scm.servicedesk.*;
import com.lans.scm.servicedesk.dto.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class ServiceOrderQueryServiceImpl implements ServiceOrderQueryService {
    private static final int MAX_PAGE_SIZE = 100;
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int OPTION_LIMIT = 50;
    private static final int MAX_FILTER_IDS = 200;
    private static final Pattern REPORT_MONTH = Pattern.compile("\\d{4}-(0[1-9]|1[0-2])");
    private static final Set<String> REPORT_METRICS = Set.of(
            "total", "unclosed", "quality", "training", "calibration", "repair", "parts", "repairTime", "time");

    @Autowired
    ServicePermissionGuard guard;
    @Autowired
    ServiceOrderTransitions transitions;
    @Autowired
    ServiceSerialLookup serialLookup;
    @Autowired
    ServiceOrderDocService docService;
    @Autowired
    ServiceOrderMapper orderMapper;
    @Autowired
    ServiceRecordMapper recordMapper;
    @Autowired
    UserMapper userMapper;
    @Autowired
    CustomerMapper customerMapper;
    @Autowired
    ServiceReportService reportService;

    @Override
    public Page<ServiceOrder> page(OrderPageQuery query) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        LocalDate today = ServiceClock.today();
        int current = query.getCurrentPage() == null ? 1 : Math.max(1, query.getCurrentPage());
        int size = query.getPageSize() == null || query.getPageSize() < 1
                ? DEFAULT_PAGE_SIZE : Math.min(MAX_PAGE_SIZE, query.getPageSize());
        List<Long> reportDrillIds = reportDrillIds(query, actor.enterpriseId());
        if (reportDrillIds != null && reportDrillIds.isEmpty()) {
            return new Page<>(current, size, 0);
        }
        QueryWrapper<ServiceOrder> wrapper = new QueryWrapper<>();
        LambdaQueryWrapper<ServiceOrder> where = wrapper.lambda()
                .eq(ServiceOrder::getEnterpriseId, actor.enterpriseId())
                .eq(query.getStatus() != null, ServiceOrder::getStatus, query.getStatus())
                .eq(query.getServiceType() != null, ServiceOrder::getServiceType, query.getServiceType())
                .eq(query.getCustomerId() != null, ServiceOrder::getCustomerId, query.getCustomerId())
                .ge(query.getStartDate() != null, ServiceOrder::getCreateTime,
                        query.getStartDate() == null ? null : query.getStartDate().atStartOfDay())
                .lt(query.getEndDate() != null, ServiceOrder::getCreateTime,
                        query.getEndDate() == null ? null : query.getEndDate().plusDays(1).atStartOfDay());
        if (StrUtil.isNotBlank(query.getCustomer())) {
            String keyword = StrUtil.trim(query.getCustomer());
            String normalizedKeyword = ServiceSerialNormalizer.normalize(keyword);
            where.and(w -> {
                w.like(ServiceOrder::getCustomerName, keyword)
                        .or().like(ServiceOrder::getLinkman, keyword)
                        .or().like(ServiceOrder::getLinkphone, keyword);
                if (!normalizedKeyword.isEmpty()) {
                    w.or().like(ServiceOrder::getSerialCode, normalizedKeyword);
                }
            });
        }
        if (reportDrillIds != null) {
            where.in(ServiceOrder::getId, reportDrillIds);
        }
        if (StrUtil.isNotBlank(query.getIds())) {
            where.in(ServiceOrder::getId, parseIds(query.getIds()));
        }
        String serialCode = ServiceSerialNormalizer.normalize(query.getSerialCode());
        where.like(!serialCode.isEmpty(), ServiceOrder::getSerialCode, serialCode);
        if (StrUtil.isNotBlank(query.getCode())) {
            OptionalLong id = ServiceOrderCode.parseId(query.getCode());
            where.eq(ServiceOrder::getId, id.orElse(-1));
        }
        (query.getScope() == null ? ServiceOrderScope.ALL : query.getScope()).apply(where, actor, today);
        (query.getSort() == null ? ServiceOrderSort.urgent : query.getSort()).apply(wrapper, today);
        return orderMapper.selectPage(new Page<>(current, size), wrapper);
    }

    /**
     * 报表下钻:按月份和指标现算工单 id,返回 null 表示未使用该下钻参数
     */
    private List<Long> reportDrillIds(OrderPageQuery query, int enterpriseId) {
        String month = StrUtil.trim(query.getReportMonth());
        String metric = StrUtil.trim(query.getReportMetric());
        boolean hasMonth = StrUtil.isNotBlank(month);
        boolean hasMetric = StrUtil.isNotBlank(metric);
        if (!hasMonth && !hasMetric) {
            return null;
        }
        if (!hasMonth || !hasMetric || !REPORT_MONTH.matcher(month).matches()
                || !REPORT_METRICS.contains(metric)) {
            throw new ServiceDomainException("请求参数格式不正确");
        }
        YearMonth yearMonth;
        try {
            yearMonth = YearMonth.parse(month);
        } catch (DateTimeParseException e) {
            throw new ServiceDomainException("请求参数格式不正确");
        }
        MonthlyReport report = reportService.computeMonthly(enterpriseId, yearMonth);
        String key = "time".equals(metric) ? "repairTime" : metric;
        List<Long> ids = report == null || report.getDrillOrderIds() == null
                ? null : report.getDrillOrderIds().get(key);
        return ids == null ? List.of() : ids;
    }

    private static List<Long> parseIds(String ids) {
        String[] parts = ids.split(",", -1);
        if (parts.length > MAX_FILTER_IDS) {
            throw new ServiceDomainException("请求参数格式不正确");
        }
        List<Long> result = new ArrayList<>(parts.length);
        for (String part : parts) {
            String token = part.trim();
            if (token.isEmpty() || !token.matches("[0-9]+")) {
                throw new ServiceDomainException("请求参数格式不正确");
            }
            long id;
            try {
                id = Long.parseLong(token);
            } catch (NumberFormatException e) {
                throw new ServiceDomainException("请求参数格式不正确");
            }
            if (id <= 0) {
                throw new ServiceDomainException("请求参数格式不正确");
            }
            if (!result.contains(id)) {
                result.add(id);
            }
        }
        return result;
    }

    @Override
    public ViewCounts viewCounts() {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        LocalDate today = ServiceClock.today();
        return new ViewCounts(
                count(ServiceOrderScope.MINE, actor, today),
                count(ServiceOrderScope.ALL, actor, today),
                count(ServiceOrderScope.SHIP_OVERDUE, actor, today),
                count(ServiceOrderScope.RETURN_TRANSIT, actor, today),
                count(ServiceOrderScope.CLOSED, actor, today));
    }

    private long count(ServiceOrderScope scope, ServiceActor actor, LocalDate today) {
        LambdaQueryWrapper<ServiceOrder> wrapper = enterpriseOrders(actor);
        scope.apply(wrapper, actor, today);
        return orderMapper.selectCount(wrapper);
    }

    private static LambdaQueryWrapper<ServiceOrder> enterpriseOrders(ServiceActor actor) {
        return new LambdaQueryWrapper<ServiceOrder>().eq(ServiceOrder::getEnterpriseId, actor.enterpriseId());
    }

    /**不含已作废*/
    private static LambdaQueryWrapper<ServiceOrder> validOrders(ServiceActor actor) {
        return enterpriseOrders(actor).ne(ServiceOrder::getStatus, ServiceOrderStatus.VOIDED);
    }

    @Override
    public OrderDetail detail(long id) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        ServiceOrder order = transitions.load(id, actor);
        OrderDetail detail = new OrderDetail();
        detail.setOrder(order);
        detail.setRecords(recordMapper.selectList(new LambdaQueryWrapper<ServiceRecord>()
                .eq(ServiceRecord::getEnterpriseId, actor.enterpriseId())
                .eq(ServiceRecord::getOrderId, id)
                .orderByAsc(ServiceRecord::getId)));
        detail.setDocs(docService.listLinks(id, actor));
        detail.setSerialCount(order.getSerialCode() == null ? 0 : orderMapper.selectCount(validOrders(actor)
                .eq(ServiceOrder::getSerialCode, order.getSerialCode())
                .ne(ServiceOrder::getId, id)));
        detail.setCustomerCount(orderMapper.selectCount(sameCustomer(validOrders(actor),
                order.getCustomerId(), order.getCustomerName())
                .ne(ServiceOrder::getId, id)));
        detail.setCanOperate(ServiceOrderStateMachine.permits(ServiceAction.PROCESS, order, actor));
        detail.setCanAssign(ServiceOrderStateMachine.permits(ServiceAction.ASSIGN, order, actor));
        detail.setIsAdmin(actor.admin());
        return detail;
    }

    /**档案客户按 id,手填客户按名称*/
    private static LambdaQueryWrapper<ServiceOrder> sameCustomer(LambdaQueryWrapper<ServiceOrder> wrapper,
                                                                 Integer customerId, String customerName) {
        return customerId != null
                ? wrapper.eq(ServiceOrder::getCustomerId, customerId)
                : wrapper.eq(ServiceOrder::getCustomerName, customerName);
    }

    @Override
    public List<String> recordImages(long recordId) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        ServiceRecord record = recordMapper.selectOne(new LambdaQueryWrapper<ServiceRecord>()
                .eq(ServiceRecord::getId, recordId)
                .eq(ServiceRecord::getEnterpriseId, actor.enterpriseId()));
        if (record == null) {
            throw ServiceDomainException.orderNotFound();
        }
        String images = recordMapper.selectImagesByIdAndEnterprise(recordId, actor.enterpriseId());
        return images == null ? List.of() : JSON.parseArray(images, String.class);
    }

    @Override
    public long todoCount() {
        return guard.find(ServiceMenu.ORDER)
                .map(actor -> count(ServiceOrderScope.MINE, actor, ServiceClock.today()))
                .orElse(0L);
    }

    @Override
    public SerialInfo serialInfo(String serialCode) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        String normalized = ServiceSerialNormalizer.normalize(serialCode);
        if (normalized.isEmpty()) {
            return new SerialInfo(normalized, null, null, 0, List.of());
        }
        TaskSerialProduct product = serialLookup.findUnique(serialCode, normalized, actor.enterpriseId());
        List<ServiceOrder> orders = orderMapper.selectList(validOrders(actor)
                .eq(ServiceOrder::getSerialCode, normalized)
                .orderByDesc(ServiceOrder::getId));
        List<SerialInfo.OpenOrder> open = orders.stream()
                .filter(o -> o.getStatus() != ServiceOrderStatus.CLOSED)
                .map(o -> new SerialInfo.OpenOrder(o.getId(), o.getCode(), o.getStatus(), o.getAssigneeId(),
                        o.getAssigneeName(), o.getCustomerId(), o.getCustomerName(), o.getProblem()))
                .toList();
        return new SerialInfo(normalized, product == null ? null : product.getId(),
                product == null ? null : product.getGoodsName(), orders.size(), open);
    }

    @Override
    public List<UserOption> assignees(String keyword) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        String text = StrUtil.isBlank(keyword) ? null : keyword.strip();
        return userMapper.selectAssignableUsers(actor.enterpriseId(), ServiceMenu.ORDER.menuName, text, OPTION_LIMIT)
                .stream()
                .map(u -> new UserOption(u.getId(), u.getNickname(), u.getUsername()))
                .toList();
    }

    @Override
    public List<CustomerOption> customers(String keyword) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        LambdaQueryWrapper<Customer> wrapper = new LambdaQueryWrapper<Customer>()
                .select(Customer::getId, Customer::getName, Customer::getLinkman, Customer::getMobile)
                .eq(Customer::getEnterpriseId, actor.enterpriseId())
                .orderByDesc(Customer::getId)
                .last("LIMIT " + OPTION_LIMIT);
        if (StrUtil.isNotBlank(keyword)) {
            String text = keyword.strip();
            wrapper.and(w -> w.like(Customer::getName, text).or().like(Customer::getJp, text)
                    .or().like(Customer::getMobile, text).or().like(Customer::getLinkman, text));
        }
        return customerMapper.selectList(wrapper).stream()
                .map(c -> new CustomerOption(c.getId(), c.getName(), c.getLinkman(), c.getMobile()))
                .toList();
    }

    @Override
    public List<ServiceOrder> history(String serialCode, Integer customerId, String customerName, Long excludeId) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        LambdaQueryWrapper<ServiceOrder> wrapper = validOrders(actor)
                .ne(excludeId != null, ServiceOrder::getId, excludeId)
                .orderByDesc(ServiceOrder::getId)
                .last("LIMIT " + OPTION_LIMIT);
        String normalized = ServiceSerialNormalizer.normalize(serialCode);
        if (!normalized.isEmpty()) {
            wrapper.eq(ServiceOrder::getSerialCode, normalized);
        } else if (customerId != null || StrUtil.isNotBlank(customerName)) {
            sameCustomer(wrapper, customerId, StrUtil.trim(customerName));
        } else {
            return List.of();
        }
        return orderMapper.selectList(wrapper);
    }
}
