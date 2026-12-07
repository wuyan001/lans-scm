package com.lans.scm.controller.customer;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.PinyinHelperUtils;
import com.lans.scm.util.Result;
import com.lans.scm.util.UUIDUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/customer")
public class CustomerController {
    @Autowired
    CustomerTypeService customerTypeService;
    @Autowired
    CustomerService customerService;
    @Autowired
    DeptService deptService;

    @Autowired
    OrdersSaleService ordersSaleService;
    @Autowired
    OrderItemSaleService orderItemSaleService;
    @Autowired
    OrdersSaleOutinvService ordersSaleOutinvService;
    @Autowired
    CustomerAreService customerAreService;
    @Autowired
    SettleCustomerService settleCustomerService;

    @GetMapping("/page")
    public Result page(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                       @RequestParam(name = "pageSize", defaultValue = "10") Long pageSize,
                       String custName, String custCode, Integer custTypeId, Integer deptId) {
        LambdaQueryWrapper<Customer> queryWrapper = new LambdaQueryWrapper<Customer>()
                .eq(Customer::getEnterpriseId, LansTools.getEnterPriseId())
                .orderByDesc(Customer::getId);//倒序
        if (StrUtil.isNotEmpty(custName)) { //名称或者简拼
            String regex = "^\\w+";
            if (custName.matches(regex)) { //简拼
                queryWrapper.like(Customer::getJp, custName);
            } else {//名称
                queryWrapper.like(Customer::getName, custName);
            }
        }
        if (!StrUtil.isEmptyIfStr(custCode)) {
            queryWrapper.eq(Customer::getCode, custCode);
        }
        if (ObjectUtil.isNotEmpty(custTypeId)) {
            List<Integer> list_custTypeIds = new ArrayList<>();
            queryCustTypeId(custTypeId, list_custTypeIds);
            queryWrapper.in(Customer::getCustTypeId, list_custTypeIds);

        }
        if (deptId != null) {
            queryWrapper.eq(Customer::getDeptId, deptId);
        }
        Page<Customer> page = customerService.page(new Page<>(currentPage, pageSize), queryWrapper);
        page.getRecords().forEach(customer -> {
            //1.查找所属机构
            Dept dept = deptService.getById(customer.getDeptId());
            if (dept != null) {
                customer.setDeptName(dept.getDeptName());
            }
            //2.定义类别
            CustomerType customerType = customerTypeService.getById(customer.getCustTypeId());
            if (customerType != null) {
                customer.setCustTypeName(customerType.getName());
            }
            //3.区域名称
            CustomerAre customerAre = customerAreService.getById(customer.getCustAreId());
            if (customerAre != null) {
                customer.setAreName(customerAre.getName());
            }
        });
        return Result.success(page);
    }

    @GetMapping("/listAll")
    public Result listAll(int id) {
        int enterPriseId = LansTools.getEnterPriseId();
        LambdaQueryWrapper<Customer> queryWrapper = new LambdaQueryWrapper<Customer>().eq(Customer::getEnterpriseId, enterPriseId);
        if (id != -1) {//不能自己选择自己
            queryWrapper.ne(Customer::getId, id);
        }
        List<Customer> list = customerService.list(queryWrapper);
        return Result.success(list);
    }

