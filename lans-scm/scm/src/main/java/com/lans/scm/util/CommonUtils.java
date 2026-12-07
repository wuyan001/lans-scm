package com.lans.scm.util;

import cn.hutool.core.util.StrUtil;
import com.lans.scm.bean.PretaskbomItem;
import com.lans.scm.json.MrpBomItem;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class CommonUtils {


    public static  boolean isNumberType(String str) {
        if (str == null){
            return false;
        }
        // 利用正则表达式匹配是否是数字
        String regex = "^[+-]?[0-9]+(\\.[0-9]+)?([eE][+-]?[0-9]+)?$";
        return str.matches(regex);
    }



    public static  String  getSimpleSpuSpecs(String spuSpecs){
        if (!StrUtil.isEmptyIfStr(spuSpecs)){

            String[] split = spuSpecs.split(";");
            ArrayList<String> list_values = new ArrayList<>();
            for (String option : split) {
                String[] split_key_value = option.split(":");
                list_values.add(split_key_value[1]);
            }
            String simpleSpecs = String.join(",", list_values);
            return simpleSpecs;
        }
        return  null;
    }




    public static List<PretaskbomItem> buildPretaskbomItemTree(List<PretaskbomItem> list_pretaskbom_items){
        //构建树形结构
        //1.取出根节点
        List<PretaskbomItem> list_root = list_pretaskbom_items.stream().filter(pretaskbomItem -> pretaskbomItem.getPid() == null).toList();
        //2.构建各层级节点
        Map<Long, List<PretaskbomItem>> map_parentId_list = list_pretaskbom_items.stream().filter(pretaskbomItem -> pretaskbomItem.getPid() != null).collect(Collectors.groupingBy(PretaskbomItem::getPid));
        //3.遍历根节点
        list_root.forEach(root->{
            setPretaskBomItemChildren(root,map_parentId_list);
        });
        return list_root;
    }

    private  static void setPretaskBomItemChildren(PretaskbomItem parent,Map<Long, List<PretaskbomItem>> map_parentId_list){
        List<PretaskbomItem> list_parent_children = map_parentId_list.getOrDefault(parent.getId(), List.of());
        parent.setChildren(list_parent_children);
        list_parent_children.forEach(child->{
            setPretaskBomItemChildren(child,map_parentId_list);
        });
    }

    public static List<MrpBomItem> buildMrpBomItemTree(List<MrpBomItem> list_pretaskbom_items){
        //构建树形结构
        //1.取出根节点
        List<MrpBomItem> list_root = list_pretaskbom_items.stream().filter(pretaskbomItem -> pretaskbomItem.getPid() == null).toList();
        //2.构建各层级节点
        Map<Long, List<MrpBomItem>> map_parentId_list = list_pretaskbom_items.stream().filter(pretaskbomItem -> pretaskbomItem.getPid() != null).collect(Collectors.groupingBy(MrpBomItem::getPid));
        //3.遍历根节点
        list_root.forEach(root->{
            setMrpBomItemChildren(root,map_parentId_list);
        });
        return list_root;
    }

    private  static void setMrpBomItemChildren(MrpBomItem parent,Map<Long, List<MrpBomItem>> map_parentId_list){
        List<MrpBomItem> list_parent_children = map_parentId_list.getOrDefault(parent.getId(), List.of());
        parent.setChildren(list_parent_children);
        list_parent_children.forEach(child->{
            setMrpBomItemChildren(child,map_parentId_list);
        });
    }
}



























