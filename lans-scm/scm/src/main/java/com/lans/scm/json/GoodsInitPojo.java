package com.lans.scm.json;

import com.lans.scm.bean.*;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class GoodsInitPojo {

    private List<Unit> list_unit = new ArrayList<>();
    private List<Goodstype> list_goodsType = new ArrayList<>();
    private List<Supplier> list_supplier = new ArrayList<>();
    private List<GoodsSaleAttach> list_sale_goods  = new ArrayList<>();
    private List<OptionSet> list_option_goodsType = new ArrayList<>();
    private List<Goods> list_skus = new ArrayList<>();

}
