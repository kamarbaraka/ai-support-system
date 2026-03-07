package com.jaiagent.agent.network;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.epoll.EpollSocketChannel;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpClientCodec;
import io.netty.handler.codec.http.HttpContentDecompressor;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.util.concurrent.Promise;

public class NettyHttpClientProvider {
	
private static final Logger LOGGER= LoggerFactory.getLogger(NettyHttpClientProvider.class);
	
	private Bootstrap bootstrap;
	private SslContext sslContext;
	
	public NettyHttpClientProvider (EventLoopGroup workerGroup) throws Exception {
		this.sslContext= SslContextBuilder.forClient().build();
		
		this.bootstrap= new Bootstrap()
				.group(workerGroup)
				.channel(EpollSocketChannel.class)
				.option(ChannelOption.TCP_NODELAY, true);
	}
	
	private ChannelInitializer<SocketChannel> initializer (String host, int port) {
		return new ChannelInitializer<SocketChannel>() {
			
			@Override
			protected void initChannel(SocketChannel ch) throws Exception {
				ChannelPipeline pipeline= ch.pipeline();
				
				pipeline.addLast(sslContext.newHandler(ch.alloc(), host, port));
				pipeline.addLast(new HttpClientCodec());
				pipeline.addLast(new HttpContentDecompressor(1048576));
				pipeline.addLast(new HttpObjectAggregator(1048576));
				
			}
		};
	}
	
	/**Send a HTTP request.
	 * @param host host.
	 * @param path path.
	 * @param port port.
	 * @param request request.*/
	public Promise<FullHttpResponse> sendRequest(final String host, final String path, final int port, FullHttpRequest request) throws Exception {
		bootstrap.handler(initializer(host, port));
		Channel channel= bootstrap.connect(host, port).sync().channel();
		
		if (LOGGER.isInfoEnabled()) {
			LOGGER.atInfo().log("=== Sending request to {}{}:{} ## {} ===", host, path, port, channel.remoteAddress());
		}
		
		Promise<FullHttpResponse> promise= channel.eventLoop().newPromise();
		
		channel.pipeline().addLast(new SimpleChannelInboundHandler<FullHttpResponse>() {
			@Override
			protected void channelRead0(ChannelHandlerContext ctx, FullHttpResponse msg) {
				promise.setSuccess(msg.retain());
				ctx.close();
			}

			@Override
			public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
				promise.setFailure(cause);
				ctx.close();
			}
			
			
		});
		channel.writeAndFlush(request);
		
		return promise;
	}

}
