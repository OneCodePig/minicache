package com.hmdp.utils.minicache;

import com.hmdp.utils.minicache.config.CacheConfig;
import com.hmdp.utils.minicache.config.SingleFlight;
import com.hmdp.utils.minicache.eviction.EvictionPolicy;
import com.hmdp.utils.minicache.persistence.AofManager;

import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.*;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache
 * @Author: Max
 * @CreateTime: 2026-03-26  08:04
 * @Description:
 * @Version: 1.0
 */
/**
 * MiniCache 第二版
 *
 * 支持：
 * 1. 线程安全 KV 存储（ConcurrentHashMap）
 * 2. TTL 过期
 * 3. 惰性删除
 * 4. 定期删除
 * 5. 淘汰策略（LRU / LFU / FIFO）
 * 6. AOF JSON 持久化
 * 7. AOF 启动回放恢复
 * 8. SingleFlight 风格的 getOrLoad，防缓存击穿
 */
public class MiniCache {
    // 支持并发读写
    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<>();
    /**
     * singleflight 组件
     * 用于合并同一个 key 的并发加载请求
     */
    private final SingleFlight singleFlight = new SingleFlight();
    /**
     * 最大容量
     */
    private final int maxSize;
    /**
     * 淘汰策略
     */
    private final EvictionPolicy evictionPolicy;
    /**
     * AOF 管理器
     * 如果没开启 AOF，则为 null
     */
    private final AofManager aofManager;
    /**
     * 定时清理过期 key 的后台线程池
     */
    private final ScheduledExecutorService scheduler;

