package com.jaiagent.agent.db;

import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import javax.sql.DataSource;

public abstract class BaseRepository {
    protected final DSLContext dsl;

    protected BaseRepository(DataSource dataSource) {
        // SQLDialect.POSTGRES optimizes for TIMESTAMPTZ and BIGSERIAL
        this.dsl = DSL.using(dataSource, org.jooq.SQLDialect.POSTGRES);
    }
}