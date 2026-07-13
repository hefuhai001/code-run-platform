package com.hfh.api.modules.runner.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Worker 心跳信息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkerHeartbeatInfo {

    /** 实例唯一标识 */
    private String instanceId;

    /** 主机名 */
    private String host;

    /** IP 地址 */
    private String ip;

    /** 服务端口 */
    private int port;

    /** CPU 占用百分比，0-100 */
    private double cpuUsage;

    /** 内存占用百分比，0-100 */
    private double memoryUsage;

    /** 最近一次心跳时间戳 */
    private long lastHeartbeat;
}
