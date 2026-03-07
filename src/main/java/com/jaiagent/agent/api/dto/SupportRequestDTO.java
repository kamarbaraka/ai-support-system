package com.jaiagent.agent.api.dto;

import com.dslplatform.json.CompiledJson;
import com.dslplatform.json.JsonAttribute;

@CompiledJson
public record SupportRequestDTO(
		@JsonAttribute(name = "issue", mandatory = true)
		String issue,
		@JsonAttribute(name = "email", mandatory = true)
		String email
	) {

}
