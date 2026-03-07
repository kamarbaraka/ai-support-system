package com.jaiagent.agent.classify;

import java.util.List;

public interface Classifier {
	
	String classify (String issue, List<String> classes);

}
