package com.jaiagent.agent.api.dto;

import com.dslplatform.json.CompiledJson;
import com.dslplatform.json.JsonAttribute;

@CompiledJson
public record SupportResposeDTO(
		@JsonAttribute(name = "ticketId", mandatory = true)
		long ticketId,
		@JsonAttribute(name = "message", mandatory = true)
		String message,
		@JsonAttribute(name = "timeStamp", mandatory = true)
		String timeStamp
	) {

}
