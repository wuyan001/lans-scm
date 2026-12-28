package com.lans.scm.servicedesk;

import com.alibaba.fastjson.JSON;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 处理记录里的"改前 → 改后"
 */
public final class ServiceFieldDiff {
    private final List<Map<String, String>> changes = new ArrayList<>();

    public ServiceFieldDiff add(String label, Object before, Object after) {
        if (!Objects.equals(before, after)) {
            changes.add(Map.of("field", label, "before", text(before), "after", text(after)));
        }
        return this;
    }

    public boolean isEmpty() {
        return changes.isEmpty();
    }

    @Override
    public String toString() {
        return String.join("；", changes.stream()
                .map(c -> c.get("field") + "：" + c.get("before") + " → " + c.get("after"))
                .toList());
    }

    /**单行 JSON。改前改后的值本身可能有换行和分号(总结、故障原因),不能用上面的文本格式*/
    public String toJson() {
        return JSON.toJSONString(changes);
    }

    private static String text(Object value) {
        if (value == null) {
            return "（空）";
        }
        if (value instanceof Boolean flag) {
            return flag ? "是" : "否";
        }
        return value.toString();
    }
}
