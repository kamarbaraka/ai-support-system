package com.jaiagent.agent.network;

import java.util.Map;

import com.jaiagent.agent.api.handler.SupportIssueHandler;
import com.jaiagent.agent.router.Route;

import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.DefaultFullHttpResponse;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.HttpUtil;
import io.netty.handler.codec.http.HttpVersion;


public class NettyRESTDispatcher  extends SimpleChannelInboundHandler<FullHttpRequest> {
	
	private final Map<String, RouteHandler> routes= Map.of(
			Route.POST_SUPPORT_ROUTE, new SupportIssueHandler()
		);
	
	private final NettyHttpClientProvider httpClientProvider;
	
	public NettyRESTDispatcher (NettyHttpClientProvider httpClientProvider) {
		this.httpClientProvider= httpClientProvider;
	}

	@Override
	protected void channelRead0(ChannelHandlerContext ctx, FullHttpRequest req) throws Exception {
		String path= req.uri();
		boolean isKeepAlive= HttpUtil.isKeepAlive(req);
		
		RouteHandler handler= routes.get(path);
		
		if (handler == null) {
			sendErr(ctx, HttpResponseStatus.NOT_FOUND);
		}else {
			req.retain();
			NettyRESTServer.V_THREAD_EXECUTOR.submit(() -> {
				try {
					handler.handle(ctx, req, isKeepAlive, httpClientProvider);
				} finally {
					req.release();
				}
			});
		}
		
	}
	
	/**Send request not found.
	 * @param ctx context.*/
	public static void sendErr(ChannelHandlerContext ctx, HttpResponseStatus status) {
        FullHttpResponse response = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, status);
        response.headers().set(HttpHeaderNames.CONTENT_LENGTH, 0);
        ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
    }

}
