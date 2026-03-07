package com.jaiagent.agent.llm.domain;

public enum LlmErrorType {
    NETWORK("network"),
    VALIDATION("validation"),
    AUTHORIZATION("authorization"),
    SYSTEM("system"),
    UNKNOWN("unknown");

    private final String id;

    LlmErrorType(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }
}
