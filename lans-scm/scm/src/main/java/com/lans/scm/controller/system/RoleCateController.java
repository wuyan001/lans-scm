package com.lans.scm.controller.system;

import com.lans.scm.bean.Rolecate;
import com.lans.scm.service.RolecateService;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("roleCate")
public class RoleCateController {
    @Autowired
    RolecateService rolecateService;


    @GetMapping("/list")
    public Result list(){
        return Result.success(rolecateService.list());
    }


    @PostMapping("/saveOrUpdate")
    public Result saveOrUpdate(@RequestBody Rolecate rolecate){
        rolecateService.saveOrUpdate(rolecate);
        return Result.success();
    }
}















