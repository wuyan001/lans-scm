package com.lans.scm.controller.goods;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.service.*;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("goodsType")
public class GoodsTypeController {


    @Autowired
    GoodstypeService goodstypeService;
    @Autowired
    GoodsService goodsService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    SupplierService supplierService;

    @GetMapping("/list")
    public Result getList() {
        List<Goodstype> list = goodstypeService.list(new QueryWrapper<Goodstype>().eq("enterpriseId", LansTools.getEnterPriseId()));
        return Result.success(list);
    }
    @GetMapping("/getListWithCount")
    public Result getListWithCount(int supplierId) {
        int enterpriseId = LansTools.getUser().getEnterpriseId();
        List<Goodstype> list_type_all = goodstypeService.list(new QueryWrapper<Goodstype>().eq("enterpriseId", enterpriseId));

        List<Long> list_supplier_goodsIds = supplierGoodsService.list(new LambdaQueryWrapper<SupplierGoods>().eq(SupplierGoods::getSupplierid, supplierId)).stream().map(SupplierGoods::getGoodsid).toList();
        Map<Integer, Long> map_goodstypeId_count = Collections.emptyMap();

        if (!list_supplier_goodsIds.isEmpty()){
            List<Goods> list_goods = goodsService.list(new LambdaQueryWrapper<Goods>().in(Goods::getId, list_supplier_goodsIds));
            map_goodstypeId_count =   list_goods.stream().collect(Collectors.groupingBy(Goods::getGoodsTypeId,Collectors.counting()));
        }
        if (!map_goodstypeId_count.isEmpty()){
            // 4. 构建树形结构并设置直接count
            List<Goodstype> treeList = buildTreeWithCount(list_type_all, map_goodstypeId_count);
            return Result.success(treeList);

        }
        return Result.success(list_type_all);
    }

    @GetMapping("/getListTop")
    public Result getListTop() {
        List<Goodstype> list = goodstypeService.list(new QueryWrapper<Goodstype>().eq("parentId", 0).eq("enterpriseId", LansTools.getEnterPriseId()));
        return Result.success(list);
    }

    @PostMapping("/saveOrUpdate")
    @Transactional
    public Result saveOrUpdate(@RequestBody Goodstype goodstype) {
        //1.将旧的goodstype查询出来
        Goodstype old_goodstype = goodstypeService.getById(goodstype.getId());
        goodstype.setEnterpriseId(LansTools.getEnterPriseId());
        goodstypeService.saveOrUpdate(goodstype);
        //将自己的id添加到path中-----


//        if (goodstype.getPath().length()>1){//更新
//            goodstype.setPath(goodstype.getPath()+","+goodstype.getId());
//        }else{ //新增
//            goodstype.setPath(goodstype.getId()+"");
//        }
        if (goodstype.getParentId() == null || goodstype.getParentId() == 0){
            goodstype.setParentId(0);
            goodstype.setPath(goodstype.getId()+"");
        }else{ //有父类，那么就是父类的path跟上当前的id就可以
            Goodstype goodsType_parent = goodstypeService.getOne(new QueryWrapper<Goodstype>().eq("id", goodstype.getParentId()));
            goodstype.setPath(goodsType_parent.getPath()+","+goodstype.getId());
        }
        goodstypeService.updateById(goodstype);

        //更新path层级---更新货品的层级
        if (old_goodstype  != null){ //更新
            if (!old_goodstype.getPath().equals(goodstype.getPath())){ //说明层级变了--那么就修改goods
                goodsService.update(new UpdateWrapper<Goods>().eq("goodsTypeId", goodstype.getId())
                        .set("goodsTypePath", goodstype.getPath()));
            }
        }
        return Result.success();
    }

    /**
     * 下方有子类别,有商品时,不可删除
     */
    @PostMapping("/delById")
    @Transactional
    public Result delById(@RequestBody Goodstype goodstype) {
        //1.下方还有类别时,不允许删除
        List<Goodstype> list_sub_goodsType = goodstypeService.list(new QueryWrapper<Goodstype>().eq("parentId", goodstype.getId()));
        if (list_sub_goodsType.isEmpty()) {
            List<Goods> list_goods = goodsService.list(new QueryWrapper<Goods>().eq("goodsTypeId", goodstype.getId()));
            if (list_goods.isEmpty()) {
                return Result.success(goodstypeService.removeById(goodstype.getId()));
            } else {
                return Result.error("下方有商品,不可删除");
            }
        } else {
            return Result.error("下方有子类别,不可删除");

        }

    }

    public List<Goodstype> buildTreeWithCount(List<Goodstype> list_all_type, Map<Integer, Long> directCountMap) {
        // 1. 用Map存储所有节点（key: id, value: GoodsType）
        Map<Integer, Goodstype> nodeMap = list_all_type.stream()
                .collect(Collectors.toMap(Goodstype::getId, node -> node));

        // 2. 构建树形结构
        List<Goodstype> rootNodes = new ArrayList<>();
        for (Goodstype node : list_all_type) {
            // 设置当前节点的直接商品数量（从directCountMap获取）
            node.setCount(directCountMap.getOrDefault(node.getId(), 0L).intValue());

            // 构建树结构
            Integer parentId = node.getParentId();
            if (parentId == null || parentId == 0) {
                rootNodes.add(node); // 根节点
            } else {
                Goodstype parent = nodeMap.get(parentId);
                if (parent != null) {
                    parent.getList_sub().add(node); // 添加到父节点的子集合
                }
            }
        }

        // 3. 后序遍历计算累计count（子节点count累加到父节点）
        calculateTotalCount(rootNodes);

        return rootNodes;
    }

    // 递归计算累计count（后序遍历）
    private void calculateTotalCount(List<Goodstype> nodes) {
        for (Goodstype node : nodes) {
            if (!node.getList_sub().isEmpty()) {
                calculateTotalCount(node.getList_sub()); // 先递归处理子节点
            }
            // 累计count = 当前节点的直接count + 所有子节点的累计count
            long sum = node.getCount();
            for (Goodstype child : node.getList_sub()) {
                sum += child.getCount();
            }
            node.setCount(sum);
        }
    }
}
