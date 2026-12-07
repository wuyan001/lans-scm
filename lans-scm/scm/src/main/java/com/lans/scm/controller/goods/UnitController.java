package com.lans.scm.controller.goods;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.Unit;
import com.lans.scm.service.UnitService;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Slf4j
@RequestMapping("unit")
public class UnitController {
    @Autowired
    UnitService unitService;

    @GetMapping(value = "list")
    public Result list() {
//        List<Unit> list = unitService.list();
        List<Unit> list = unitService.list(new QueryWrapper<Unit>().eq("editable", 0).or().eq("enterpriseId", LansTools.getEnterPriseId()));
        list.forEach(item -> {
            if (item.getParentId() != 0) {
                Unit parent_unit = unitService.getOne(new QueryWrapper<Unit>().eq("id", item.getParentId()));
                item.setWd(parent_unit.getName());
            } else {
                item.setWd(item.getName());
            }
        });
        return Result.success(list);
    }

    @PostMapping("/saveOrUpdate")
    public Result saveOrUpdate(@RequestBody Unit unit) {
        try {
            unit.setEnterpriseId(LansTools.getEnterPriseId());
            int parentId = unitService.findIdByName(unit.getWd());
            unit.setParentId(parentId);
            unit.setEditable(true);
            unitService.saveOrUpdate(unit);
        } catch (DuplicateKeyException e) {
            return Result.error(unit.getName() + "无需重复添加");
        }
        return Result.success();
    }

    @PostMapping("delById")
    public Result delById(@RequestBody Unit unit) {
        return Result.success(unitService.removeById(unit.getId()));
    }
}
