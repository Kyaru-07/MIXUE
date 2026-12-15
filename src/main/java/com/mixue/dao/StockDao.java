package com.mixue.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Scope;
import com.mixue.bean.StockLog;
import com.mixue.bean.StockView;

public class StockDao {
	public List<StockView> listByScope(Scope scope, Integer storeId, String region) throws SQLException {
		throw new UnsupportedOperationException("D3 实现");
	}

	public StockView findByStoreAndMaterial(Connection conn, int storeId, int materialId) throws SQLException {
		throw new UnsupportedOperationException("D3 实现");
	}

	public void addQty(Connection conn, int storeId, int materialId, BigDecimal delta) throws SQLException {
		throw new UnsupportedOperationException("D3 实现");
	}

	public void setQty(Connection conn, int storeId, int materialId, BigDecimal qty) throws SQLException {
		throw new UnsupportedOperationException("D3 实现");
	}

	public void insertLog(Connection conn, StockLog log) throws SQLException {
		throw new UnsupportedOperationException("D3 实现");
	}

	public List<StockLog> listLogs(Scope scope, Integer storeId, String region, int limit) throws SQLException {
		throw new UnsupportedOperationException("D3 实现");
	}
}
