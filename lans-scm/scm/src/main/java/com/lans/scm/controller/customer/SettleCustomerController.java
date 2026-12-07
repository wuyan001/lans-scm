package com.lans.scm.controller.customer;

import com.lans.scm.bean.SettleCustomer;
import com.lans.scm.service.CustomerService;
import com.lans.scm.service.SettleCustomerService;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/settle")
public class SettleCustomerController {
    @Autowired
    CustomerService customerService;
    @Autowired
    SettleCustomerService settleCustomerService;

    @GetMapping("/listByCustomerId")
    public Result listByCustomerId(Integer customerId){
        List<SettleCustomer> list_settle = settleCustomerService.lambdaQuery().eq(SettleCustomer::getCustomerId, customerId).list();
        list_settle.forEach(item -> {
            item.setSettleCustomerName(customerService.getById(item.getSettleCustomerId()).getName());
        });

        return Result.success(list_settle);
    }
}
