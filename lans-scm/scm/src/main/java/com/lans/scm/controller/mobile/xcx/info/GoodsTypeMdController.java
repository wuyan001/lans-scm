package com.lans.scm.controller.mobile.xcx.info;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.Goodstype;
import com.lans.scm.service.GoodstypeService;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("xcx/info/goodstype")
public class GoodsTypeMdController {
    @Autowired
    GoodstypeService goodstypeService;
    @GetMapping("/list")
    public Result list(int enterpriseId){
        List<Goodstype> list = goodstypeService.list(new LambdaQueryWrapper<Goodstype>()
                .eq(Goodstype::getEnterpriseId, enterpriseId)
                .eq(Goodstype::getParentId,0));

        list.forEach(item->{
            item.setList_sub(goodstypeService.list(new LambdaQueryWrapper<Goodstype>()
                    .eq(Goodstype::getParentId,item.getId())));
        });


        return  Result.success(list);
    }
}
