package com.lans.scm.json;

import com.lans.scm.bean.Task;
import com.lans.scm.bean.TaskLlItem;
import lombok.Data;

import java.util.List;

@Data
public class TaskPickPojo {
    private List<Task> list_tasks;
    private List<TaskLlItem> list_taskLlItems;
}
