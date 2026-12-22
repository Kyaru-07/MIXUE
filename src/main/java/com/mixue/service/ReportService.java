package com.mixue.service;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import com.mixue.bean.Kpi;
import com.mixue.bean.ProductRank;
import com.mixue.bean.Scope;
import com.mixue.bean.StockWarn;
import com.mixue.bean.StoreRank;
import com.mixue.dao.ReportDao;


public final class ReportService {

	private static final ReportDao DAO = new ReportDao();

	private ReportService() {
	}

	public static Kpi todaySummary(Scope scope, Integer storeId, String region) throws SQLException {
		return DAO.todaySummary(scope, storeId, region);
	}

	public static List<StoreRank> storeRank(Scope scope, Integer storeId, String region, int limit)
			throws SQLException {
		return DAO.storeRank(scope, storeId, region, limit);
	}

	public static List<StockWarn> stockWarnings(Scope scope, Integer storeId, String region) throws SQLException {
		return DAO.stockWarnings(scope, storeId, region);
	}

	public static Kpi dailySummary(Scope scope, Integer storeId, String region, Integer staffId)
			throws SQLException {
		return DAO.dailySummary(scope, storeId, region, staffId);
	}

	public static List<ProductRank> productRank(Scope scope, Integer storeId, String region, Integer staffId)
			throws SQLException {
		return DAO.productRank(scope, storeId, region, staffId);
	}

	public static Kpi dailySummary(Scope scope, Integer storeId, String region, Integer staffId,
			LocalDate from, LocalDate to) throws SQLException {
		return DAO.dailySummary(scope, storeId, region, staffId, from, to);
	}

	public static List<ProductRank> productRank(Scope scope, Integer storeId, String region, Integer staffId,
			LocalDate from, LocalDate to) throws SQLException {
		return DAO.productRank(scope, storeId, region, staffId, from, to);
	}
}