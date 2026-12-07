package com.lans.scm.service;

import com.lans.scm.bean.TaskSerialProduct;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
* @author lsg
* @description 针对表【task_serial_product】的数据库操作Service
* @createDate 2026-02-10 18:25:00
*/
public interface TaskSerialProductService extends IService<TaskSerialProduct> {

    public void updateOutTypes(List<Long> list_serial_product_ids, int outType);
}
