package com.mixue.dao;

import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Kpi;
import com.mixue.bean.Scope;
import com.mixue.bean.StockWarn;
import com.mixue.bean.StoreRank;

public class ReportDao {
	public Kpi todaySummary(Scope scope, Integer storeId, String region) throws SQLException {
		throw new UnsupportedOperationException("D5 实现");
	}

	public List<StoreRank> storeRank(Scope scope, Integer storeId, String region, int limit) throws SQLException {
		throw new UnsupportedOperationException("D5 实现");
	}

	public List<StockWarn> stockWarnings(Scope scope, Integer storeId) throws SQLException {
		throw new UnsupportedOperationException("D5 实现");
	}
}
