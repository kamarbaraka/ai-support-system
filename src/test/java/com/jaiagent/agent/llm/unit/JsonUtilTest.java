package com.jaiagent.agent.llm.unit;

import com.dslplatform.json.CompiledJson;
import com.jaiagent.agent.llm.util.JsonUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JsonUtilTest {

    @CompiledJson
    public static class Pojo {
        public String a;

        public Pojo() {
        }

        public Pojo(String a) {
            this.a = a;
        }
    }

    @Test
    void roundtrip_serialization_works() {
        Pojo p = new Pojo("x");
        byte[] json = JsonUtil.toJsonBytes(p);
        Pojo parsed = JsonUtil.fromJsonBytes(json, Pojo.class);

        assertEquals("x", parsed.a);
    }
}
