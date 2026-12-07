package com.lans.scm.controller.task;


import cn.hutool.core.lang.Pair;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.Pretask;
import com.lans.scm.bean.PretaskbomItem;
import com.lans.scm.bean.Pretaskmain;
import com.lans.scm.bean.Task;
import com.lans.scm.service.PretaskService;
import com.lans.scm.service.PretaskbomItemService;
import com.lans.scm.service.PretaskmainService;
import com.lans.scm.service.TaskService;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import io.micrometer.common.util.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/pretaskmain")
public class PretaskMainController {
    @Autowired
    PretaskmainService pretaskmainService;
    @Autowired
    PretaskService pretaskService;
    @Autowired
    PretaskbomItemService pretaskbomItemService;
    @Autowired
    TaskService taskService;

    @PostMapping("/addPretaskMain")
    @Transactional(rollbackFor = Exception.class)
    public Result addPretaskMain(@RequestBody Pretaskmain pretaskmain) {
        List<Pretask> list_pretasks = pretaskmain.getList_pretasks();
        // 拼接 pretaskIds（过滤 null）
        String pretaskIds = list_pretasks.stream()
                .map(Pretask::getId)
                .map(String::valueOf)
                .collect(Collectors.joining(","));
        // 拼接 orderSaleIds（过滤 null 或空）
//        String orderSaleIds = list_pretasks.stream()
//                .map(Pretask::getOrderSaleIds)
//                .filter(StringUtils::isNotEmpty)
//                .distinct()
//                .collect(Collectors.joining(","));
//
//        // 拼接 orderItemSaleIds（过滤 null 或空）
//        String orderItemSaleIds = list_pretasks.stream()
//                .map(Pretask::getOrderItemSaleIds)
//                .filter(StringUtils::isNotEmpty)
//                .distinct()
//                .collect(Collectors.joining(","));

        Pair<String, String> pairSaleRelaitonIds = pretaskService.getPairSaleRelaitonIds(list_pretasks);
        String orderSaleIds = pairSaleRelaitonIds.getKey();
        String orderItemSaleIds = pairSaleRelaitonIds.getValue();

        BigDecimal count = list_pretasks.stream().map(Pretask::getCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
//        BigDecimal count_zy = list_pretasks.stream().map(Pretask::getZyCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);

        pretaskmain.setCount(count);

        //pretaskmain更新
        int enterPriseId = LansTools.getEnterPriseId();
        String code = "PTM" + DateUtils.get_hms();
        pretaskmain.setCode(code);

        if (!orderSaleIds.isEmpty()){
            //设置关联属性
            pretaskmain.setOrderSaleIds(orderSaleIds);
            pretaskmain.setOrderItemSaleIds(orderItemSaleIds);
        }

        pretaskmain.setPretaskIds(pretaskIds);
        pretaskmain.setEnterpriseId(enterPriseId);
        pretaskmainService.save(pretaskmain);

//        List<Long> list_pretask_ids = pretaskmain.getList_pretasks().stream().map(Pretask::getId).toList();
        //更新pretask中的mainId
        pretaskService.lambdaUpdate()
                .set(Pretask::getPtmId, pretaskmain.getId())
                .inSql(Pretask::getId, pretaskIds).update();
//                .in(Pretask::getId, list_pretask_ids).update();

        //更新pretaskbomitem中的ptmId
        pretaskbomItemService.lambdaUpdate()
                .set(PretaskbomItem::getPtmId, pretaskmain.getId())
                .inSql(PretaskbomItem::getPtId, pretaskIds).update();
//                .in(PretaskbomItem::getPtId, list_pretask_ids).update();
        return Result.success();

    }

    @GetMapping("/listPage")
    public Result listPage(LocalDate startTime, LocalDate endTime, int currentPage, int pageSize) {
        int enterPriseId = LansTools.getEnterPriseId();
        Page<Pretaskmain> page = pretaskmainService.lambdaQuery()
                .between(Pretaskmain::getCreateTime, startTime, endTime)
                .eq(Pretaskmain::getEnterpriseId, enterPriseId)
                .orderByDesc(Pretaskmain::getCreateTime)
                .page(new Page<>(currentPage, pageSize));

//        LambdaQueryWrapper<Pretaskmain> queryWrapper = new LambdaQueryWrapper<Pretaskmain>().eq(Pretaskmain::getEnterpriseId, enterPriseId).between(Pretaskmain::getCreateTime, startTime, endTime);
//        Page<Pretaskmain> page1 = pretaskmainService.page(new Page<>(currentPage, pageSize), queryWrapper);

        //1.获取关联的子单据
        page.getRecords().forEach(pretaskmain -> {
            List<Pretask> list_pretask = pretaskService.lambdaQuery().eq(Pretask::getPtmId, pretaskmain.getId()).list();
            pretaskmain.setList_pretasks(list_pretask);
//            BigDecimal total_count = list_pretask.stream().map(Pretask::getCount).reduce(BigDecimal::add).orElse(BigDecimal.ZERO);
//            pretaskmain.setCount(total_count);
        });
        return Result.success(page);
    }

    @PostMapping("/updatePretaskMain")
    public Result updatePretaskMain(@RequestBody Pretaskmain pretaskmain) {
        //只更新名称和备注
        boolean update = pretaskmainService.lambdaUpdate()
                .set(Pretaskmain::getName, pretaskmain.getName())
                .set(Pretaskmain::getPs, pretaskmain.getPs())
                .eq(Pretaskmain::getId, pretaskmain.getId())
                .update();
        return Result.success();

    }

    @PostMapping("/updateUrgentLevel")
    @Transactional(rollbackFor = Exception.class)
    public Result updateUrgentLevel(@RequestParam("urgentLevel") int urgentLevel, @RequestBody List<Long> list_pretaskmain_ids) {
        pretaskmainService.lambdaUpdate()
                .set(Pretaskmain::getUrgentLevel, urgentLevel)
                .in(Pretaskmain::getId, list_pretaskmain_ids)
                .update();
        //同时将pretask的紧急程度也调整为pretaskmain的程度
        pretaskService.lambdaUpdate()
                .set(Pretask::getUrgentLevel, urgentLevel)
                .in(Pretask::getPtmId, list_pretaskmain_ids)
                .update();

        taskService.lambdaUpdate()
                .set(Task::getUrgentLevel, urgentLevel)
                .in(Task::getPtmId, list_pretaskmain_ids)
                .update();
        return Result.success();
    }

    @PostMapping("/deleteMainTaskByIds")
    @Transactional(rollbackFor = Exception.class)
    public Result deleteMainTaskByIds(@RequestBody List<Long> list_ids) {
        boolean remove = pretaskmainService.lambdaUpdate().in(Pretaskmain::getId, list_ids).remove();
        //释放reptask中的mainId
        boolean update = pretaskService.lambdaUpdate().set(Pretask::getPtmId, null).in(Pretask::getPtmId, list_ids).update();
        return Result.success();
    }

    @GetMapping("/getById")
    public Result getById(Long id) {
        Pretaskmain pretaskmain = pretaskmainService.getById(id);
        return Result.success(pretaskmain);
    }
}






























