package com.hmdp.utils.minicache.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * @BelongsProject: hm-dianping
 * @BelongsPackage: com.hmdp.utils.minicache.config
 * @Author: Max
 * @CreateTime: 2026-03-26  09:00
 * @Description:
 * @Version: 1.0
 */
public class JsonSerializer {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public static String toJson(Object obj) {
        try {
            return OBJECT_MAPPER.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Serialize to json failed", e);
        }
    }

    public static <T> T fromJson(String json, Class<T> clazz) {
        try {
            return OBJECT_MAPPER.readValue(json, clazz);
        } catch (Exception e) {
            throw new RuntimeException("Deserialize from json failed", e);
        }
    }
}
