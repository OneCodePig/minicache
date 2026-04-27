package com.hmdp.utils.minicache.persistence;

import com.hmdp.utils.minicache.CacheEntry;
import com.hmdp.utils.minicache.MiniCache;
import com.hmdp.utils.minicache.config.JsonSerializer;

import java.io.*;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.persistence
 * @Author: Max
 * @CreateTime: 2026-03-26  08:05
 * @Description:
 * @Version: 1.0
 */
/**
 * AOF 管理器
 *
 * 负责：
 * 1. 追加写 AOF 日志
 * 2. 启动时回放 AOF，恢复缓存数据
 * 3. AOF rewrite（重写精简日志）
 * 每一行都是一个 JSON 格式的 AofCommand
 */
public class AofManager {
    /**
     * AOF 文件对象
     */
    private final File aofFile;

    public AofManager(String filePath) {
        this.aofFile = new File(filePath);
    }
    /**
     * 记录一条 PUT 命令到 AOF
     * 注意：
     * 这里会先把 value 再序列化成 JSON
     * 比如 value 是字符串 "binh"
     * 那 jsonValue 可能会变成 "\"binh\""
     * 这样后续如果 value 是复杂对象，也能统一处理
     */
    public synchronized void appendPut(String key, Object value, long expireAt) {
        String jsonValue = JsonSerializer.toJson(value);
        appendCommand(AofCommand.put(key, jsonValue, expireAt));
    }

    public synchronized void appendRemove(String key) {
        appendCommand(AofCommand.remove(key));
    }

    public synchronized void appendClear() {
        appendCommand(AofCommand.clear());
    }

    private void appendCommand(AofCommand command) {
        String line = JsonSerializer.toJson(command);
        appendLine(line);
    }
    /**
     * 以追加模式写入一行文本
     */
    private void appendLine(String line) {
        try {
            File parent = aofFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            // true 表示追加模式
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(aofFile, true))) {
                writer.write(line);
                writer.newLine();
            }
        } catch (IOException e) {
            throw new RuntimeException("AOF append failed", e);
        }
    }
    /**
     * 启动恢复：读取 AOF 文件，一行一行回放命令
     *
     * 为什么这里不能直接调用 cache.put(...)？
     * - 因为 cache.put(...) 会再次写 AOF
     * - 会导致“恢复一遍，又重复写一遍”
     *
     * 所以这里必须调用：
     * - putWithoutAof
     * - removeWithoutAof
     * - clearWithoutAof
     */
    public void replay(MiniCache cache) {
        if (!aofFile.exists()) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(aofFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                // 每一行都是一个 AofCommand 的 JSON
                AofCommand command = JsonSerializer.fromJson(line, AofCommand.class);
                String type = command.getType();

                if ("PUT".equals(type)) {
                    long expireAt = command.getExpireAt();
                    // 只恢复未过期的数据
                    if (expireAt == -1 || expireAt > System.currentTimeMillis()) {
                        cache.putWithoutAof(command.getKey(), command.getValue(), expireAt);
                    }
                } else if ("REMOVE".equals(type)) {
                    cache.removeWithoutAof(command.getKey());
                } else if ("CLEAR".equals(type)) {
                    cache.clearWithoutAof();
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("AOF replay failed", e);
        }
    }
    /**
     * AOF rewrite：把当前缓存中的最终状态重新写到一个新文件中
     *
     * 为什么需要 rewrite？
     * - 因为 AOF 只追加不删除，时间久了会越来越大
     * - 比如同一个 key 连续 PUT 10 次，AOF 会有 10 条命令
     * - 但最终状态只需要保留最后一条即可
     */
    public synchronized void rewrite(ConcurrentHashMap<String, CacheEntry> cache) {
        File tempFile = new File(aofFile.getPath() + ".tmp");

        try {
            File parent = tempFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }

            try (BufferedWriter writer = new BufferedWriter(new FileWriter(tempFile))) {
                for (Map.Entry<String, CacheEntry> entry : cache.entrySet()) {
                    CacheEntry cacheEntry = entry.getValue();
                    if (!cacheEntry.isExpired()) {
                        String jsonValue = JsonSerializer.toJson(cacheEntry.getValue());
                        AofCommand command = AofCommand.put(entry.getKey(), jsonValue, cacheEntry.getExpireAt());
                        writer.write(JsonSerializer.toJson(command));
                        writer.newLine();
                    }
                }
            }
            // 写完临时文件后，用它替换旧文件
            if (aofFile.exists() && !aofFile.delete()) {
                throw new RuntimeException("Old AOF delete failed");
            }
            if (!tempFile.renameTo(aofFile)) {
                throw new RuntimeException("AOF rename failed");
            }
        } catch (IOException e) {
            throw new RuntimeException("AOF rewrite failed", e);
        }
    }
}
