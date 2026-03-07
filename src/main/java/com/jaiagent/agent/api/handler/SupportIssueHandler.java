package com.jaiagent.agent.api.handler;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.jaiagent.agent.api.dto.SupportRequestDTO;
import com.jaiagent.agent.api.dto.SupportResposeDTO;
import com.jaiagent.agent.classify.TicketClassifier;
import com.jaiagent.agent.config.EmailService;
import com.jaiagent.agent.db.RepositoryManager;
import com.jaiagent.agent.db.TicketClassRepository;
import com.jaiagent.agent.db.TicketRepository;
import com.jaiagent.agent.db.generated.tables.records.JaiTicketClassRecord;
import com.jaiagent.agent.db.generated.tables.records.JaiTicketRecord;
import com.jaiagent.agent.network.DslJsonProvider;
import com.jaiagent.agent.network.NettyHttpClientProvider;
import com.jaiagent.agent.network.NettyRESTDispatcher;
import com.jaiagent.agent.network.RouteHandler;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufOutputStream;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.http.DefaultFullHttpResponse;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpHeaderValues;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.HttpVersion;

public class SupportIssueHandler implements RouteHandler {
	
	private static final Logger LOGGER= LoggerFactory.getLogger(SupportIssueHandler.class) ;
	private final TicketClassRepository ticketClassRepository= RepositoryManager.getTicketClassRepository();
	private final TicketRepository ticketRepository= RepositoryManager.getTicketRepository();

	@Override
	public void handle(ChannelHandlerContext ctx, FullHttpRequest request, boolean isKeepAlive,
			NettyHttpClientProvider httpClientProvider) {
		
		ByteBuf buf= ctx.alloc().directBuffer();
		
		try {
            if (HttpMethod.POST.equals(request.method())) {
                handlePost(ctx, request, isKeepAlive, httpClientProvider, buf);
            }
            else {
                buf.release(); // Not used in this branch
                NettyRESTDispatcher.sendErr(ctx, HttpResponseStatus.METHOD_NOT_ALLOWED);
            }
        } catch (Exception e) {
            LOGGER.error("Handler execution failed: {}", e.getMessage(), e);
            if (buf.refCnt() > 0) buf.release();
            NettyRESTDispatcher.sendErr(ctx, HttpResponseStatus.INTERNAL_SERVER_ERROR);
        }
		
	}
	
	private void handlePost(
			ChannelHandlerContext ctx, FullHttpRequest request, 
			boolean isKeepAlive,NettyHttpClientProvider httpClientProvider, ByteBuf buffer
		) throws Exception {
		
		SupportRequestDTO dto= DslJsonProvider.deserialize(request.content(), SupportRequestDTO.class);
		//classify
		List<String> classes= ticketClassRepository.findAll().stream().map(crec -> crec.getName()).toList();
		String clazz= TicketClassifier.classify(dto.issue(), classes);
		JaiTicketClassRecord classRecord= ticketClassRepository.getByName(clazz);
		
		//create ticket
		JaiTicketRecord record= ticketRepository.createMin(classRecord.getJaiTicketClassId(), dto.issue(), dto.email());
		
		//notify
		new EmailService().sendTransactionAlert(dto.email(), "Issue Submission", "Your issue is submitted successfuly.", null);
		
		//solution
		String solution= TicketClassifier.solve(dto.issue());
		
		//update
		new EmailService().sendTransactionAlert(dto.email(), "Issue Solution", solution, null);
		
		ticketRepository.setProcessed();
		
		SupportResposeDTO resposeDTO= new SupportResposeDTO(record.getTicketId(), "success", solution);
		
		try {
			try(ByteBufOutputStream bos= new ByteBufOutputStream(buffer)){
				DslJsonProvider.getInstance().serialize(resposeDTO, bos);
			}
			
			FullHttpResponse response= new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.OK, buffer);
			response.headers().set(HttpHeaderNames.CONTENT_TYPE, HttpHeaderValues.APPLICATION_JSON);
			response.headers().set(HttpHeaderNames.CONTENT_LENGTH, buffer.readableBytes());
			
			if (isKeepAlive) {
				response.headers().set(HttpHeaderNames.CONNECTION, HttpHeaderValues.KEEP_ALIVE);
				ctx.writeAndFlush(response, ctx.voidPromise());
			} else {
				response.headers().set(HttpHeaderNames.CONNECTION, HttpHeaderValues.CLOSE);
				ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
			}
	    } catch (Exception e) {
	    	LOGGER.atError().log(e.getMessage());
			if (buffer.refCnt()> 0) {
				buffer.release();
			}
			ctx.close();
		} 
		
		
	}

}
