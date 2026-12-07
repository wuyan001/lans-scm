package com.lans.scm.controller.mobile.xcx;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lans.scm.bean.Goods;
import com.lans.scm.bean.GoodsList;
import com.lans.scm.bean.Goodstype;
import com.lans.scm.common.RoleTags;
import com.lans.scm.service.GoodsListService;
import com.lans.scm.service.GoodsService;
import com.lans.scm.service.GoodstypeService;
import com.lans.scm.service.RoleService;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("xcx/goodslist")
public class GoodsListXcxController {

    @Autowired
    GoodsListService goodsListService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodstypeService goodstypeService;
    @Autowired
    RoleService roleService;

    @RequestMapping("/getFavourite_Cates_twolayer")
    public Result getFavourite_Cates_twolayer(int uid) {

        List<Goodstype> list_result = new ArrayList<>();
        Goodstype type_all_1 = new Goodstype();
        List<Goodstype> list_sub1 = new ArrayList<>();
        type_all_1.setList_sub(list_sub1);
        type_all_1.setName("全部");

        Goodstype type_all_2 = new Goodstype();
        type_all_2.setName("全部");

        list_sub1.add(type_all_2);

        List<GoodsList> list_md_favourite_goods = goodsListService.list(new QueryWrapper<GoodsList>().eq("uid", uid));
        //1.获取类别
        Map<Integer, List<GoodsList>> map_cate1_items = list_md_favourite_goods.stream().collect(Collectors.groupingBy(GoodsList::getCate1Id));
        map_cate1_items.forEach((cate1Id, list_cate1_items) -> {
            Goodstype type_cate1 = goodstypeService.getById(cate1Id);
            List<Goodstype> list_cate2_result = new ArrayList<>();
            Goodstype type_all_2_single = new Goodstype();
            type_all_2_single.setName("全部");
            list_cate2_result.add(0, type_all_2_single);
            type_cate1.setList_sub(list_cate2_result);
            list_result.add(type_cate1);
            Map<Integer, List<GoodsList>> map_cate1_cate2_items = list_cate1_items.stream().collect(Collectors.groupingBy(GoodsList::getCate2Id));
            map_cate1_cate2_items.forEach((cate2Id, list_cate1_cate2_items) -> {
                Goodstype type_cate2 = goodstypeService.getById(cate2Id);
                list_sub1.add(type_cate2);
                list_cate2_result.add(type_cate2);
            });
        });
        list_result.add(0, type_all_1);
        return Result.success(list_result);
    }


    @PostMapping("/addFavourite")
    public Result addFavourite(@RequestBody GoodsList goodsList) {
        try {
            //1.在此处绑定---一级二级分类
            Goods goods = goodsService.getById(goodsList.getGoodsId());
            Goodstype goodsType = goodstypeService.getById(goods.getGoodsTypeId());
            Goodstype goodsType_upper = goodstypeService.getUpperGoodsType(goodsType.getId());
            Goodstype goodsType_upper_second = goodstypeService.getUpperSecondGoodsType(goodsType.getId());
            goodsList.setCate1Id(goodsType_upper.getId());
            goodsList.setCate2Id(goodsType_upper_second.getId());
            goodsListService.save(goodsList);
        } catch (DuplicateKeyException e) { //重复插入---过滤掉就可以,还是返回成功
            return Result.success();
        }
        return Result.success();
    }

    @RequestMapping("/listGoodsByCate")
    public Result listGoodsByCate(
            @RequestParam("uid") int uid, //配送中心的采购使用
            @RequestParam(required = false, defaultValue = "1") int currPage,
            @RequestParam(required = false, defaultValue = "14") int pageSize,
            @RequestParam(required = false) Integer cate1_id,
            @RequestParam(required = false) Integer cate2_id) {

        QueryWrapper<GoodsList> queryWrapper = new QueryWrapper<GoodsList>().eq("uid", uid);
        if (cate1_id == null && cate2_id == null) { //查询所有商品
            queryWrapper.eq("uid", uid);
        } else if (cate1_id != null && cate2_id == null) { //查询二级目录下所有商品
            queryWrapper.eq("uid", uid).eq("cate1Id", cate1_id);
        } else { //查询一级下的二级下的商品
            queryWrapper.eq("uid", uid).eq("cate2Id", cate2_id);
        }
        //查询第几页数据---每页默认30条数据
        queryWrapper.last("limit " + (currPage - 1) * pageSize + "," + pageSize);
        List<GoodsList> list_goodslist = goodsListService.list(queryWrapper);
        if (list_goodslist.isEmpty()) {
            return Result.success(new ArrayList<Goods>());
        } else {
            String list_goods_ids = list_goodslist.stream().map(item -> item.getGoodsId() + "").collect(Collectors.joining(","));
            List<Goods> list_goods = goodsService.list(new QueryWrapper<Goods>().inSql("id", list_goods_ids));
            if (roleService.isRoleByUid(uid,RoleTags.CSZ)||roleService.isRoleByUid(uid,RoleTags.DKDHY)){
                goodsService.addCartAttr_md(list_goods, uid);

            }else if (roleService.isRoleByUid(uid,RoleTags.PSZX)){
                goodsService.addCartAttr_pszx(list_goods, uid);
            }
            return Result.success(list_goods);
        }

    }

    @PostMapping("/removeFavourite")
    public Result removeFavourite(@RequestBody GoodsList goodsList) {
        boolean remove = goodsListService.remove(new QueryWrapper<GoodsList>()
                .eq("goodsId", goodsList.getGoodsId())
                .eq("deptId", goodsList.getDeptId()));
        return Result.success();
    }

    @RequestMapping("/searchGoodsDim")
    public Result searchGoodsDim(String goodsName, int uid, int enterpriseId) {
        String goodsName_ = goodsName.trim();
        String regex = "^\\w+";
        List<Goods> list = null;
        if (goodsName_.matches(regex)) { //简拼
            list = goodsService.list(new QueryWrapper<Goods>().like("jp", goodsName_).eq("enterpriseId", enterpriseId));
        } else {//名称
            list = goodsService.list(new QueryWrapper<Goods>().like("name", goodsName_).eq("enterpriseId", enterpriseId));
        }
        if (roleService.isRoleByUid(uid, RoleTags.CSZ) || roleService.isRoleByUid(uid, RoleTags.DKDHY)){
            goodsService.addCartAttr_md(list, uid);
        }else if (roleService.isRoleByUid(uid, RoleTags.PSZX)){
            goodsService.addCartAttr_pszx(list, uid);
        }

        return Result.success(list);
    }
}
