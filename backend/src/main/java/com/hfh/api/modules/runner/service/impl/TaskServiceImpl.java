package com.hfh.api.modules.runner.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.hfh.api.modules.runner.entity.TaskEntity;
import com.hfh.api.modules.runner.mapper.TaskMapper;
import com.hfh.api.modules.runner.service.TaskService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * <p>
 * 任务表 服务实现类
 * </p>
 */
@Service
public class TaskServiceImpl extends ServiceImpl<TaskMapper, TaskEntity> implements TaskService {

    @Override
    public TaskEntity createTask(TaskEntity task) {
        save(task);
        return task;
    }

    @Override
    public TaskEntity updateTask(Long id, TaskEntity task) {
        task.setId(id);
        updateById(task);
        return getById(id);
    }

    @Override
    public boolean deleteTask(Long id) {
        return removeById(id);
    }

    @Override
    public TaskEntity getTaskDetail(Long id) {
        return getById(id);
    }

    @Override
    public Page<TaskEntity> getTaskPage(Integer pageNum, Integer pageSize) {
        return page(new Page<>(pageNum, pageSize), new QueryWrapper<>());
    }

    /**
     * 查询指定状态且超过指定时间的任务
     */
    public List<TaskEntity> listTimeoutTasks(String status, long timeoutSeconds) {
        long timeoutMillis = System.currentTimeMillis() - timeoutSeconds * 1000;
        return baseMapper.selectList(new QueryWrapper<TaskEntity>()
                .eq("status", status)
                .lt("created_at", new Date(timeoutMillis)));
    }
}
