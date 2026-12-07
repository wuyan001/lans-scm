package com.lans.scm.config;

import cn.hutool.db.DaoTemplate;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.lans.scm.util.LansTools;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.util.Date;

@Component
public class MyBatisPlugsFieldConfig implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
//        metaObject.setValue("createTime", new Date());
        this.setFieldValByName("createTime", new Date(), metaObject);
        this.setFieldValByName("updateTime", new Date(), metaObject);
        if (LansTools.getUser() != null) {
            this.setFieldValByName("createBy", LansTools.getUserNickName(), metaObject);
            this.setFieldValByName("updateBy", LansTools.getUserNickName(), metaObject);
        }

        //后续去掉这个吧---要不创建企业---即使设置了enterpriseId--这里也会给替换掉
//        if (LansTools.getEnterPriseId() >0){
//            Integer enterpriseId = (Integer) this.getFieldValByName("enterpriseId", metaObject); // 尝试获取当前值
//            //要是不做这个判断你的话---那么手动的enterpriseId是无效的
//            if (enterpriseId ==null || enterpriseId  <=0){
//                this.setFieldValByName("enterpriseId", LansTools.getEnterPriseId(), metaObject);
//            }
//        }


    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.setFieldValByName("updateTime", new Date(), metaObject);
        if (LansTools.getUser() != null) {
            this.setFieldValByName("updateBy", LansTools.getUserNickName(), metaObject);
        }
    }
}
