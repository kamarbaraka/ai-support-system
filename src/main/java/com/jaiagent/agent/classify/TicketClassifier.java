package com.jaiagent.agent.classify;

import java.util.List;

import com.jaiagent.agent.llm.LLMModels;
import com.jaiagent.agent.llm.api.DefaultLlmClient;
import com.jaiagent.agent.llm.config.LlmConfiguration;

public class TicketClassifier {

	
	public static String classify(String issue, List<String> classes) {
		StringBuilder classesString= new StringBuilder();
		for (String clazz: classes) classesString= classesString.append(" ").append(clazz).append(",");
		
		String prompt= new StringBuilder("Classify the ticket issue '")
				.append(issue).append("', according to the classes: ")
				.append(classesString.deleteCharAt(classesString.length()- 1).toString())
				.append(".")
				.toString();
		String rules= "Respond with the class only.";
		
		LlmConfiguration configuration= LlmConfiguration.fromEnv();
		String result;
		try (DefaultLlmClient defaultLlmClient= new DefaultLlmClient(configuration)) {
			result= defaultLlmClient.complete(prompt, rules, LLMModels.GEMINI)
			.thenApply(r -> r.output)
			.join();
		}
		return result;
	}
	
	public static String solve(String issue) {
		
		String prompt= new StringBuilder("Solve the ticket issue '")
				.append(issue)
				.append("'.")
				.toString();
		String rules= "Respond with the solution only.";
		
		LlmConfiguration configuration= LlmConfiguration.fromEnv();
		String result;
		try (DefaultLlmClient defaultLlmClient= new DefaultLlmClient(configuration)) {
			result= defaultLlmClient.complete(prompt, rules, LLMModels.GEMINI)
			.thenApply(r -> r.output)
			.join();
		}
		return result;
	}

}
