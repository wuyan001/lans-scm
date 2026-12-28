package com.lans.scm.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.mapper.*;
import com.lans.scm.service.ServiceOrderService;
import com.lans.scm.servicedesk.*;
import com.lans.scm.servicedesk.dto.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

import static com.lans.scm.servicedesk.ServiceText.LONG;

@Service
@Transactional
public class ServiceOrderServiceImpl implements ServiceOrderService {
    private static final BigDecimal MAX_FEE = new BigDecimal("9999999999.99");

    @Autowired
    ServicePermissionGuard guard;
    @Autowired
    ServiceOrderTransitions transitions;
    @Autowired
    ServiceSerialLookup serialLookup;
    @Autowired
    ServiceOrderMapper orderMapper;
    @Autowired
    ServiceRecordMapper recordMapper;
    @Autowired
    ServiceOrderDocMapper docMapper;
    @Autowired
    ServiceDictMapper dictMapper;
    @Autowired
    CustomerMapper customerMapper;
    @Autowired
    UserMapper userMapper;

    @Override
    public long create(OrderForm form) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        ServiceOrder order = new ServiceOrder();
        order.setStatus(ServiceOrderStateMachine.check(ServiceAction.CREATE, null, actor, null));
        applyInfo(order, form, actor);
        resolveSerial(order, form, actor);
        List<String> images = ServiceImageValidator.validate(form.images());
        AssignRequest assign = form.assign();
        User assignee = null;
        String assignContent = null;
        if (assign != null && assign.assigneeId() != null
                && !Objects.equals(assign.assigneeId(), actor.userId())) {
            assignee = requireAssignee(assign.assigneeId(), actor);
            assignContent = ServiceText.optional(assign.content(), "说明", LONG);
        }

