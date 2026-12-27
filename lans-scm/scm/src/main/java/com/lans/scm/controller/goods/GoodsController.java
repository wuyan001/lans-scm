package com.lans.scm.controller.goods;


import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lans.scm.bean.*;
import com.lans.scm.common.*;
import com.lans.scm.json.GoodsInitPojo;
import com.lans.scm.service.*;
import com.lans.scm.util.*;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("goods")
public class GoodsController {

    @Autowired
    GoodsService goodsService;
    @Autowired
    GoodsUnitService goodsUnitService;
    @Autowired
    GoodstypeService goodstypeService;
    @Autowired
    SupplierGoodsService supplierGoodsService;
    @Autowired
    GoodsListService goodsListService;
    @Autowired
    UnitService unitService;
    @Autowired
    InventoryItemsService inventoryItemsService;
    @Autowired
    CgTemplateItemService cgTemplateItemService;
    @Autowired
    GoodsDaycareService goodsDaycareService;
    @Autowired
    DeptService deptService;
    @Autowired
    SupplierService supplierService;
    @Autowired
    SupplierGoodsMdService supplierGoodsMdService;
    @Autowired
    BomService bomService;
    @Autowired
    OptionSetService optionSetService;
    @Autowired
    OptionValueService optionValueService;
    @Autowired
    GoodsSaleAttachService goodsSaleAttachService;
    @Autowired
    SupplierShopsService supplierShopsService;
    @Autowired
    UnitCheckUtils unitCheckUtils;
    @Autowired
    private BomItemService bomItemService;
    private TaskLlItemService taskLlItemService;

