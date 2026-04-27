package com.hmdp.utils.minicache.persistence;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.persistence
 * @Author: Max
 * @CreateTime: 2026-03-26  09:03
 * @Description:
 * @Version: 1.0
 */
/**
 * AOF 命令对象
 * AOF 文件中每一行，就是一个 AofCommand 序列化后的 JSON 字符串
 * 例如：
 * {"type":"PUT","key":"name","value":"\"binh\"","expireAt":-1}
 * {"type":"REMOVE","key":"name","value":null,"expireAt":-1}
 * {"type":"CLEAR","key":null,"value":null,"expireAt":-1}
 */
public class AofCommand {
    /**
     * 命令类型：
     * PUT / REMOVE / CLEAR
     */
    private String type;
    private String key;
    /**
     * 缓存 value，对 value 再做了一层 JSON 序列化
     *
     * 举例：
     * value = "binh"
     * 那么这里存的可能是 "\"binh\""
     *
     * 如果后续缓存对象，例如 User，也可以直接存 User 的 JSON
     */
    private String value;

    /**
     * 过期时间戳
     * -1 表示永不过期
     */
    private long expireAt;

    public AofCommand() {
    }

    public AofCommand(String type, String key, String value, long expireAt) {
        this.type = type;
        this.key = key;
        this.value = value;
        this.expireAt = expireAt;
    }

    public static AofCommand put(String key, String value, long expireAt) {
        return new AofCommand("PUT", key, value, expireAt);
    }

    public static AofCommand remove(String key) {
        return new AofCommand("REMOVE", key, null, -1);
    }

    public static AofCommand clear() {
        return new AofCommand("CLEAR", null, null, -1);
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public long getExpireAt() {
        return expireAt;
    }

    public void setExpireAt(long expireAt) {
        this.expireAt = expireAt;
    }
}
