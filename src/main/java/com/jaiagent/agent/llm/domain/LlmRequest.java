package com.jaiagent.agent.llm.domain;

import com.dslplatform.json.CompiledJson;

import java.util.Objects;

@CompiledJson
public class LlmRequest {
    public final String prompt;
    public final String rules;
    public final String model;

    public LlmRequest(String prompt, String rules, String model) {
        this.prompt = prompt;
        this.rules = rules;
        this.model = model;
    }

    public void validate() {
        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException("prompt is required");
        }
        if (rules == null) {
            throw new IllegalArgumentException("rules is required");
        }
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("model is required");
        }
        ModelProvider.fromModel(model);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LlmRequest that)) return false;
        return Objects.equals(prompt, that.prompt) && Objects.equals(rules, that.rules) && Objects.equals(model, that.model);
    }

    @Override
    public int hashCode() {
        return Objects.hash(prompt, rules, model);
    }
}
