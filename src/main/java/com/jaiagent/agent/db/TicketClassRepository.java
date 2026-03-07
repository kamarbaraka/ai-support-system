package com.jaiagent.agent.db;

import java.util.List;

import javax.sql.DataSource;

import com.jaiagent.agent.db.generated.tables.JaiTicketClass;
import com.jaiagent.agent.db.generated.tables.records.JaiTicketClassRecord;

public class TicketClassRepository extends BaseRepository {

	public TicketClassRepository(DataSource dataSource) {
		super(dataSource);
		// TODO Auto-generated constructor stub
	}
	
	public List<JaiTicketClassRecord> findAll(){
		return dsl.selectFrom(JaiTicketClass.JAI_TICKET_CLASS)
			.orderBy(JaiTicketClass.JAI_TICKET_CLASS.CREATED_AT)
			.fetch();
	}
	
	public JaiTicketClassRecord getById(long id) {
		return dsl.selectFrom(JaiTicketClass.JAI_TICKET_CLASS)
				.where(JaiTicketClass.JAI_TICKET_CLASS.JAI_TICKET_CLASS_ID.eq(id))
				.fetchOne();
	}
	
	public JaiTicketClassRecord getByName(String name) {
		return dsl.selectFrom(JaiTicketClass.JAI_TICKET_CLASS)
				.where(JaiTicketClass.JAI_TICKET_CLASS.NAME.eq(name))
				.fetchOne();
	}

}
