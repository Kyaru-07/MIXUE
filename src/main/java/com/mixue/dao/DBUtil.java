package com.mixue.dao;

import java.sql.Connection;
import java.sql.SQLException;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

public final class DBUtil {
	private static final String JNDI_NAME="java:comp/env/jdbc/mixue";
	
	private static final DataSource DS=lookup();
	
	private DBUtil(){}
	
	private static DataSource lookup() {
		try {
			Context ctx=new InitialContext();
			return (DataSource) ctx.lookup(JNDI_NAME);
		}catch(NamingException e) {
			throw new ExceptionInInitializerError("找不到数据源"+JNDI_NAME+
					",请检查META-INF/context.xml和web.xml:"+e.getMessage());
		}
	}
	
	public static Connection getConnection() throws SQLException{
		return DS.getConnection();
	}
}