    public MiniCache(CacheConfig config) {
        Objects.requireNonNull(config, "config must not be null");
        Objects.requireNonNull(config.getEvictionPolicy(), "evictionPolicy must not be null");

        this.maxSize = config.getMaxSize();
        this.evictionPolicy = config.getEvictionPolicy();
        // 根据配置决定是否启用 AOF
        this.aofManager = config.isEnableAof() ? new AofManager(config.getAofFilePath()) : null;
        // 单线程定时任务，专门负责清理过期 key
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "mini-cache-expire-cleaner");
            t.setDaemon(true);
            return t;
        });

        if (this.aofManager != null) {
            this.aofManager.replay(this);
        }

        startExpireTask(config.getCleanInterval(), config.getCleanIntervalUnit());
    }
    /**
     * 永不过期写入
     */
    public void put(String key, Object value) {
        put(key,value,-1);
    }

    // 支持 TTL 的 put
    public void put(String key, Object value, long ttlMillis) {
        Objects.requireNonNull(key, "key must not be null");
        long expireAt = ttlMillis <= 0 ? -1 : System.currentTimeMillis() + ttlMillis;

        System.out.println("[PUT] before put, key=" + key
                + ", size=" + cache.size()
                + ", maxSize=" + maxSize
                + ", containsKey=" + cache.containsKey(key));


        // 写入时检查容量, 如果缓存已满，并且当前 key 不是更新已有 key，而是插入新 key，则触发淘汰
        if (cache.size() >= maxSize && !cache.containsKey(key)) {
            System.out.println("[PUT] trigger eviction, key=" + key);
            evictIfNeeded();
        }
        cache.put(key, new CacheEntry(value, expireAt));

        System.out.println("[PUT] after put, key=" + key + ", size=" + cache.size());

        // 写成功后追加 AOF
        if (aofManager != null) {
            aofManager.appendPut(key, value, expireAt);
        }
    }

    private void evictIfNeeded() {
        String evictKey = evictionPolicy.selectEvictKey(cache);
        System.out.println("[EVICT] selected key = " + evictKey);

        if (evictKey != null) {
            cache.remove(evictKey);
            System.out.println("[EVICT] removed key = " + evictKey + ", current size = " + cache.size());
        }
    }
    /**
     * 普通读取
     *
     * 包含惰性删除逻辑：
     * - 如果发现 key 已经过期，立即删除并返回 null
     */
    public Object get(String key) {
        Objects.requireNonNull(key, "key must not be null");

        CacheEntry entry = cache.get(key);
        if (entry == null) {
            return null;
        }
        // 惰性删除：访问时检查是否过期
        if (entry.isExpired()) {
            cache.remove(key);
            return null;
        }
        // 记录访问行为，供 LRU / LFU 策略使用
        entry.recordAccess();
        return entry.getValue();
    }

    public void remove(String key) {
        if (key == null) {
            return;
        }

        cache.remove(key);
        if (aofManager != null) {
            aofManager.appendRemove(key);
        }
    }

    /**
     * 关闭后台定时任务
     *
     * 测试或应用关闭时最好调用
     */
    public void shutdown() {
        scheduler.shutdown();
    }

    public void rewriteAof() {
        if (aofManager != null) {
            aofManager.rewrite(cache);
        }
    }
    /**
     * 清空缓存
     */
    public void clear() {
        cache.clear();
        if (aofManager != null) {
            aofManager.appendClear();
        }
    }

    public int size() {
        return cache.size();
    }

    // 加后台线程定期清理：采用惰性删除与后台定期删除结合的方案。惰性删除降低主动扫描成本，定期删除避免冷数据过期后长期占用内存。
    private void startExpireTask(long interval, TimeUnit unit) {
        scheduler.scheduleAtFixedRate(this::cleanExpiredKeys, interval, interval, unit);
    }
    /**
     * 定期删除：
     * 后台线程定时扫描所有 key，把过期 key 删除
     *
     * 为什么还需要它？
     * - 惰性删除只会在 get 的时候触发
     * - 如果某些过期 key 一直没人访问，就会一直留在内存里
     * - 所以需要后台定期兜底清理
     */
    private void cleanExpiredKeys() {
        Iterator<Map.Entry<String, CacheEntry>> iterator = cache.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, CacheEntry> entry = iterator.next();
            if (entry.getValue().isExpired()) {
                iterator.remove();
            }
        }
    }
    /**
     * AOF 回放恢复专用：写入缓存但不记录 AOF
     *
     * 为什么需要它？
     * - 启动恢复时要从 AOF 文件把数据放回内存
     * - 如果调用正常 put，会导致“恢复时又往 AOF 里写一遍”
     * - 所以恢复流程必须绕开 AOF 追加
     */
    public void putWithoutAof(String key, Object value, long expireAt) {
        if (cache.size() >= maxSize && !cache.containsKey(key)) {
            evictIfNeeded();
        }
        cache.put(key, new CacheEntry(value, expireAt));
    }
    /**
     * AOF 回放恢复专用：删除缓存但不写 AOF
     */
    public void removeWithoutAof(String key) {
        cache.remove(key);
    }
    /**
     * AOF 回放恢复专用：清空缓存但不写 AOF
     */
    public void clearWithoutAof() {
        cache.clear();
    }
    /**
     *
     * 作用：
     * 1. 先查缓存
     * 2. 缓存命中直接返回
     * 3. 缓存未命中时，使用 singleflight 合并同 key 加载请求
     *
     * 为什么能防缓存击穿？
     * - 同一时刻多个线程查同一个失效 key
     * - 只有一个线程真正执行 loader.call()
     * - 其他线程等它的结果即可
     */
    public Object getOrLoad(String key, long ttlMillis, Callable<Object> loader) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(loader, "loader must not be null");
        // 第一次查缓存：大多数情况下命中这里就直接返回了
        Object cached = get(key);
        if (cached != null) {
            return cached;
        }
        /**
         * 进入 singleflight 保护区
         *
         * 注意这里又做了一次 double-check：
         * - 因为多个线程可能几乎同时 miss
         * - 其中一个线程先进入并完成了 put
         * - 后面的线程在真正执行 loader 前，再查一次缓存即可避免重复加载
         */
        return singleFlight.execute(key, () -> {
            Object doubleCheck = get(key);
            if (doubleCheck != null) {
                return doubleCheck;
            }
            // 真正回源加载，比如查数据库 / 调接口
            Object loaded = loader.call();
            // 加载成功后写入缓存
            if (loaded != null) {
                put(key, loaded, ttlMillis);
            }
            return loaded;
        });
    }
}
