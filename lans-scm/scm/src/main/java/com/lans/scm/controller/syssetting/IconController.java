package com.lans.scm.controller.syssetting;


import cn.hutool.core.util.ObjUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.SysIcon;
import com.lans.scm.service.SysIconService;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("icon")
public class IconController {
    @Autowired
    SysIconService iconService;

    @GetMapping("/page")
    public Result page(
            @RequestParam(name = "currentPage",defaultValue = "1") Long currentPage,
            @RequestParam(name = "pageSize",defaultValue = "10") Long pageSize){

        QueryWrapper<SysIcon> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("updateTime");
        return Result.success(iconService.page(new Page<>(currentPage, pageSize), wrapper));
    }

    @PostMapping("/saveOrUpdate")
    public Result saveOrUpdate(@RequestBody SysIcon icon){
        return Result.success(iconService.saveOrUpdate(icon));
    }

    @GetMapping("/getIconList")
    public Result getIconList(){
        return Result.success(iconService.list());
    }
    @PostMapping("/delById")
    public Result delById(@RequestBody SysIcon icon){
        return Result.success(iconService.removeById(icon.getId()));
    }
    @PostMapping("/removeBatchByIds")
    public Result removeBatchByIds(@RequestBody List<Long> ids) {
        return Result.success(iconService.removeBatchByIds(ids));
    }
}
