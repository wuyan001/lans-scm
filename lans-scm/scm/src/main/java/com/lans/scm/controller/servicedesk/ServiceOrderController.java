package com.lans.scm.controller.servicedesk;

import com.lans.scm.service.ServiceOrderDocService;
import com.lans.scm.service.ServiceOrderQueryService;
import com.lans.scm.service.ServiceOrderService;
import com.lans.scm.servicedesk.ServiceDocType;
import com.lans.scm.servicedesk.dto.*;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 服务工单。权限、企业隔离和状态校验都在 service 层;修改接口返回最新详情
 */
@RestController
@RequestMapping("/serviceOrder")
public class ServiceOrderController {
    @Autowired
    ServiceOrderService orderService;
    @Autowired
    ServiceOrderQueryService queryService;
    @Autowired
    ServiceOrderDocService docService;

    @GetMapping("/page")
    public Result page(OrderPageQuery query) {
        return Result.success(queryService.page(query));
    }

    @GetMapping("/viewCounts")
    public Result viewCounts() {
        return Result.success(queryService.viewCounts());
    }

    @GetMapping("/detail")
    public Result detail(@RequestParam long id) {
        return Result.success(queryService.detail(id));
    }

    @GetMapping("/recordImages")
    public Result recordImages(@RequestParam long recordId) {
        return Result.success(queryService.recordImages(recordId));
    }

    @GetMapping("/todoCount")
    public Result todoCount() {
        return Result.success(queryService.todoCount());
    }

    @GetMapping("/serialInfo")
    public Result serialInfo(@RequestParam String serialCode) {
        return Result.success(queryService.serialInfo(serialCode));
    }

    @GetMapping("/assignees")
    public Result assignees(String keyword) {
        return Result.success(queryService.assignees(keyword));
    }

    @GetMapping("/customers")
    public Result customers(String keyword) {
        return Result.success(queryService.customers(keyword));
    }

    @GetMapping("/history")
    public Result history(String serialCode, Integer customerId, String customerName, Long excludeId) {
        return Result.success(queryService.history(serialCode, customerId, customerName, excludeId));
    }

    @PostMapping("/create")
    public Result create(@RequestBody OrderForm form) {
        return latest(orderService.create(form));
    }

    @PostMapping("/updateInfo")
    public Result updateInfo(@RequestBody OrderForm form) {
        boolean changed = orderService.updateInfo(form);
        return changed ? latest(form.id())
                : Result.success(new UnchangedDetail(true, queryService.detail(form.id())));
    }

    @PostMapping("/assign")
    public Result assign(@RequestBody AssignRequest request) {
        return latest(orderService.assign(request));
    }

    @PostMapping("/process")
    public Result process(@RequestBody ProcessRequest request) {
        return latest(orderService.process(request));
    }

    @PostMapping("/changeMeasure")
    public Result changeMeasure(@RequestBody MeasureRequest request) {
        return latest(orderService.changeMeasure(request));
    }

    @PostMapping("/ship")
    public Result ship(@RequestBody ShipRequest request) {
        return latest(orderService.ship(request));
    }

    @PostMapping("/returnNode")
    public Result returnNode(@RequestBody ReturnNodeRequest request) {
        return latest(orderService.returnNode(request));
    }

    @PostMapping("/newRound")
    public Result newRound(@RequestBody RoundRequest request) {
        return latest(orderService.newRound(request));
    }

    @PostMapping("/voidRound")
    public Result voidRound(@RequestBody RoundRequest request) {
        return latest(orderService.voidRound(request));
    }

    @PostMapping("/finish")
    public Result finish(@RequestBody NoteRequest request) {
        return latest(orderService.finish(request));
    }

    @PostMapping("/reopen")
    public Result reopen(@RequestBody NoteRequest request) {
        return latest(orderService.reopen(request));
    }

    @PostMapping("/saveSummary")
    public Result saveSummary(@RequestBody SummaryRequest request) {
        return latest(orderService.saveSummary(request));
    }

    @PostMapping("/close")
    public Result close(@RequestBody SummaryRequest request) {
        return latest(orderService.close(request));
    }

    @PostMapping("/correct")
    public Result correct(@RequestBody CorrectRequest request) {
        return latest(orderService.correct(request));
    }

    @PostMapping("/voidOrder")
    public Result voidOrder(@RequestBody NoteRequest request) {
        return latest(orderService.voidOrder(request));
    }

    @GetMapping("/searchDocs")
    public Result searchDocs(@RequestParam ServiceDocType docType, String keyword) {
        return Result.success(docService.searchDocs(docType, keyword));
    }

    @GetMapping("/docDetail")
    public Result docDetail(@RequestParam ServiceDocType docType, @RequestParam long docId) {
        return Result.success(docService.docDetail(docType, docId));
    }

    @PostMapping("/linkDoc")
    public Result linkDoc(@RequestBody LinkDocRequest request) {
        return latest(docService.link(request));
    }

    @PostMapping("/unlinkDoc")
    public Result unlinkDoc(@RequestBody UnlinkDocRequest request) {
        return latest(docService.unlink(request));
    }

    private Result latest(long orderId) {
        return Result.success(queryService.detail(orderId));
    }
}
