package com.lans.scm.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lans.scm.bean.TaskSerialProduct;
import com.lans.scm.common.TaskSerialOutType;
import com.lans.scm.service.TaskSerialProductService;
import com.lans.scm.mapper.TaskSerialProductMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
* @author lsg
* @description 针对表【task_serial_product】的数据库操作Service实现
* @createDate 2026-02-10 18:25:00
*/
@Service
public class TaskSerialProductServiceImpl extends ServiceImpl<TaskSerialProductMapper, TaskSerialProduct>
    implements TaskSerialProductService{

    @Override
    public void updateOutTypes(List<Long> list_serial_product_ids, int outType) {
        //将可用设置为不可用
        String param1 = ""+ outType;
        String param2 = ","+outType;
        lambdaUpdate()
                .set(TaskSerialProduct::isCanuse, false)//设置为不可用
                .setSql("outType = case when outType is null then '"+param1+"' else concat(outType,'"+param2+"') end")
                .in(TaskSerialProduct::getId, list_serial_product_ids)
                .update();
    }
}




