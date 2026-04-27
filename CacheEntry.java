package com.hmdp.utils.minicache;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache
 * @Author: Max
 * @CreateTime: 2026-03-26  08:04
 * @Description:
 * @Version: 1.0
 */
import java.util.concurrent.atomic.AtomicLong;

/**
 * 缓存条目对象
 *
 * 设计说明：
 * 1. value：缓存值
 * 2. expireAt：真实过期时间戳，给 TTL 判断使用
 * 3. createOrder：创建顺序，给 FIFO 使用
 * 4. lastAccessOrder：最近访问顺序，给 LRU 使用
 * 5. accessCount：访问次数，给 LFU 使用
 *
 * 为什么这样设计？
 * - expireAt 需要和当前真实时间比较，所以必须用 currentTimeMillis
 * - FIFO/LRU 真正在意的是先后顺序，不一定需要真实时间
 * - 用全局递增序号比时间戳更稳定，不会因为时间精度问题导致测试不稳定
 */
public class CacheEntry {

    /**
     * 全局递增序号
     *
     * 每次创建缓存条目、每次访问缓存条目，都从这里拿一个新的序号。
     * 这样 FIFO / LRU 比较时不会出现“同一毫秒相同时间戳”的问题。
     */
    private static final AtomicLong SEQUENCE = new AtomicLong(0);

    /**
     * 缓存值
     */
    private final Object value;

    /**
     * 过期时间戳
     * -1 表示永不过期
     */
    private final long expireAt;

    /**
     * 创建顺序（FIFO 使用）
     * 数值越小，表示越早进入缓存
     */
    private final long createOrder;

    /**
     * 最近访问顺序（LRU 使用）
     * 数值越小，表示越久没被访问
     */
    private volatile long lastAccessOrder;

    /**
     * 访问次数（LFU 使用）
     *
     * 用 AtomicLong，保证并发下自增安全
     */
    private final AtomicLong accessCount = new AtomicLong(0);

    public CacheEntry(Object value, long expireAt) {
        long order = SEQUENCE.incrementAndGet();

        this.value = value;
        this.expireAt = expireAt;
        this.createOrder = order;
        this.lastAccessOrder = order;
    }

    public Object getValue() {
        return value;
    }

    public long getExpireAt() {
        return expireAt;
    }

    public long getCreateOrder() {
        return createOrder;
    }

    public long getLastAccessOrder() {
        return lastAccessOrder;
    }

    public long getAccessCount() {
        return accessCount.get();
    }

    /**
     * 记录一次访问
     *
     * 做两件事：
     * 1. 更新最近访问顺序，供 LRU 判断
     * 2. 增加访问次数，供 LFU 判断
     */
    public void recordAccess() {
        this.lastAccessOrder = SEQUENCE.incrementAndGet();
        this.accessCount.incrementAndGet();
    }

    /**
     * 判断当前缓存是否过期
     */
    public boolean isExpired() {
        return expireAt != -1 && System.currentTimeMillis() > expireAt;
    }
}
