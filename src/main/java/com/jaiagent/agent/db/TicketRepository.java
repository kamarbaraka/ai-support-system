package com.jaiagent.agent.db;

import java.time.OffsetDateTime;

import javax.sql.DataSource;

import com.jaiagent.agent.db.generated.tables.JaiTicket;
import com.jaiagent.agent.db.generated.tables.records.JaiTicketRecord;

public class TicketRepository extends BaseRepository  {

	public TicketRepository(DataSource dataSource) {
		super(dataSource);
	}
	
	public JaiTicketRecord create(long classId, String issue, String email, boolean processing, 
			boolean processed, OffsetDateTime processedOn, boolean isActive) {
		
		return dsl.insertInto(JaiTicket.JAI_TICKET)
				.set(JaiTicket.JAI_TICKET.TICKET_CLASS_ID, classId)
				.set(JaiTicket.JAI_TICKET.ISSUE, issue)
				.set(JaiTicket.JAI_TICKET.EMAIL, email)
				.set(JaiTicket.JAI_TICKET.PROCESSING, processing)
				.set(JaiTicket.JAI_TICKET.PROCESSED, processed)
				.set(JaiTicket.JAI_TICKET.PROCESSED_ON, processedOn)
				.set(JaiTicket.JAI_TICKET.IS_ACTIVE, isActive)
				.returning()
				.fetchOne();
	}
	
	public JaiTicketRecord createMin(long classId, String issue, String email) {
		
		return dsl.insertInto(JaiTicket.JAI_TICKET)
				.set(JaiTicket.JAI_TICKET.TICKET_CLASS_ID, classId)
				.set(JaiTicket.JAI_TICKET.ISSUE, issue)
				.set(JaiTicket.JAI_TICKET.EMAIL, email)
				.set(JaiTicket.JAI_TICKET.PROCESSING, true)
				.set(JaiTicket.JAI_TICKET.PROCESSED, false)
				.set(JaiTicket.JAI_TICKET.IS_ACTIVE, true)
				.returning()
				.fetchOne();
	}
	
	public JaiTicketRecord setProcessed() {
		
		return dsl.update(JaiTicket.JAI_TICKET)
				.set(JaiTicket.JAI_TICKET.PROCESSING, false)
				.set(JaiTicket.JAI_TICKET.PROCESSED, false)
				.set(JaiTicket.JAI_TICKET.PROCESSED_ON, OffsetDateTime.now())
				.set(JaiTicket.JAI_TICKET.IS_ACTIVE, true)
				.returning()
				.fetchOne();
	}
	
	
}
