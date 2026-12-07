package com.lans.scm.controller.customer;

import com.lans.scm.bean.*;
import com.lans.scm.service.CustomerAreService;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.PinyinHelperUtils;
import com.lans.scm.util.Result;
import com.lans.scm.util.UUIDUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/customerAre")
public class CustomerAreController {
 @Autowired
    CustomerAreService customerAreService;

    @GetMapping("/list")
    public Result list(){
        List<CustomerAre> list = customerAreService.lambdaQuery().eq(CustomerAre::getEnterpriseId, LansTools.getEnterPriseId()).list();
        return Result.success(list);
    }

    @PostMapping("/saveOrUpdate")
    public Result saveOrUpdate(@RequestBody CustomerAre customerAre){
        int enterPriseId = LansTools.getEnterPriseId();
        customerAre.setEnterpriseId(enterPriseId);
        boolean b = customerAreService.saveOrUpdate(customerAre);
        return Result.success();
    }

    @GetMapping("/delById")
    public Result delById(Long  id){
        boolean b = customerAreService.removeById(id);
        return Result.success();
    }
}
