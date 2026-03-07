package com.jaiagent.agent.network;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.buffer.PooledByteBufAllocator;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.MultiThreadIoEventLoopGroup;
import io.netty.channel.epoll.EpollIoHandler;
import io.netty.channel.epoll.EpollServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;

public class NettyRESTServer {
	
public static final Logger LOGGER= LoggerFactory.getLogger(NettyRESTServer.class);
	
	public static final ExecutorService V_THREAD_EXECUTOR= Executors.newVirtualThreadPerTaskExecutor();
	
	private EventLoopGroup bossGroup;
	private EventLoopGroup workerGroup;
	private Channel serverChannel;
	
	/**Start the server.
	 * @param port port number.*/
	public void start(int port) throws Exception {
		this.bossGroup= new MultiThreadIoEventLoopGroup(1, EpollIoHandler.newFactory());
		this.workerGroup= new MultiThreadIoEventLoopGroup(EpollIoHandler.newFactory());
		
		ServerBootstrap serverBootstrap= new ServerBootstrap();
		serverBootstrap.group(bossGroup, workerGroup);
		serverBootstrap.channel(EpollServerSocketChannel.class)
		.option(ChannelOption.SO_BACKLOG, 10_000)
		.childOption(ChannelOption.SO_KEEPALIVE, true)
		.childOption(ChannelOption.TCP_NODELAY, true)
		.childOption(ChannelOption.ALLOCATOR, PooledByteBufAllocator.DEFAULT)
		.childHandler(initializer());
		
		this.serverChannel= serverBootstrap.bind(port).sync().channel();
	}
	
	/**Get the init channel Handler*/
	private ChannelInitializer<Channel> initializer(){
		return new ChannelInitializer<Channel>() {
			
			@Override
			protected void initChannel(Channel channel) throws Exception {
				NettyHttpClientProvider httpClientProvider= new NettyHttpClientProvider(workerGroup);
				
				ChannelPipeline pipeline= channel.pipeline();
				
				pipeline.addLast(new HttpServerCodec());
				pipeline.addLast(new HttpObjectAggregator(65536));
				pipeline.addLast(new NettyRESTDispatcher(httpClientProvider));
				
			}
		};
	}
	
	/**Shutdown server*/
	public void shutdown() {
        LOGGER.info("Shutting down REST Server...");
        try {
            if (serverChannel != null) {
                serverChannel.close().sync();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (bossGroup != null) bossGroup.shutdownGracefully(2, 15, TimeUnit.SECONDS);
            if (workerGroup != null) workerGroup.shutdownGracefully(2, 15, TimeUnit.SECONDS);
        }
    }

}
