package com.hmdp.utils.minicache.config;

import com.hmdp.utils.minicache.eviction.EvictionPolicy;
import com.hmdp.utils.minicache.eviction.FifoEvictionPolicy;

import java.util.concurrent.TimeUnit;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache
 * @Author: Max
 * @CreateTime: 2026-03-26  08:04
 * @Description:
 * @Version: 1.0
 */
public class CacheConfig {
    private int maxSize = 100;
    private EvictionPolicy evictionPolicy = new FifoEvictionPolicy();
    private boolean enableAof = true;
    private String aofFilePath = "appendonly.aof";
    private long cleanInterval = 5;
    private TimeUnit cleanIntervalUnit = TimeUnit.SECONDS;

    public int getMaxSize() {
        return maxSize;
    }

    public CacheConfig setMaxSize(int maxSize) {
        this.maxSize = maxSize;
        return this;
    }

    public EvictionPolicy getEvictionPolicy() {
        return evictionPolicy;
    }

    public CacheConfig setEvictionPolicy(EvictionPolicy evictionPolicy) {
        this.evictionPolicy = evictionPolicy;
        return this;
    }

    public boolean isEnableAof() {
        return enableAof;
    }

    public CacheConfig setEnableAof(boolean enableAof) {
        this.enableAof = enableAof;
        return this;
    }

    public String getAofFilePath() {
        return aofFilePath;
    }

    public CacheConfig setAofFilePath(String aofFilePath) {
        this.aofFilePath = aofFilePath;
        return this;
    }

    public long getCleanInterval() {
        return cleanInterval;
    }

    public CacheConfig setCleanInterval(long cleanInterval) {
        this.cleanInterval = cleanInterval;
        return this;
    }

    public TimeUnit getCleanIntervalUnit() {
        return cleanIntervalUnit;
    }

    public CacheConfig setCleanIntervalUnit(TimeUnit cleanIntervalUnit) {
        this.cleanIntervalUnit = cleanIntervalUnit;
        return this;
    }
}