    @PostMapping("/saveOrUpdate")
    @Transactional(rollbackFor = Exception.class)
    public Result saveOrUpdate(@RequestBody Customer customer) {
        int enterPriseId = LansTools.getEnterPriseId();
        //如果是修改名称----需要将销售单据上的客户名称进行同步
        boolean isUpdate = customer.getId() != null;
//        if (customer.getId() != null){
        if (isUpdate) {
            Customer customer_local = customerService.getById(customer.getId());

            //修改名称了---销售订单出库单
            if (!customer_local.getName().equals(customer.getName())) {
                //销售订单----修改名称了---销售订单---更新客户名称与结算名称
                ordersSaleService.lambdaUpdate()
                        .set(OrdersSale::getCustomerName, customer.getName())
                        .eq(OrdersSale::getEnterpriseId, enterPriseId)
                        .eq(OrdersSale::getCustomerId, customer.getId())
                        .update();
                ordersSaleService.lambdaUpdate()
                        .set(OrdersSale::getSettleCustomerName, customer.getName())
                        .eq(OrdersSale::getEnterpriseId, enterPriseId)
                        .eq(OrdersSale::getSettleCustomerId, customer.getId())
                        .update();

                //销售详单
                orderItemSaleService.lambdaUpdate()
                        .set(OrderItemSale::getCustomerName, customer.getName())
                        .eq(OrderItemSale::getEnterpriseId, enterPriseId)
                        .eq(OrderItemSale::getCustomerId, customer.getId())
                        .update();
                orderItemSaleService.lambdaUpdate()
                        .set(OrderItemSale::getSettleCustomerName, customer.getName())
                        .eq(OrderItemSale::getEnterpriseId, enterPriseId)
                        .eq(OrderItemSale::getSettleCustomerId, customer.getId())
                        .update();

                //销售出库单
                ordersSaleOutinvService.lambdaUpdate()
                        .set(OrdersSaleOutinv::getCustomerName, customer.getName())
                        .eq(OrdersSaleOutinv::getEnterpriseId, enterPriseId)
                        .eq(OrdersSaleOutinv::getCustomerId, customer.getId())
                        .update();
                ordersSaleOutinvService.lambdaUpdate()
                        .set(OrdersSaleOutinv::getSettleCustomerName, customer.getName())
                        .eq(OrdersSaleOutinv::getEnterpriseId, enterPriseId)
                        .eq(OrdersSaleOutinv::getSettleCustomerId, customer.getId())
                        .update();


            }

            if (!Objects.equals(customer_local.getCustTypeId(), customer.getCustTypeId())){
                ordersSaleService.lambdaUpdate()
                        .set(OrdersSale::getCustTypeId, customer.getCustTypeId())
                        .eq(OrdersSale::getCustomerId, customer.getId())
                        .update();
                orderItemSaleService.lambdaUpdate()
                        .set(OrderItemSale::getCustTypeId, customer.getCustTypeId())
                        .eq(OrderItemSale::getCustomerId, customer.getId())
                        .update();
            }

        }

        //编码
        String code = UUIDUtils.generateUuid(6);
        customer.setCode(code);
        customer.setEnterpriseId(enterPriseId);
        //简拼
        customer.setJp(PinyinHelperUtils.getPinYinHeadChar(customer.getName()));
        customerService.saveOrUpdate(customer);

        //结算客户----必须有自身
        boolean remove = settleCustomerService.lambdaUpdate().eq(SettleCustomer::getCustomerId, customer.getId()).remove();
        //然后再新增
        List<SettleCustomer> listCustomerSettle = customer.getList_settle_customer();
        if (listCustomerSettle.isEmpty()) {
            SettleCustomer settle = new SettleCustomer();
            settle.setCustomerId(customer.getId());
            settle.setSettleCustomerId(customer.getId());
            settleCustomerService.save(settle);
        } else {
            for (SettleCustomer settle : listCustomerSettle) {
                settle.setCustomerId(customer.getId());
                settle.setSettleCustomerId(settle.getSettleCustomerId());
                settleCustomerService.save(settle);
            }
        }
        return Result.success();
    }

    @GetMapping("/delById")
    @Transactional(rollbackFor = Exception.class)
    public Result delById(Integer id) {
        //如果有销售单--不让删除
        List<OrdersSale> list = ordersSaleService.lambdaQuery().eq(OrdersSale::getCustomerId, id).list();
        if (!list.isEmpty()){
            return Result.error("有销售单存在,不允许删除");
        }else{
            boolean b = customerService.removeById(id);
            return Result.success();
        }

    }

    @GetMapping("/getByNameDim")
    public Result getByNameDim(String name) {
        int enterPriseId = LansTools.getEnterPriseId();
        List<Customer> list = customerService.lambdaQuery().eq(Customer::getEnterpriseId, enterPriseId)
                .like(Customer::getName, name)
                .list();
        //将类别增加上
//        list.forEach(customer -> {
//            CustomerType customerType = customerTypeService.getById(customer.getCustTypeId());
//            if (customerType != null){
//                customer.setCustTypeName(customerType.getName());
//            }
//        });
        return Result.success(list);
    }

    @GetMapping("/getByNameDimWithSettle")
    public Result getByNameDimWithSettle(String name) {
        int enterPriseId = LansTools.getEnterPriseId();
        List<Customer> list = customerService.lambdaQuery().eq(Customer::getEnterpriseId, enterPriseId)
                .like(Customer::getName, name)
                .list();

        for (Customer customer : list) {
            List<SettleCustomer> list_settle = settleCustomerService.getSettleByCustomerId(customer.getId());
            customer.setList_settle_customer(list_settle);
        }

        return Result.success(list);
    }

    private void queryCustTypeId(Integer custTypeId, List<Integer> list_custTypeIds) {
        list_custTypeIds.add(custTypeId);
        if (custTypeId != 0) {
            List<Integer> list_parentIds = customerTypeService.getIdsByParentId(custTypeId);
            list_parentIds.forEach(item -> {
                queryCustTypeId(item, list_custTypeIds);
            });
        }
    }
}