        LocalDateTime now = ServiceClock.now();
        order.setEnterpriseId(actor.enterpriseId());
        order.setCreatorId(actor.userId());
        order.setAssigneeId(assignee == null ? actor.userId() : assignee.getId());
        order.setAssigneeName(assignee == null ? actor.name() : assignee.getNickname());
        order.setVersion(0);
        order.setCreateTime(now);
        order.setCreateBy(actor.name());
        order.setUpdateTime(now);
        order.setUpdateBy(actor.name());
        orderMapper.insert(order);
        transitions.addRecord(order, ServiceAction.CREATE, actor, order.getProblem(), images, r -> {
        });
        if (assignee != null) {
            String change = "责任人：" + actor.name() + " → " + assignee.getNickname();
            transitions.addRecord(order, ServiceAction.ASSIGN, actor,
                    assignContent == null ? change : change + "\n" + assignContent, List.of(), r -> {
                    });
        }
        return order.getId();
    }

    @Override
    public boolean updateInfo(OrderForm form) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        var transition = transitions.begin(ServiceAction.UPDATE_INFO, form, actor, null);
        ServiceOrder before = transition.before();
        ServiceOrder after = transition.after();
        applyInfo(after, form, actor);
        // 机器号没变就保留原来匹配到的货品,避免生产库里后来出现同号时被清掉;
        // 之前没关联到货品档案的,保存时再按统一后的机器号补一次关联
        if (!Objects.equals(before.getSerialCode(), after.getSerialCode())) {
            resolveSerial(after, form, actor);
        } else if (before.getSerialProductId() == null) {
            String goodsName = ServiceText.optional(form.goodsName(), "货品名称", 255);
            after.setGoodsName(goodsName);
            if (StrUtil.isNotBlank(form.serialCode()) && after.getSerialCode() != null) {
                TaskSerialProduct product = serialLookup.findUnique(form.serialCode(), after.getSerialCode(),
                        actor.enterpriseId());
                if (product != null) {
                    after.setSerialProductId(product.getId());
                    if (StrUtil.isBlank(goodsName)) {
                        after.setGoodsName(product.getGoodsName());
                    }
                }
            }
        }
        boolean serialLinked = before.getSerialProductId() == null && after.getSerialProductId() != null;

        ServiceFieldDiff diff = new ServiceFieldDiff()
                .add("客户", before.getCustomerName(), after.getCustomerName())
                .add("客户档案", archiveLabel(before), archiveLabel(after))
                .add("联系人", before.getLinkman(), after.getLinkman())
                .add("联系电话", before.getLinkphone(), after.getLinkphone())
                .add("机器号", before.getSerialCode(), after.getSerialCode())
                .add("货品", before.getGoodsName(), after.getGoodsName())
                .add("服务类型", before.getServiceType().label, after.getServiceType().label)
                .add("问题", before.getProblem(), after.getProblem());
        if (diff.isEmpty() && !serialLinked) {
            return false;
        }
        transitions.commit(transition);
        transitions.addRecord(transition, diff.toString());
        return true;
    }

    @Override
    public long assign(AssignRequest request) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        var transition = transitions.begin(ServiceAction.ASSIGN, request, actor, null);
        if (Objects.equals(transition.before().getAssigneeId(), request.assigneeId())) {
            throw new ServiceDomainException("该工单当前已由该员工负责");
        }
        User user = requireAssignee(request.assigneeId(), actor);
        ServiceOrder after = transition.after();
        after.setAssigneeId(user.getId());
        after.setAssigneeName(user.getNickname());
        String content = ServiceText.optional(request.content(), "说明", LONG);
        transitions.commit(transition);
        String change = "责任人：" + transition.before().getAssigneeName() + " → " + user.getNickname();
        transitions.addRecord(transition, content == null ? change : change + "\n" + content);
        return after.getId();
    }

    @Override
    public long process(ProcessRequest request) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        var transition = transitions.begin(ServiceAction.PROCESS, request, actor, null);
        String content = ServiceText.required(request.content(), "处理内容", LONG);
        List<String> images = ServiceImageValidator.validate(request.images());
        transitions.commit(transition);
        transitions.addRecord(transition.after(), ServiceAction.PROCESS, actor, content, images, r -> {
        });
        return request.id();
    }

    @Override
    public long changeMeasure(MeasureRequest request) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        var transition = transitions.begin(ServiceAction.CHANGE_MEASURE, request, actor, null);
        ServiceDict measure = request.measureId() == null ? null : dictMapper.selectOne(
                new LambdaQueryWrapper<ServiceDict>()
                        .eq(ServiceDict::getId, request.measureId())
                        .eq(ServiceDict::getEnterpriseId, actor.enterpriseId())
                        .eq(ServiceDict::getType, ServiceDictType.MEASURE)
                        .eq(ServiceDict::isEnabled, true));
        if (measure == null) {
            throw new ServiceDomainException("请选择启用中的处理对策");
        }
        if (Objects.equals(transition.before().getMeasureId(), request.measureId())) {
            if (measure.isNeedShip() || measure.isNeedReturn()) {
                throw new ServiceDomainException("当前已是该对策，如需再次办理请使用「再来一轮」");
            }
            throw new ServiceDomainException("当前已是该处理对策");
        }
        ServiceOrder after = transition.after();
        after.setMeasureId(measure.getId());
        after.setMeasureName(measure.getName());
        after.setNeedShip(measure.isNeedShip());
        after.setNeedReturn(measure.isNeedReturn());
        if (measure.isNeedShip()) {
            startShipRound(after, request.dueDate());
        }
        if (measure.isNeedReturn()) {
            startReturnRound(after);
        }
        String content = ServiceText.optional(request.content(), "说明", LONG);
        transitions.commit(transition);

        String change = "处理对策：" + StrUtil.blankToDefault(transition.before().getMeasureName(), "（未选）")
                + " → " + measure.getName();
        String text = content == null ? change : change + "\n" + content;
        if (measure.isNeedReturn()) {
            // 一条记录只描述一类物流:两类都要时,寄件另记一条
            transitions.addRecord(transition, text, r -> returnRound(r, after));
            if (measure.isNeedShip()) {
                transitions.addRecord(after, ServiceAction.NEW_ROUND, actor, null, List.of(), r -> shipRound(r, after));
            }
        } else if (measure.isNeedShip()) {
            transitions.addRecord(transition, text, r -> shipRound(r, after));
        } else {
            transitions.addRecord(transition, text);
        }
        return after.getId();
    }

    @Override
    public long ship(ShipRequest request) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        var transition = transitions.begin(ServiceAction.SHIP, request, actor, null);
        String trackingNo = trackingNo(request.trackingNo(), request.noExpress());
        LocalDateTime now = ServiceClock.now();
        LocalDateTime occurTime = occurTimeOrNow(request.occurTime(), now);
        ServiceOrder after = transition.after();
        after.setShipNo(trackingNo);
        after.setShippedTime(occurTime);
        String content = ServiceText.optional(request.content(), "说明", LONG);
        transitions.commit(transition);
        transitions.addRecord(transition, content, r -> {
            shipRound(r, after);
            r.setTrackingNo(trackingNo);
            r.setOccurTime(occurTime);
        });
        return after.getId();
    }

    @Override
    public long returnNode(ReturnNodeRequest request) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        var transition = transitions.begin(ServiceAction.RETURN_NODE, request, actor, null);
        ServiceReturnNode node = request.node();
        if (node == null) {
            throw new ServiceDomainException("请选择返厂节点");
        }
        ServiceOrder after = transition.after();
        List<ServiceRecord> history = recordMapper.selectList(new LambdaQueryWrapper<ServiceRecord>()
                .eq(ServiceRecord::getEnterpriseId, actor.enterpriseId())
                .eq(ServiceRecord::getOrderId, after.getId())
                .isNotNull(ServiceRecord::getNode));
        LocalDateTime now = ServiceClock.now();
        LocalDateTime occurTime = occurTimeOrNow(request.occurTime(), now);
        boolean advance = ServiceReturnTimeline.of(history, after.getReturnRound())
                .checkRegistration(after.getReturnNode(), node, occurTime, now);

        String trackingNo = switch (node) {
            case TRANSIT -> ServiceText.required(request.trackingNo(), "客户寄出的快递单号", 64);
            case SENT -> trackingNo(request.trackingNo(), request.noExpress());
            case WAITING, RECEIVED, REPAIRED -> null;
        };
        if (node == ServiceReturnNode.TRANSIT) {
            after.setReturnInNo(trackingNo);
        } else if (node == ServiceReturnNode.SENT) {
            after.setReturnOutNo(trackingNo);
        }
        if (advance) {
            after.setReturnNode(node);
        }
        if (after.getReturnNode() == node) {
            after.setReturnNodeTime(occurTime);
        }
        String content = ServiceText.optional(request.content(), "说明", LONG);
        List<String> images = ServiceImageValidator.validate(request.images());
        transitions.commit(transition);
        transitions.addRecord(after, ServiceAction.RETURN_NODE, actor, content, images, r -> {
            r.setRound(after.getReturnRound());
            r.setNode(node);
            r.setTrackingNo(trackingNo);
            r.setOccurTime(occurTime);
        });
        return after.getId();
    }

    @Override
    public long newRound(RoundRequest request) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        LogisticsKind kind = requireKind(request);
        var transition = transitions.begin(ServiceAction.NEW_ROUND, request, actor, kind);
        ServiceOrder after = transition.after();
        if (kind == LogisticsKind.SHIP) {
            startShipRound(after, request.dueDate());
        } else {
            startReturnRound(after);
        }
        String content = ServiceText.optional(request.content(), "说明", LONG);
        transitions.commit(transition);
        transitions.addRecord(transition, content, r -> {
            if (kind == LogisticsKind.SHIP) {
                shipRound(r, after);
            } else {
                returnRound(r, after);
            }
        });
        return after.getId();
    }

    @Override
    public long voidRound(RoundRequest request) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        LogisticsKind kind = requireKind(request);
        var transition = transitions.begin(ServiceAction.VOID_ROUND, request, actor, kind);
        String reason = ServiceText.required(request.content(), "作废原因", LONG);
        ServiceOrder before = transition.before();
        ServiceOrder after = transition.after();
        if (kind == LogisticsKind.SHIP) {
            after.setShipDueDate(null);
            after.setShipNo(null);
            after.setShippedTime(null);
        } else {
            after.setReturnNode(null);
            after.setReturnInNo(null);
            after.setReturnOutNo(null);
            after.setReturnNodeTime(null);
        }
        transitions.commit(transition);
        transitions.addRecord(transition, reason, r -> {
            if (kind == LogisticsKind.SHIP) {
                shipRound(r, before);
                r.setTrackingNo(before.getShipNo());
            } else {
                r.setRound(before.getReturnRound());
                r.setNode(before.getReturnNode());
            }
        });
        return after.getId();
    }

    @Override
    public long finish(NoteRequest request) {
        return changeStatus(ServiceAction.FINISH, request);
    }

    @Override
    public long reopen(NoteRequest request) {
        return changeStatus(ServiceAction.REOPEN, request);
    }

    private long changeStatus(ServiceAction action, NoteRequest request) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        var transition = transitions.begin(action, request, actor, null);
        String content = ServiceText.optional(request.content(), "说明", LONG);
        transitions.commit(transition);
        transitions.addRecord(transition, content);
        return request.id();
    }

    @Override
    public long saveSummary(SummaryRequest request) {
        return summarize(ServiceAction.SUMMARY, request);
    }

    @Override
    public long close(SummaryRequest request) {
        return summarize(ServiceAction.CLOSE, request);
    }

    private long summarize(ServiceAction action, SummaryRequest request) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        var transition = transitions.begin(action, request, actor, null);
        ServiceOrder after = transition.after();
        after.setFaultCause(ServiceText.optional(request.faultCause(), "故障原因", LONG));
        after.setSummary(ServiceText.optional(request.summary(), "总结", LONG));
        if (request.tagId() == null) {
            after.setTagId(null);
            after.setTagName(null);
        } else {
            applyTag(after, request.tagId(), actor);
        }
        applyStats(after, request.statQuality(), request.statTraining(), request.statCalibration(), request.statRepair());
        after.setWarranty(request.warranty());
        after.setFeeAmount(checkFee(request.feeAmount()));
        after.setFeeRemark(ServiceText.optional(request.feeRemark(), "费用说明", 255));
        if (action == ServiceAction.CLOSE) {
            if (after.getSummary() == null) {
                throw new ServiceDomainException("请填写总结");
            }
            if (after.getTagId() == null) {
                throw new ServiceDomainException("请选择问题标签");
            }
            after.setCloseTime(ServiceClock.now());
        }
        transitions.commit(transition);
        transitions.addRecord(transition, after.getSummary());
        return after.getId();
    }

    @Override
    public long correct(CorrectRequest request) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        var transition = transitions.begin(ServiceAction.CORRECT, request, actor, null);
        CorrectRequest.Amend amend = request.amend();
        if (amend != null && !actor.admin()) {
            throw new ServiceDomainException("只有管理员可以更正故障原因、总结、保修和费用");
        }
        String reason = ServiceText.required(request.content(), "更正原因", LONG);
        List<String> images = ServiceImageValidator.validate(request.images());
        ServiceOrder before = transition.before();
        ServiceOrder after = transition.after();
        if (request.tagId() != null && !request.tagId().equals(before.getTagId())) {
            applyTag(after, request.tagId(), actor);
        }
        applyStats(after, request.statQuality(), request.statTraining(), request.statCalibration(), request.statRepair());
        if (amend != null) {
            after.setFaultCause(ServiceText.optional(amend.faultCause(), "故障原因", LONG));
            after.setSummary(ServiceText.required(amend.summary(), "总结", LONG));
            after.setWarranty(amend.warranty());
            after.setFeeAmount(checkFee(amend.feeAmount()));
            after.setFeeRemark(ServiceText.optional(amend.feeRemark(), "费用说明", 255));
        }
        ServiceFieldDiff diff = new ServiceFieldDiff()
                .add("问题标签", before.getTagName(), after.getTagName())
                .add("质量问题", before.isStatQuality(), after.isStatQuality())
                .add("培训问题", before.isStatTraining(), after.isStatTraining())
                .add("需要校准", before.isStatCalibration(), after.isStatCalibration())
                .add("需要维修", before.isStatRepair(), after.isStatRepair());
        if (amend != null) {
            diff.add("故障原因", before.getFaultCause(), after.getFaultCause())
                    .add("总结", before.getSummary(), after.getSummary())
                    .add("保修", warrantyLabel(before), warrantyLabel(after))
                    .add("费用", feeText(before.getFeeAmount()), feeText(after.getFeeAmount()))
                    .add("费用说明", before.getFeeRemark(), after.getFeeRemark());
        }
        transitions.commit(transition);
        transitions.addRecord(after, ServiceAction.CORRECT, actor,
                diff.isEmpty() ? reason : reason + "\n" + diff.toJson(), images, r -> {
                });
        return after.getId();
    }

    @Override
    public long voidOrder(NoteRequest request) {
        ServiceActor actor = guard.require(ServiceMenu.ORDER);
        var transition = transitions.begin(ServiceAction.VOID_ORDER, request, actor, null);
        String reason = ServiceText.required(request.content(), "作废原因", LONG);
        // 并发关联单据会先改工单版本号,下面的 commit 会失败
        if (docMapper.selectCount(new LambdaQueryWrapper<ServiceOrderDoc>()
                .eq(ServiceOrderDoc::getEnterpriseId, actor.enterpriseId())
                .eq(ServiceOrderDoc::getOrderId, request.id())
                .eq(ServiceOrderDoc::isRevoked, false)) > 0) {
            throw new ServiceDomainException("请先撤销关联单据，才能作废工单");
        }
        transitions.commit(transition);
        transitions.addRecord(transition, reason);
        return request.id();
    }

    /**
     * 客户、联系人、机器号、服务类型、问题
     */
    private void applyInfo(ServiceOrder order, OrderForm form, ServiceActor actor) {
        if (form.customerId() != null) {
            if (form.customerId() <= 0) {
                throw new ServiceDomainException("客户不存在");
            }
            Customer customer = customerMapper.selectOne(new LambdaQueryWrapper<Customer>()
                    .select(Customer::getId, Customer::getName)
                    .eq(Customer::getId, form.customerId())
                    .eq(Customer::getEnterpriseId, actor.enterpriseId()));
            if (customer == null) {
                throw new ServiceDomainException("客户不存在");
            }
            order.setCustomerId(customer.getId());
            order.setCustomerName(customer.getName());
        } else {
            order.setCustomerId(null);
            order.setCustomerName(ServiceText.required(form.customerName(), "客户", 255));
        }
        order.setLinkman(ServiceText.optional(form.linkman(), "联系人", 100));
        order.setLinkphone(ServiceText.optional(form.linkphone(), "联系电话", 50));
        String serialCode = ServiceSerialNormalizer.normalize(form.serialCode());
        order.setSerialCode(ServiceText.optional(serialCode, "机器号", 128));
        if (form.serviceType() == null) {
            throw new ServiceDomainException("请选择服务类型");
        }
        order.setServiceType(form.serviceType());
        order.setProblem(ServiceText.required(form.problem(), "问题", LONG));
    }

    private void resolveSerial(ServiceOrder order, OrderForm form, ServiceActor actor) {
        TaskSerialProduct product = order.getSerialCode() == null ? null
                : serialLookup.findUnique(form.serialCode(), order.getSerialCode(), actor.enterpriseId());
        if (product != null) {
            order.setSerialProductId(product.getId());
            order.setGoodsName(product.getGoodsName());
        } else {
            order.setSerialProductId(null);
            order.setGoodsName(ServiceText.optional(form.goodsName(), "货品名称", 255));
        }
    }

    private static String archiveLabel(ServiceOrder order) {
        return order.getCustomerId() == null ? "未关联" : "已关联 #" + order.getCustomerId();
    }

    private static String warrantyLabel(ServiceOrder order) {
        return order.getWarranty() == null ? null : order.getWarranty().label;
    }

    /**库里读出来带两位小数,请求里未必带,统一后再比较*/
    private static String feeText(BigDecimal fee) {
        return fee == null ? null : fee.setScale(2, RoundingMode.UNNECESSARY).toPlainString();
    }

    private void applyTag(ServiceOrder order, long tagId, ServiceActor actor) {
        ServiceTagTree tree = new ServiceTagTree(dictMapper.selectList(new LambdaQueryWrapper<ServiceDict>()
                .eq(ServiceDict::getEnterpriseId, actor.enterpriseId())
                .eq(ServiceDict::getType, ServiceDictType.TAG)));
        order.setTagName(tree.selectablePath(tagId));
        order.setTagId(tagId);
    }

    private static void applyStats(ServiceOrder order, Boolean quality, Boolean training,
                                   Boolean calibration, Boolean repair) {
        if (quality != null) {
            order.setStatQuality(quality);
        }
        if (training != null) {
            order.setStatTraining(training);
        }
        if (calibration != null) {
            order.setStatCalibration(calibration);
        }
        if (repair != null) {
            order.setStatRepair(repair);
        }
    }

    private static BigDecimal checkFee(BigDecimal fee) {
        if (fee != null && (fee.signum() < 0 || fee.compareTo(MAX_FEE) > 0 || fee.stripTrailingZeros().scale() > 2)) {
            throw new ServiceDomainException("费用金额须是不超过两位小数的非负数");
        }
        return fee;
    }

    private static LogisticsKind requireKind(RoundRequest request) {
        if (request.type() == null) {
            throw new ServiceDomainException("请指定寄件或返厂");
        }
        return request.type();
    }

    private static void startShipRound(ServiceOrder order, LocalDate dueDate) {
        if (dueDate == null) {
            throw new ServiceDomainException("请填写要求寄出日期");
        }
        order.setShipRound(order.getShipRound() + 1);
        order.setShipDueDate(dueDate);
        order.setShipNo(null);
        order.setShippedTime(null);
    }

    /**
     * 转入返厂时自动勾上"需要维修",责任人总结时可以改
     */
    private static void startReturnRound(ServiceOrder order) {
        order.setReturnRound(order.getReturnRound() + 1);
        order.setReturnNode(ServiceReturnNode.WAITING);
        order.setReturnNodeTime(ServiceClock.now());
        order.setReturnInNo(null);
        order.setReturnOutNo(null);
        order.setStatRepair(true);
    }

    private static void shipRound(ServiceRecord record, ServiceOrder order) {
        record.setRound(order.getShipRound());
        record.setDueDate(order.getShipDueDate());
    }

    private static void returnRound(ServiceRecord record, ServiceOrder order) {
        record.setRound(order.getReturnRound());
        record.setNode(order.getReturnNode());
        record.setOccurTime(order.getReturnNodeTime());
    }

    private static String trackingNo(String value, Boolean noExpress) {
        if (Boolean.TRUE.equals(noExpress)) {
            return null;
        }
        String trackingNo = ServiceText.optional(value, "快递单号", 64);
        if (trackingNo == null) {
            throw new ServiceDomainException("请填写快递单号，或勾选不走快递");
        }
        return trackingNo;
    }

    private User requireAssignee(Integer id, ServiceActor actor) {
        User user = id == null ? null : userMapper.selectById(id);
        if (user == null || user.getEnterpriseId() != actor.enterpriseId()
                || user.getDeleteStatus() != 0 || !user.isEnabled()) {
            throw new ServiceDomainException("请选择本企业在职的责任人");
        }
        if (!guard.userHasMenu(user.getId(), actor.enterpriseId(), ServiceMenu.ORDER)) {
            throw new ServiceDomainException("接手人没有服务工单权限");
        }
        return user;
    }

    private static LocalDateTime occurTimeOrNow(LocalDateTime occurTime, LocalDateTime now) {
        if (occurTime == null) {
            return now;
        }
        LocalDateTime truncated = occurTime.truncatedTo(ChronoUnit.SECONDS);
        if (truncated.isAfter(now)) {
            if (truncated.isAfter(now.plusMinutes(2))) {
                throw new ServiceDomainException("发生时间不能晚于当前时间");
            }
            return now;
        }
        return truncated;
    }
}
