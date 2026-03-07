package com.jaiagent.agent.network;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import com.dslplatform.json.DslJson;
import com.dslplatform.json.runtime.Settings;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufInputStream;

public class DslJsonProvider {
	
	private static final DslJson<Object> DSL_JSON= new DslJson<Object>(
			Settings.withRuntime()
			.includeServiceLoader()
			.allowArrayFormat(true)
		);
	
	private DslJsonProvider() {}
	
	public static DslJson<Object> getInstance(){return DSL_JSON;}
	
	/**Deserialize bytebuf to Java object.
	 * @param buffer buffer.
	 * @param clazz object.*/
	public static <T> T deserialize(ByteBuf buffer, Class<T> clazz) throws IOException{
		DslJson<Object> dslJson= DslJsonProvider.getInstance();
		int length= buffer.readableBytes();
		
		if (buffer.hasArray()) {
			return dslJson.deserialize(clazz, buffer.array(), length);
		}else {
			byte[] bytes= new byte[length];
			buffer.getBytes(buffer.readerIndex(), bytes);
			return dslJson.deserialize(clazz, bytes, length);
		}
	}
	
	/**Deserialize large bytebuf to Java object.
	 * @param buffer buffer.
	 * @param clazz object.*/
	public static <T> T deserializeLarge(ByteBuf buffer, Class<T> clazz) throws IOException{
		DslJson<Object> dslJson= DslJsonProvider.getInstance();
		
		try (ByteBufInputStream is= new ByteBufInputStream(buffer)){
			return dslJson.deserialize(clazz, is);
		}
	}
	
	/**Deserialize a String payload to Java object.
	 * @param payload payload.
	 * @param clazz object.*/
	public static <T> T deserialize(String payload, Class<T> clazz) throws IOException{
		DslJson<Object> dslJson= DslJsonProvider.getInstance();
		byte[] bytes= payload.getBytes(StandardCharsets.UTF_8);
		return dslJson.deserialize(clazz, bytes, bytes.length);
	}

}
