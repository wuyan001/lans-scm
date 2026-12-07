package com.lans.scm.controller.purchase;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.OrderItemState;
import com.lans.scm.common.OrderType;
import com.lans.scm.common.GoodsSourceType;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("cgTemplate")
public class CgTemplateController {
    @Autowired
    CgTemplateService templateService;
    @Autowired
    DeptService deptService;
    @Autowired
    UserService userService;
    @Autowired
    CgTemplateItemService cgTemplateItemService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    OrderItemService orderItemService;

    /**
     * 获取配送中心的采购模板
     */
    @GetMapping("/list_pszx")
    public Result list_pszx() {
        //1.获取配送中心
        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
        //2.获取对应的模板
        List<CgTemplate> list_templates = templateService.list(new QueryWrapper<CgTemplate>().eq("deptId", dept_pszx.getId()));
        //3.获取采购的名称
        list_templates.forEach(template -> {
            if (template.getCgId() != null) {
                User user = userService.getById(template.getCgId());
                template.setCgName(user.getNickname());
            }
            //查找此模板有多少详单
            long count = cgTemplateItemService.count(new QueryWrapper<CgTemplateItem>().eq("templateId", template.getId()));
            template.setCount(count + "");
        });

        return Result.success(list_templates);

    }

    /**
     * 一个采购员只能有一个采购清单(一个模板)
     */
    @PostMapping("/saveOrUpdate_pszx")
    @Transactional
    public Result saveOrUpdate_pszx(@RequestBody CgTemplate cgTemplate) {
        //校验此采购员是否还有其他模板
        CgTemplate template_cg = templateService.getOneOpt(new QueryWrapper<CgTemplate>().eq("cgId", cgTemplate.getCgId())).orElse(null);
        //修改
        if (template_cg != null) {
            //本地已经有了---不管是新增还是修改--只要不是同一个,就不能通过
            if (!Objects.equals(template_cg.getId(), cgTemplate.getId())) {
                return Result.error("此采购员已有采购清单");
            }
        }

        Dept dept_pszx = deptService.getByType(DeptType.PSZX, LansTools.getEnterPriseId()).get(0);
        cgTemplate.setDeptId(dept_pszx.getId());
        templateService.saveOrUpdate(cgTemplate);
        //更改详单中的cgId
        boolean update = cgTemplateItemService.update(new UpdateWrapper<CgTemplateItem>()
                .set("cgId", cgTemplate.getCgId())
                .eq("templateId", cgTemplate.getId()));
        return Result.success();
    }


    /**
     * templateItem--因为外键--自动删除了
     */
    @GetMapping("/delById")
    public Result delById(int templateId) {
        //详单---因为外键---自动删除了
        templateService.removeById(templateId);
        return Result.success();
    }


    /**
     * pc上配送中心获取采购清单----进行汇总--获取汇总单
     */
    @GetMapping("/listItemsFromHzOrders_pszx")
    public Result listItemsFromHzOrders_pszx(String plainTime) {
        int enterPriseId = LansTools.getEnterPriseId();
        Supplier supplier_pszx = supplierService.getPszx(enterPriseId);
        List<OrderItem> list_items = orderItemService.list(new QueryWrapper<OrderItem>()
                .like("plainTime", plainTime)
                .eq("enterpriseId", enterPriseId)
                .eq("supplierId", supplier_pszx.getId())
                .eq("goodsSource", GoodsSourceType.EXTERPURCHASE)//代送的
                .eq("state", OrderItemState.INIT)//没有分配过的
                .eq("orderType", OrderType.SG));
        //计算订单量
        List<OrderItem> list_items_hb = orderItemService.handler_hb_bygoodsid2(list_items);

        return Result.success(list_items_hb);
    }


}




















