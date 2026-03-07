package com.jaiagent.agent.network;

import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.http.FullHttpRequest;

public interface RouteHandler {
	
	void handle(ChannelHandlerContext ctx, FullHttpRequest request, boolean isKeepAlive, NettyHttpClientProvider httpClientProvider);

}
