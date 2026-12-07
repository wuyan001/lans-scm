package com.lans.scm.comparator;

import com.lans.scm.bean.User;

public class UserComparator implements java.util.Comparator<User> {
    @Override
    public int compare(User u1, User u2) {
        if (u1.getDept() == null) return 0;
        if (u2.getDept() == null) return 0;

        // 首先根据Dept的type进行排序，门店在前（type=2），档口在后（type=1）
        int typeComparison = Integer.compare(u2.getDept().getType(), u1.getDept().getType()); // 注意这里我们反转了顺序，使门店排在前面
        if (typeComparison != 0) {
            return typeComparison;
        }

        // 如果两个User的Dept都是门店（type=2），则它们之间的顺序可以基于id或其他属性（这里假设都是0，所以不比较）

        // 如果两个User的Dept都是档口（type=1），则根据parentId排序
        if (u1.getDept().getType() == 1 && u2.getDept().getType() == 1) {
            return Integer.compare(u1.getDept().getParentId(), u2.getDept().getParentId());
        }

        // 如果Dept的type不是1也不是2，这里可以抛出异常或返回默认顺序（但在这个场景中应该不会发生）
        return 0;
    }
}
