package com.jaiagent.agent.llm.util;

import com.dslplatform.json.DslJson;
import com.dslplatform.json.runtime.Settings;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class JsonUtil {
    private static final DslJson<Object> DSL_JSON = new DslJson<>(Settings.withRuntime());

    private JsonUtil() {
    }

    public static DslJson<Object> dslJson() {
        return DSL_JSON;
    }

    public static byte[] toJsonBytes(Object value) {
        if (value == null) {
            return "null".getBytes(StandardCharsets.UTF_8);
        }
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(256);
            DSL_JSON.serialize(value, baos);
            return baos.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Unable to serialize JSON", e);
        }
    }

    public static String toJsonString(Object value) {
        return new String(toJsonBytes(value), StandardCharsets.UTF_8);
    }

    public static <T> T fromJsonBytes(byte[] json, Class<T> clazz) {
        if (json == null) {
            throw new IllegalArgumentException("json is required");
        }
        try {
            return DSL_JSON.deserialize(clazz, json, json.length);
        } catch (IOException e) {
            throw new IllegalArgumentException("Unable to deserialize JSON", e);
        }
    }
}
