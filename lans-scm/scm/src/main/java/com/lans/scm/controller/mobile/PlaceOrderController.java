package com.lans.scm.controller.mobile;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.RoleTags;
import com.lans.scm.service.*;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/mobile/placeorder")
public class PlaceOrderController {
    @Autowired
    GoodstypeService goodstypeService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    GoodsListService goodsListService;
    @Autowired
    RoleService roleService;


    @RequestMapping("/listCates_twolayer")
    public Result listCates_twolayer(int enterpriseId) {
        Goodstype type_all_1 = new Goodstype();
        type_all_1.setName("全部");
        List<Goodstype> list_sub1 = new ArrayList<>();
        type_all_1.setList_sub(list_sub1);

        Goodstype type_all_2 = new Goodstype();
        type_all_2.setName("全部");

        list_sub1.add(type_all_2);


        List<Goodstype> list = goodstypeService.list(new QueryWrapper<Goodstype>().eq("parentId", 0).eq("enterpriseId", enterpriseId));

        //查询二级目录
        list.forEach(item -> {
            Goodstype type_all_2_single = new Goodstype();
            type_all_2_single.setName("全部");
            List<Goodstype> list_sub = goodstypeService.list(new QueryWrapper<Goodstype>().eq("parentId", item.getId()));
            list_sub1.addAll(list_sub);
            list_sub.add(0, type_all_2_single);

            list_sub.forEach(secondType -> {
                List<Goodstype> list_types = new ArrayList<>();
                //查询他后层所有的id---查询所有的后台id
                queryChildrenIds(secondType.getId(), list_types);
                List<Integer> list_children_goodstypeIds = list_types.stream().map(Goodstype::getId).collect(Collectors.toList());
                list_children_goodstypeIds.add(secondType.getId());//添加本身id
                secondType.setList_childrend_ids(list_children_goodstypeIds);
            });
            item.setList_sub(list_sub);
        });
        list.add(0, type_all_1);
        return Result.success(list);
    }

    private void queryChildrenIds(Integer parentId, List<Goodstype> list_result) {
        List<Goodstype> list = goodstypeService.list(new QueryWrapper<Goodstype>().eq("parentId", parentId));
        if (!list.isEmpty()) {
            list_result.addAll(list);
            list.forEach(item -> {
                queryChildrenIds(item.getId(), list_result);
            });
        }
    }

    /**
     * 分页加载
     * 默认30条
     */
    @RequestMapping("/listGoodsByCate")
    public Result listGoodsByCate(
            @RequestParam("uid") int uid,
            @RequestParam("enterpriseId") int enterpriseId,
            @RequestParam(required = false, defaultValue = "1") int currPage,
            @RequestParam(required = false, defaultValue = "14") int pageSize,
            @RequestParam(required = false) Integer cate1_id,
            @RequestParam(required = false) Integer cate2_id) {
        QueryWrapper<Goods> queryWrapper = new QueryWrapper<Goods>().eq("enterpriseId", enterpriseId);
        List<Integer> list_goodsTypeIds = new ArrayList<>();
        if (cate1_id == null && cate2_id == null) { //查询所有商品

        } else if (cate1_id != null && cate2_id == null) { //查询二级目录下所有商品
            queryGoodsTypeId(cate1_id, list_goodsTypeIds);
            queryWrapper.inSql("goodsTypeId", list_goodsTypeIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
        } else { //查询一级下的二级下的商品
            queryGoodsTypeId(cate2_id, list_goodsTypeIds);
            queryWrapper.inSql("goodsTypeId", list_goodsTypeIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
        }
        //查询第几页数据---每页默认30条数据
        queryWrapper.last("limit " + (currPage - 1) * pageSize + "," + pageSize);
        List<Goods> list_goods = goodsService.list(queryWrapper);
        if (roleService.isRoleByUid(uid, RoleTags.CSZ)|| roleService.isRoleByUid(uid,RoleTags.DKDHY)){
            goodsService.addCartAttr_md(list_goods, uid);
        }else if (roleService.isRoleByUid(uid,RoleTags.PSZX)){
            goodsService.addCartAttr_pszx(list_goods, uid);
        }
        return Result.success(list_goods);

    }

    //查询子类
    public void queryGoodsTypeId(Integer goodsTypeId, List<Integer> list_goodsTypeIds) {
        list_goodsTypeIds.add(goodsTypeId);
        if (goodsTypeId != 0) {
            List<Integer> list_parentIds = goodstypeService.getIdsByParentId(goodsTypeId);
            list_parentIds.forEach(item -> {
                queryGoodsTypeId(item, list_goodsTypeIds);
            });
        }
    }
}






















