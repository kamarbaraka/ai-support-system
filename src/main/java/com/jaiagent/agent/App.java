package com.jaiagent.agent;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.jaiagent.agent.config.AppConfig;
import com.jaiagent.agent.db.RepositoryManager;
import com.jaiagent.agent.network.NettyRESTServer;


public class App {
	
	private static final Logger LOGGER= LoggerFactory.getLogger(App.class);
	
    public static void main(String[] args) {
    	if (LOGGER.isInfoEnabled()) {
			LOGGER.atInfo().log("=== Starting Automated Support System at {} ===", 8080);
		}
        
        NettyRESTServer restServer= null;
        try {
        	AppConfig.load();
        	AppConfig config= AppConfig.getInstance();
        	
        	restServer= new NettyRESTServer();
        	restServer.start(8080);
        	
        	
        	RepositoryManager.init();
        	
        	Runtime.getRuntime().addShutdownHook(new Thread(RepositoryManager::shutdown));
        	
        	if (LOGGER.isInfoEnabled()) {
        		LOGGER.atInfo().log("=== Automated Support System Started ===");
        	}
        	
        } catch (Exception e) {
        	if (LOGGER.isErrorEnabled()) {
        		LOGGER.atError().log(e.getLocalizedMessage());
        	}
        	if (restServer != null) {
        		restServer.shutdown();
        	}
        }
    }
}