    @GetMapping("/page")
    public Result page(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                       @RequestParam(name = "pageSize", defaultValue = "50") Long pageSize,
                       String goodsName, String goodsCode, String barCode, Integer goodsTypeId, String materialTypes) {

        QueryWrapper<Goods> queryWrapper = new QueryWrapper<Goods>()
                .isNull("pid")//过滤掉sku
                .eq("enterpriseId", LansTools.getEnterPriseId());
        if (StrUtil.isNotEmpty(goodsName)) { //名称或者简拼
            String regex = "^\\w+";
            if (goodsName.matches(regex)) { //简拼
                queryWrapper.like("jp", goodsName);
            } else {//名称
                queryWrapper.like("name", goodsName);
            }
        }

        if (!StrUtil.isEmptyIfStr(goodsCode)) {
            queryWrapper.eq("code", goodsCode);
        }
        if (!StrUtil.isEmptyIfStr(barCode)) {
            queryWrapper.eq("barCode", barCode);
        }

        if (!StrUtil.isEmptyIfStr(materialTypes)) {
            queryWrapper.like("materialTypes", materialTypes);
        }


        if (ObjectUtil.isNotEmpty(goodsTypeId)) {
            List<Integer> list_goodsTypeIds = new ArrayList<>();
            queryGodosTypeId(goodsTypeId, list_goodsTypeIds);
            queryWrapper.inSql("goodsTypeId", list_goodsTypeIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
//            queryWrapper.eq("goodsTypeId", goodsTypeId);
        }
        queryWrapper.orderByDesc("id");//倒序
//        System.out.println("===============================");
        Page<Goods> page = goodsService.page(new Page<>(currentPage, pageSize), queryWrapper);
        List<Goods> list_goods = page.getRecords();
//        System.out.println(list_goods.size() + "============================");
        //1.查询单位,类别
        list_goods.forEach(item -> {
            goodsService.addAttr(item);
            //查询他绑定的门店与供应商
//            List<SupplierGoodsShopBean> list_supplier_shop = supplierGoodsService.listGoodsShopSuppByGoodsId(item.getId());
//            List<Integer> list_supplier_ids = list_supplier_shop.stream().map(SupplierGoodsShopBean::getSupplierid).distinct().toList();
//            item.setList_supplier_ids(list_supplier_ids);

            //1.将涉及到的供应商找出来
            List<Supplier> list_suppliers = supplierService.list(new LambdaQueryWrapper<Supplier>().eq(Supplier::getEnterpriseId, item.getEnterpriseId())
                    .exists("select 1 from supplier_goods where supplier.id = supplier_goods.supplierid and supplier_goods.goodsid=" + item.getId()));
            //区分本地供应商和总部供应商
            List<Integer> list_mdSupplierIds = list_suppliers.stream().filter(supplier -> supplier.getType() == SupplierType.NORMAL || supplier.getType() == SupplierType.PSZX).map(Supplier::getId).toList();
            List<Integer> list_zbSupplierIds = list_suppliers.stream().filter(supplier -> supplier.getType() == SupplierType.ZB).map(Supplier::getId).toList();

            item.setList_mdSupplier_ids(list_mdSupplierIds);
            item.setList_zbSupplier_ids(list_zbSupplierIds);

            //物料属性绑定

            String goodsMaterialTypes = MaterialTypes.getGoodsMaterialTypes(item.getMaterialTypes());
            item.setMaterialTypesStr(goodsMaterialTypes);

            //查询他是否有配件
//            List<GoodsSaleAttach> list_sale_attach_goods = goodsSaleAttachService.lambdaQuery().eq(GoodsSaleAttach::getSaleGoodsId, item.getId()).list();
//            for (GoodsSaleAttach saleAttach : list_sale_attach_goods) {
//                goodsService.addAttr(item);
//                Unit unit_order = goodsUnitService.findUnitByType(saleAttach.getAttachGoodsId(), GoodsUnitType.ORDER.getType());
//            }
//            item.setListSaleAttachGoods(list_sale_attach_goods);
        });
        return Result.success(page);

    }

    @GetMapping("/page_middle")
    public Result page_middle(@RequestParam(name = "currentPage", defaultValue = "1") Long currentPage,
                              @RequestParam(name = "pageSize", defaultValue = "10") Long pageSize,
                              String goodsName, Integer goodsTypeId) {

        QueryWrapper<Goods> queryWrapper = new QueryWrapper<Goods>()
                .eq("spuProduct", 0)//spu过滤掉
                .eq("enterpriseId", LansTools.getEnterPriseId());
        if (StrUtil.isNotEmpty(goodsName)) { //名称或者简拼
            String regex = "^\\w+";
            if (goodsName.matches(regex)) { //简拼
                queryWrapper.like("jp", goodsName);
            } else {//名称
                queryWrapper.like("name", goodsName);
            }
        }

//        if (materialType != 0){
//            queryWrapper.eq("materialType", materialType);
//        }else{
//            queryWrapper.and(wrapper -> wrapper
//                    .eq("materialType", MaterialType.MIDDLEWARE)
//                    .or().eq("materialType", MaterialType.FINALPRODUCT)
//                    .or().eq("materialType", MaterialType.OUTWARE)
//
//            );
//        }

        //只能显示加工的货品
        //自加工,委外加工都可以
        queryWrapper.and(wrapper -> wrapper.like("materialTypes", MaterialTypes.PROCESSSELF)
                .or().like("materialTypes", MaterialTypes.PROCESSOUT));


        if (ObjectUtil.isNotEmpty(goodsTypeId)) {
            List<Integer> list_goodsTypeIds = new ArrayList<>();
            queryGodosTypeId(goodsTypeId, list_goodsTypeIds);
            queryWrapper.inSql("goodsTypeId", list_goodsTypeIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
//            queryWrapper.eq("goodsTypeId", goodsTypeId);
        }

        queryWrapper.orderByDesc("id");//倒序
        Page<Goods> page = goodsService.page(new Page<>(currentPage, pageSize), queryWrapper);
        List<Goods> list_goods = page.getRecords();
        //1.查询单位,类别
        list_goods.forEach(item -> {
            goodsService.addAttr(item);
            //需要显示是否有bom
            List<Bom> list_bom = bomService.list(new LambdaQueryWrapper<Bom>().eq(Bom::getGoodsId, item.getId()));
            item.setHasBom(!list_bom.isEmpty());
        });

        return Result.success(page);

    }

    //查询子类
    private void queryGodosTypeId(Integer goodsTypeId, List<Integer> list_goodsTypeIds) {
        list_goodsTypeIds.add(goodsTypeId);
        if (goodsTypeId != 0) {
            List<Integer> list_parentIds = goodstypeService.getIdsByParentId(goodsTypeId);
            list_parentIds.forEach(item -> {
                queryGodosTypeId(item, list_goodsTypeIds);
            });
        }
    }

    @PostMapping("/delById")
    @Transactional
    public Result delById(@RequestBody Goods goods) {
        //TODO: 2024-10-30 10:21 使用外键关联删除，是否更好
        //1.仓库---需要判断是否可以删除
        List<InventoryItems> list_inventoryItems = inventoryItemsService.list(new QueryWrapper<InventoryItems>().eq("goodsId", goods.getId()).gt("count", 0));

        if (!list_inventoryItems.isEmpty()) {
            Dept dept = deptService.getById(list_inventoryItems.get(0).getDeptId());
            return Result.error(dept.getDeptName() + "仓库有库存,不能删除");
        } else {
            inventoryItemsService.remove(new QueryWrapper<InventoryItems>().eq("goodsId", goods.getId()));
        }

        //2.查看配件下是否有sku---有的话,不允许删除
        //a.查找本地的goods--用本地的isSpuProduct
        Goods goods_local = goodsService.getById(goods.getId());
        if (goods_local.isSpuProduct()) {//如果是spu,则不允许删除
            List<Goods> list_skus = goodsService.lambdaQuery().eq(Goods::getPid, goods.getId()).list();
            if (!list_skus.isEmpty()) {
                return Result.error("当前货品下有SKU,不允许删除");
            }
        }



        //3.先把bom清理干净---其他
        bomService.lambdaUpdate().eq(Bom::getGoodsId, goods.getId()).remove();
        bomItemService.lambdaUpdate().eq(BomItem::getGoodsId, goods.getId()).remove();


        //未完成领料---应当也需要进行删除的吧
        taskLlItemService.lambdaUpdate().eq(TaskLlItem::getGoodsId, goods.getId())
                .eq(TaskLlItem::getFinishLlCount, 0)
                .remove();


        //2.供货清单
        supplierGoodsService.remove(new QueryWrapper<SupplierGoods>().eq("goodsid", goods.getId()));
        //3.收藏
        goodsListService.remove(new QueryWrapper<GoodsList>().eq("goodsId", goods.getId()));

        //采购清单--模板
        cgTemplateItemService.remove(new QueryWrapper<CgTemplateItem>().eq("goodsId", goods.getId()));
        //单位
        goodsUnitService.remove(new QueryWrapper<GoodsUnit>().eq("goodId", goods.getId()));
        //日配清单
        goodsDaycareService.remove(new QueryWrapper<GoodsDaycare>().eq("goodsId", goods.getId()));
        //配件需要删除
        goodsSaleAttachService.remove(new LambdaQueryWrapper<GoodsSaleAttach>().eq(GoodsSaleAttach::getSaleGoodsId, goods.getId()));


        //删除商品
        goodsService.removeById(goods.getId());
        return Result.success();
    }

    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/saveOrUpdate")
    public Result saveOrUpdate(@RequestBody Goods goods) {

        //编码
        if (StrUtil.isEmptyIfStr(goods.getCode())) {
            String code = UUIDUtils.generateUuid(6);
            goods.setCode(code);
        }

        //简拼
        if (StrUtil.isBlankIfStr(goods.getJp())) {
            goods.setJp(PinyinHelperUtils.getPinYinHeadChar(goods.getName()));
        }


        //设置顶层类别id

        Goodstype goodsType = goodstypeService.getById(goods.getGoodsTypeId());
        goods.setGoodsTypePath(goodsType.getPath());


        //设置货品是否是多计量---
        List<GoodsUnit> listUnits = goods.getList_units();
        if (listUnits.size() > 1) {
            boolean hasWeight = false;
            boolean hasNumber = false;
            for (GoodsUnit goodsUnit : listUnits) {
                if (unitCheckUtils.isWeightType(goodsUnit.getCurrUnitName())) {
                    hasWeight = true;
                } else {
                    hasNumber = true;
                }
                if (hasWeight && hasNumber) {
                    break;
                }
            }
            goods.setMultiUnit(hasWeight && hasNumber);
        } else {
            goods.setMultiUnit(false);
        }
//        goods.setMultiUnit(goods.getList_units().size() > 1);


        //设置企业id
        goods.setEnterpriseId(LansTools.getEnterPriseId());
        boolean b = goodsService.saveOrUpdate(goods);


        handler_unit_supplier_saleAttach(goods);


        //spu处理
        List<Goods> list_skus = goods.getList_skus();
        if (!list_skus.isEmpty()) {
            //1.先查找新增的---删除的在pc端--单个进行删除
//            List<Goods> list_add = list_skus.stream().filter(item -> item.getId() == null).toList();
//            for (Goods sku : list_add) {
            int index = 1;
            for (Goods sku : list_skus) {//修改是修改的--新增是新增的--删除的话(在pc端一个一个进行删除)
//                //拷贝一个---需要深度拷贝
                BeanUtils.copyProperties(goods, sku, "id", "pid", "spuProduct", "spec", "fullSpec", "optionValueIds", "listSaleAttachGoods2", "list_skus");
//                System.out.println(JSON.toJSONString(sku));
                String goodsName = sku.getName() + "-" + sku.getSpec();
                sku.setName(goodsName);
                sku.setPid(goods.getId());
                //optionValueIds  和spec---在前端就赋值了
                String code = goods.getCode() + "-" + index;
                sku.setCode(code);
                //进行保存
                goodsService.saveOrUpdate(sku);
                //配置其他信息
                handler_unit_supplier_saleAttach(sku);
                index++;
            }
            //2.查找删除的---这里不允许删除---必须在前端一对一进行删除
        }

        return Result.success(goods);
    }


    @GetMapping("getGoodsAttrInfo")
    public Result getGoodsAttrInfo(Integer goodsId) {

        GoodsInitPojo goodsPojo = new GoodsInitPojo();

        int enterPriseId = LansTools.getEnterPriseId();
        //1.单位
        List<Unit> list_unit = unitService.lambdaQuery().eq(Unit::isEditable, false).or().eq(Unit::getEnterpriseId, enterPriseId).list();
        list_unit.forEach(item -> {
            if (item.getParentId() != 0) {
                Unit parent_unit = unitService.getOne(new QueryWrapper<Unit>().eq("id", item.getParentId()));
                item.setWd(parent_unit.getName());
            } else {
                item.setWd(item.getName());
            }
        });
        goodsPojo.setList_unit(list_unit);
        //2.类别
        List<Goodstype> list_goosTypes = goodstypeService.lambdaQuery().eq(Goodstype::getEnterpriseId, enterPriseId).list();
        goodsPojo.setList_goodsType(list_goosTypes);

        //3.供应商
        List<Supplier> list_suppliers = supplierService.lambdaQuery().eq(Supplier::getEnterpriseId, enterPriseId).list();
        //将供应商涉及到的门店下发下来
        list_suppliers.forEach(item -> {
            List<Dept> list_shops = supplierShopsService.list_shops(item.getId());
            item.setList_shops(list_shops);
        });
        goodsPojo.setList_supplier(list_suppliers);
        //4.获取此货品的配件
        if (goodsId != null) {
            Goods goods_spu = goodsService.getById(goodsId);
            if (goods_spu != null) {
                List<GoodsSaleAttach> list_attach_goods = goodsSaleAttachService.lambdaQuery().eq(GoodsSaleAttach::getSaleGoodsId, goodsId).list();
                list_attach_goods.forEach(item -> {
                    Goods goods = goodsService.getById(item.getAttachGoodsId());
                    item.setAttachGoodsName(goods.getName());
                    item.setAttachGoodsSpec(goods.getSpec());
//                    Unit unit_order = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.ORDER.getType());
                    Unit unit_order = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
                    item.setAttachGoodsUnit(unit_order.getName());
                });
                goodsPojo.setList_sale_goods(list_attach_goods);

                //5.获取此货品下的特征值--依据类别获取的
//                List<OptionSet> list_goodsType_options = optionSetService.lambdaQuery().eq(OptionSet::getGoodsTypeId, goods_spu.getGoodsTypeId()).list();

                List<OptionSet> list_goodsType_options = optionSetService.lambdaQuery().apply("find_in_set({0},goodsTypeIds)", goods_spu.getGoodsTypeId()).list();


                list_goodsType_options.forEach(item -> {
                    List<OptionValue> list1 = optionValueService.list(new LambdaQueryWrapper<OptionValue>().eq(OptionValue::getPid, item.getId()));
                    item.setValues(list1);
                });
                goodsPojo.setList_option_goodsType(list_goodsType_options);
                //6.获取他下饭的skus
                List<Goods> list_skus = goodsService.lambdaQuery().eq(Goods::getPid, goodsId).list();
                goodsPojo.setList_skus(list_skus);
            }


        }

        return Result.success(goodsPojo);
    }


    @GetMapping("getSkusByGoodsId")
    public Result getSkusByGoodsId(Integer goodsId) {
        List<Goods> list = goodsService.lambdaQuery().eq(Goods::getPid, goodsId).list();
        return Result.success(list);
    }

    private void handler_unit_supplier_saleAttach(Goods goods) {
        goodsUnitService.removeByGoodsId(goods.getId());
        //设置标准单位id
        goods.getList_units().forEach(item_unit -> {
            item_unit.setUnitBaseId(goods.getUnit_base_id());
            item_unit.setGoodId(goods.getId());
        });
        goodsUnitService.saveBatch(goods.getList_units());

        //要是只修改单位或者名称----但是将价格都给去掉了---不合适


        List<Integer> list_supplierIds_old = supplierGoodsService.list(new QueryWrapper<SupplierGoods>().eq("goodsid", goods.getId())).stream().map(SupplierGoods::getSupplierid).toList();
        List<Integer> list_supplierIds_new = goods.getList_supplier_ids();

        //新增的
        List<Integer> list_supplierId_add = list_supplierIds_new.stream().filter(supplierId_new -> !list_supplierIds_old.contains(supplierId_new)).toList();
        //需要删除的
        List<Integer> list_supplierId_delete = list_supplierIds_old.stream().filter(supplierId_old -> !list_supplierIds_new.contains(supplierId_old)).toList();


        //进行删除
        if (!list_supplierId_delete.isEmpty()) {
            supplierGoodsService.remove(new QueryWrapper<SupplierGoods>().eq("goodsid", goods.getId()).in("supplierid", list_supplierId_delete));
        }
        //进行新增
        list_supplierId_add.forEach(supplierId -> {
            SupplierGoods bean = new SupplierGoods();
            bean.setGoodsid(goods.getId());
            bean.setSupplierid(supplierId);
            supplierGoodsService.save(bean);
        });


        //绑定--附件---销售当前货品--会自动携带配件
        //查看原货品是否有绑定的附件
        boolean remove = goodsSaleAttachService.remove(Wrappers.<GoodsSaleAttach>lambdaQuery().eq(GoodsSaleAttach::getSaleGoodsId, goods.getId()));
        List<GoodsSaleAttach> list_sale_attach_goods = goods.getListSaleAttachGoods();
        if (!list_sale_attach_goods.isEmpty()) {
            //进行绑定
            list_sale_attach_goods.forEach(item -> {
                item.setId(null);//防止主键冲突
                item.setSaleGoodsId(Long.valueOf(goods.getId()));
            });
            goodsSaleAttachService.saveBatch(list_sale_attach_goods);
        }
    }


    @PostMapping("uploadGoodsFile")
    @Transactional(rollbackFor = Exception.class)
    public Result uploadGoodsFile(@RequestBody List<Goods> list) {
        int enterPriseId = LansTools.getEnterPriseId();

        //1.获取重量
        Unit unit_weight = unitService.getOne(new QueryWrapper<Unit>().eq("name", "重量"));
        //2.获取数量
        Unit unit_number = unitService.getOne(new QueryWrapper<Unit>().eq("name", "数量"));


        for (Goods goods : list) {
            Goodstype goodstype = null;
            //1.判断当前商品的类别是否已存在数据库中
            goodstype = goodstypeService.getOneOpt(new QueryWrapper<Goodstype>().eq("name", goods.getGoodsType()).eq("enterpriseId", enterPriseId)).orElse(null);
            if (goodstype == null) {
                goodstype = new Goodstype();
                goodstype.setName(goods.getGoodsType());
                goodstype.setEnterpriseId(enterPriseId);
                goodstypeService.save(goodstype);
                goodstype.setPath(goodstype.getId() + "");
                goodstypeService.updateById(goodstype);
            }
            //2.判断单位是否在数据库中
            Unit unit = unitService.getOneOpt(new QueryWrapper<Unit>().eq("name", goods.getUnit_base())).orElse(null);
            if (unit == null) {
                unit = new Unit();
                unit.setName(goods.getUnit_base()); //没有选择当前重量是否是可编辑的
                unit.setEditable(true);
                unit.setEnterpriseId(enterPriseId);
                //需要判断是重量还是数量
                unit.setParentId(unitCheckUtils.isWeightType(goods.getUnit_base()) ? unit_weight.getId() : unit_number.getId());
                unitService.save(unit);
            }


            //3.先判断当前数据库中是否已经存在此商品
            List<Goods> list_goods_local = goodsService.list(new QueryWrapper<Goods>().eq("name", goods.getName()).eq("enterpriseId", enterPriseId));
            if (list_goods_local.isEmpty()) {
                goods.setEnterpriseId(enterPriseId);
                goods.setJp(PinyinHelperUtils.getPinYinHeadChar(goods.getName()));//简拼
                if (StrUtil.isEmptyIfStr(goods.getCode())) {//编码
                    String code = UUIDUtils.generateUuid(6);
                    goods.setCode(code);
                } else { //如果编码不为空,就需要判断编码是否已经存在
                    List<Goods> list_goods_code_local = goodsService.list(new LambdaQueryWrapper<Goods>().eq(Goods::getCode, goods.getCode()).eq(Goods::getEnterpriseId, enterPriseId));
                    if (!list_goods_code_local.isEmpty()) {
                        return Result.error(goods.getName() + "编码已存在,请修改后重新上传");
                    }

                }
                goods.setGoodsTypeId(goodstype.getId());
                goodsService.save(goods);

                //4.设置货品单位
                GoodsUnit goodsUnit = new GoodsUnit();
                goodsUnit.setGoodId(goods.getId());
                goodsUnit.setUnitBaseId(unit.getId());
                goodsUnit.setUnitId(unit.getId());
                goodsUnit.setRatio(BigDecimal.ONE);
                goodsUnit.setType(GoodsUnitType.BASE.getType()); //基本单位
                goodsUnitService.save(goodsUnit);
//                goodsUnit.setType(GoodsUnitType.SECOND.getType());//订货单位
//                goodsUnitService.save(goodsUnit);
//                goodsUnit.setType(GoodsUnitType.WEIGHT.getType());//验收单位
//                goodsUnitService.save(goodsUnit);


                if (!StrUtil.isEmptyIfStr(goods.getSupplierName())) {//供应商名称不为空时进入
                    List<Supplier> list_supplier_local = supplierService.list(new LambdaQueryWrapper<Supplier>().eq(Supplier::getSupplierName, goods.getSupplierName())
                            .eq(Supplier::getEnterpriseId, enterPriseId));
                    Supplier supplier = null;
                    if (list_supplier_local.isEmpty()) { //新增供应商和供货清单
                        if (!StrUtil.isEmptyIfStr(goods.getSupplierName())) {
                            supplier = new Supplier();
                            supplier.setEnterpriseId(enterPriseId);
                            supplier.setSupplierName(goods.getSupplierName());
                            supplier.setType(SupplierType.NORMAL);
                            supplierService.save(supplier);
                        }
                    } else {
                        supplier = list_supplier_local.get(0);
                    }

                    //校验供货清单
                    List<SupplierGoods> list_supplier_goods_local = supplierGoodsService.list(new LambdaQueryWrapper<SupplierGoods>()
                            .eq(SupplierGoods::getSupplierid, supplier.getId())
                            .eq(SupplierGoods::getGoodsid, goods.getId()));
                    if (list_supplier_goods_local.isEmpty()) {
                        SupplierGoods bean = new SupplierGoods();
                        bean.setGoodsid(goods.getId());
                        bean.setSupplierid(supplier.getId());
                        if (!StrUtil.isEmptyIfStr(goods.getPrice())) {
                            bean.setGoodsPrice(goods.getPrice());
                        }
                        bean.setGoodsSource(GoodsSourceType.WAREHOUSE);
                        supplierGoodsService.save(bean);
                    }
                }

            }


        }
        ;
        return Result.success();
    }

//    private boolean isWeightType(String unit) {
//        if (unit.contains("k") || unit.contains("g") || unit.contains("斤")) {
//            return true;
//        }
//        return false;
//    }

    @GetMapping("listByGoodsType")
    public Result listByGoodsType(Integer goodsTypeId, String goodsName, String goodsCode, String barCode) {


        LambdaQueryWrapper<Goods> queryWrapper = new LambdaQueryWrapper<Goods>().eq(Goods::getEnterpriseId, LansTools.getEnterPriseId());
        if (goodsTypeId != null) {
            List<Integer> list_goodsTypeIds = new ArrayList<>();
            queryGodosTypeId(goodsTypeId, list_goodsTypeIds);
            queryWrapper.in(Goods::getGoodsTypeId, list_goodsTypeIds);
        }
//        if (goodsTypeId != null) {
//            queryWrapper.eq(Goods::getGoodsTypeId, goodsTypeId);
//        }
        if (!StrUtil.isEmptyIfStr(goodsName)) {
            queryWrapper.like(Goods::getName, goodsName);
        }
        if (!StrUtil.isEmptyIfStr(goodsCode)) {
            queryWrapper.like(Goods::getCode, goodsCode);
        }
        if (!StrUtil.isEmptyIfStr(barCode)) {
            queryWrapper.like(Goods::getBarCode, barCode);
        }
        List<Goods> list = goodsService.list(queryWrapper);
        //1.查询单位,类别
        list.forEach(goods -> {
            goodsService.addAttr(goods);
        });
        return Result.success(list);
    }

    @GetMapping("listBygoodsNameDim")
    public Result listBygoodsNameDim(String goodsName) {
        int enterPriseId = LansTools.getEnterPriseId();
        List<Goods> list_goods = goodsService.listBygoodsNameDim(goodsName, enterPriseId);
        return Result.success(list_goods);
    }

//    @GetMapping("listByGoodsNameDimWithTypeName")
//    public Result listByGoodsNameDimWithTypeName(String goodsName) {
//        int enterPriseId = LansTools.getEnterPriseId();
//        List<Goods> list_goods = goodsService.listByGoodsNameDimWithTypeName(goodsName, enterPriseId);
//        return Result.success(list_goods);
//    }

    @GetMapping("listInventoryItemsBygoodsNameDim")
    public Result listInventoryItemsBygoodsNameDim(String goodsName) {
        User user = LansTools.getUser();
        List<InventoryItems> list = goodsService.listInventoryItemsBygoodsNameDim(goodsName, user.getMdId(), user.getEnterpriseId());
        return Result.success(list);
    }

    /**
     * 查找的是门店下的货品
     *
     * @param goodsName
     * @return
     */
    @GetMapping("listOrderItemBygoodsNameDimWithSupplier")
    public Result listOrderItemBygoodsNameDimWithSupplier(String goodsName) {
        int enterPriseId = LansTools.getEnterPriseId();
        int mdId = LansTools.getUser().getMdId();
        List<Goods> list = goodsService.list(new QueryWrapper<Goods>()
                .eq("enterpriseId", enterPriseId)
                .like("name", goodsName));
        ArrayList<OrderItem> list_items = new ArrayList<>();
        list.forEach(goods -> {
            OrderItem item = new OrderItem();
//            goodsService.setUnitAndRatio(goods);

            //查询单位
            List<GoodsUnit> list_units = goodsUnitService.queryListUnits(goods.getId());
            GoodsUnit unit_base = list_units.stream().filter(unit -> unit.getType() == GoodsUnitType.BASE.getType()).findFirst().get();
            item.setUnit(unit_base.getBaseUnitName());
            item.setBaseUnitName(unit_base.getBaseUnitName());
            item.setRatio(BigDecimal.ONE);
            item.setList_units(list_units);
            item.setMultiUnit(goods.isMultiUnit());

            Goodstype goodstype = goodstypeService.getById(goods.getGoodsTypeId());

            //货品设置
            item.setGoodsType(goodstype.getName());

            item.setRatio(goods.getRatio());


            item.setGoodsId(goods.getId());
            item.setGoodsName(goods.getName());
            item.setGoodsSpec(goods.getSpec());
            item.setGoodsCode(goods.getCode());

            //其他设置
            item.setEnterpriseId(enterPriseId);
            item.setMdId(mdId);
            item.setOrderType(OrderType.SG);
            item.setState(OrderItemState.INIT);
            item.setDaycare(goodsService.isDayCare(mdId, goods));


            SupplierGoods suggestSupplier = supplierGoodsService.getSuggestSupplier(LansTools.getUser().getMdId(), goods.getId(), LansTools.getEnterPriseId());
            if (suggestSupplier != null) {
                item.setGoodsSource(suggestSupplier.getGoodsSource());
                Supplier supplier = supplierService.getById(suggestSupplier.getSupplierid());
                if (supplier != null) {
                    //供应商设置
                    item.setSupplierName(supplier.getSupplierName());
                    item.setSupplierId(supplier.getId());
                    SupplierGoodsMd supplierGoodsMd = supplierGoodsMdService.getSupplierGoodsMd(suggestSupplier.getId(), mdId);
                    if (supplierGoodsMd != null) {
                        item.setGoodsPrice(supplierGoodsMd.getGoodsPrice());
                    } else {
                        item.setGoodsPrice(suggestSupplier.getGoodsPrice());
                    }
                }
            }
            list_items.add(item);
        });
        return Result.success(list_items);
    }

    /**
     * 查找的是当前企业下销售的货品
     *
     * @param goodsName
     * @return
     */
    @GetMapping("listSaleGoodsByNameDim")
    public Result listSaleGoodsByNameDim(String goodsName) {
        List<Goods> list = goodsService.lambdaQuery().eq(Goods::getEnterpriseId, LansTools.getEnterPriseId())
                .like(Goods::getName, goodsName)
                .isNull(Goods::getPid)
                .like(Goods::getMaterialTypes, MaterialTypes.SALE).list();
        //获取配送中心还是加工中心呢?????
//        Dept dept_jgzx = deptService.getByType(DeptType.ProcessingCenter, LansTools.getEnterPriseId()).get(0);
        //可选加工中心和配送中心的仓库---货品是互斥的---但不能选门店的

        List<Integer> list_deptIds = deptService.getDeptIdsByTypes(LansTools.getEnterPriseId(), DeptType.PSZX, DeptType.ProcessingCenter);

        list.forEach(goods -> {
            //计算skus
            if (goods.isSpuProduct()) {
                List<Goods> list_skus = goodsService.lambdaQuery().eq(Goods::getPid, goods.getId()).list();
                list_skus.forEach(sku -> {
                    bindSaleAttachInvenotryUnit(sku, list_deptIds);
                });
                goods.setList_skus(list_skus);
            } else {
                bindSaleAttachInvenotryUnit(goods, list_deptIds);
            }

        });


        return Result.success(list);
    }

    private void bindSaleAttachInvenotryUnit(Goods goods, List<Integer> list_deptIds) {
//        Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.ORDER.getType());
//        goods.setUnit_order(unit.getName());

        Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
        goods.setUnit_base(unit.getName());

        List<InventoryItems> list_inventory_items = inventoryItemsService.getByGoodsAndDeptIds(goods.getId(), list_deptIds);
        if (!list_inventory_items.isEmpty()) {
            String count = list_inventory_items.get(0).getCount();
            goods.setInventoryCount(count);
        }

//        goods.setSaleType(SaleTypes.CCP);

        //需要携带上他的销售配件
        List<GoodsSaleAttach> list_attach_goods = goodsSaleAttachService.lambdaQuery().eq(GoodsSaleAttach::getSaleGoodsId, goods.getId()).list();
        if (!list_attach_goods.isEmpty()) {
//                long l = System.currentTimeMillis();
//                goods.setTempId( l);
            ArrayList<Goods> list_sale_attach_goods = new ArrayList<>();
            for (GoodsSaleAttach attachGoods : list_attach_goods) {
                Goods goods_attach = goodsService.getById(attachGoods.getAttachGoodsId());
//                Unit unit_attach = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.ORDER.getType());
//                goods_attach.setUnit_order(unit_attach.getName()); //单位

                Unit unit_attach = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
                goods_attach.setUnit_base(unit_attach.getName()); //单位

                //配件比例关系
                goods_attach.setOrder_count(attachGoods.getAttachGoodsCount());//数量--1对1的情况下--还需要一个比例的呢
                goods_attach.setCountRatio(attachGoods.getAttachGoodsCount());


                goods_attach.setSaleType(SaleTypes.ATTACH);//赠品
                goods_attach.setPrice("0.0");
//                    goods_attach.setTempPid(l);//pid---做关联关系----pid不可用goodsId
                goods_attach.setSum(new BigDecimal("0.0"));

                //库存量计算
                List<InventoryItems> list_inventory_items2 = inventoryItemsService.getByGoodsAndDeptIds(goods_attach.getId(), list_deptIds);
                if (!list_inventory_items2.isEmpty()) {
                    String count = list_inventory_items2.get(0).getCount();
                    goods_attach.setInventoryCount(count);
                }
                list_sale_attach_goods.add(goods_attach);
            }
            goods.setListSaleAttachGoods2(list_sale_attach_goods);


        }
    }

    /**
     * 搜索配件的
     */
//    @GetMapping("listSaleGoodsByNameDim2")
//    public Result listSaleGoodsByNameDim2(String goodsName) {
//        List<Goods> list = goodsService.lambdaQuery().eq(Goods::getEnterpriseId, LansTools.getEnterPriseId())
//                .like(Goods::getName, goodsName)
//                .like(Goods::getMaterialTypes, MaterialTypes.SALE_ATTACH).list();
//        //获取配送中心还是加工中心呢?????
////        Dept dept_jgzx = deptService.getByType(DeptType.ProcessingCenter, LansTools.getEnterPriseId()).get(0);
//        //可选加工中心和配送中心的仓库---货品是互斥的---但不能选门店的
//
//        List<Integer> list_deptIds = deptService.getDeptIdsByTypes( LansTools.getEnterPriseId(),DeptType.PSZX, DeptType.ProcessingCenter);
//
//        list.forEach(goods -> {
//            Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.ORDER.getType());
//            goods.setUnit_order(unit.getName());
//            goods.setPrice("0.0");
//            goods.setOrder_count(new BigDecimal("1.00"));
//            goods.setSum(new BigDecimal("0.0"));
//            goods.setSaleType(SaleTypes.ATTACH);
//
//            //库存计算
//            List<InventoryItems> list_inventory_items = inventoryItemsService.getByGoodsAndDeptIds(goods.getId(), list_deptIds);
//            if (!list_inventory_items.isEmpty()){
//                String count = list_inventory_items.get(0).getCount();
//                goods.setInventoryCount( count);
//            }
//        });
//        return Result.success(list);
//    }
    @GetMapping("listAttachGoodsByNameDim")
    public Result listAttachGoodsByNameDim(String goodsName) {
        List<Goods> list = goodsService.lambdaQuery().eq(Goods::getEnterpriseId, LansTools.getEnterPriseId())
                .like(Goods::getName, goodsName)
                .like(Goods::getMaterialTypes, MaterialTypes.SALE_ATTACH).list();
        ArrayList<GoodsSaleAttach> list_result = new ArrayList<>();
        list.forEach(goods -> {
//            Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.ORDER.getType());
            Unit unit = goodsUnitService.findUnitByType(goods.getId(), GoodsUnitType.BASE.getType());
            GoodsSaleAttach bean = new GoodsSaleAttach();
            bean.setAttachGoodsId(Long.valueOf(goods.getId()));
            bean.setAttachGoodsName(goods.getName());
            bean.setAttachGoodsSpec(goods.getSpec());
            bean.setAttachGoodsCount(BigDecimal.ONE);
            bean.setAttachGoodsUnit(unit.getName());
            list_result.add(bean);
        });
        return Result.success(list_result);
    }

//    @GetMapping("requestUnit")
//    public Result requestUnit(Integer goodsId){
//        List<GoodsUnit> list_units = goodsUnitService.queryListUnits(goodsId);
//
//        return Result.success(list_units);
//    }
}
