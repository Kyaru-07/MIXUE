package com.mixue.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Sale;
import com.mixue.bean.Scope;

public class SaleDao {
	public List<Sale> listByScope(Scope scope, Integer storeId, String region, Integer staffId) throws SQLException {
		throw new UnsupportedOperationException("D4 实现");
	}
	
	public void insert(Connection conn, Sale sale) throws SQLException {
		throw new UnsupportedOperationException("D4 实现");
	}

}
