package com.mixue.dao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Kpi;
import com.mixue.bean.ProductRank;
import com.mixue.bean.Scope;
import com.mixue.bean.StockWarn;
import com.mixue.bean.StoreRank;

public class ReportDao {
	public Kpi todaySummary(Scope scope, Integer storeId, String region) throws SQLException {
		return summary(scope,storeId,region,null);
	}
	
	public Kpi dailySummary(Scope scope,Integer storeId,String region,Integer staffId)
		throws SQLException{
		return summary(scope,storeId,region,staffId);
	}
	
	/** 按区间汇总（含首尾两天）：报表页用 */
	public Kpi dailySummary(Scope scope,Integer storeId,String region,Integer staffId,LocalDate from,LocalDate to)
		throws SQLException{
		String sql = "SELECT COALESCE(SUM(x.amount), 0) AS amount, COALESCE(SUM(x.qty), 0) AS cups"
				+ " FROM sale x JOIN store s ON s.id = x.store_id"
				+ " WHERE x.created_at >= ? AND x.created_at < ?"
				+ scopeSql(scope);
		Kpi k = new Kpi();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setTimestamp(1, fromOf(from));
			ps.setTimestamp(2, toOf(to));
			bindScope(ps, 3, scope, storeId, region, staffId);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					k.setAmount(rs.getBigDecimal("amount"));
					k.setCups(rs.getInt("cups"));
				}
			}
		}
		k.setAvgPrice(avg(k.getAmount(), k.getCups()));
		return k;
	}
	
	private Kpi summary(Scope scope, Integer storeId, String region, Integer staffId) throws SQLException {
		String sql = "SELECT COALESCE(SUM(x.amount), 0) AS amount, COALESCE(SUM(x.qty), 0) AS cups"
				+ " FROM sale x JOIN store s ON s.id = x.store_id"
				+ " WHERE x.created_at >= CURDATE() AND x.created_at < CURDATE() + INTERVAL 1 DAY"
				+ scopeSql(scope);
		Kpi k = new Kpi();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bindScope(ps, 1, scope, storeId, region, staffId);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					k.setAmount(rs.getBigDecimal("amount"));
					k.setCups(rs.getInt("cups"));
				}
			}
		}
		k.setAvgPrice(avg(k.getAmount(), k.getCups()));
		return k;
	}

	public List<StoreRank> storeRank(Scope scope, Integer storeId, String region, int limit) throws SQLException {
		String sql = "SELECT s.id AS store_id, s.name AS store_name, s.region,"
				+ " COALESCE(SUM(x.amount), 0) AS amount, COALESCE(SUM(x.qty), 0) AS cups"
				+ " FROM store s"
				+ " LEFT JOIN sale x ON x.store_id = s.id"
				+ "   AND x.created_at >= CURDATE() AND x.created_at < CURDATE() + INTERVAL 1 DAY"
				+ " WHERE 1 = 1" + scopeSql(scope)
				+ " GROUP BY s.id, s.name, s.region"
				+ " ORDER BY amount DESC, s.id"
				+ " LIMIT ?";
		List<StoreRank> rows = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			int i = bindScope(ps, 1, scope, storeId, region, null);
			ps.setInt(i, limit);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					StoreRank r = new StoreRank();
					r.setStoreId(rs.getInt("store_id"));
					r.setStoreName(rs.getString("store_name"));
					r.setRegion(rs.getString("region"));
					r.setAmount(rs.getBigDecimal("amount"));
					r.setCups(rs.getInt("cups"));
					rows.add(r);
				}
			}
		}
		return rows;
	}

	public List<StockWarn> stockWarnings(Scope scope, Integer storeId,String region) throws SQLException {
		String sql = "SELECT s.id AS store_id, s.name AS store_name,"
				+ " m.id AS material_id, m.name AS material_name, m.unit,"
				+ " k.qty, m.warn_qty"
				+ " FROM stock k"
				+ " JOIN store s ON s.id = k.store_id"
				+ " JOIN material m ON m.id = k.material_id"
				+ " WHERE k.qty < m.warn_qty" + scopeSql(scope)
				+ " ORDER BY s.id, m.id";
		List<StockWarn> rows = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bindScope(ps, 1, scope, storeId, region, null);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					StockWarn w = new StockWarn();
					w.setStoreId(rs.getInt("store_id"));
					w.setStoreName(rs.getString("store_name"));
					w.setMaterialId(rs.getInt("material_id"));
					w.setMaterialName(rs.getString("material_name"));
					w.setUnit(rs.getString("unit"));
					w.setQty(rs.getBigDecimal("qty"));
					w.setWarnQty(rs.getBigDecimal("warn_qty"));
					rows.add(w);
				}
			}
		}
		return rows;
	}
	
	public List<ProductRank> productRank(Scope scope, Integer storeId, String region, Integer staffId)
			throws SQLException {
		String sql = "SELECT p.id AS product_id, p.name AS product_name,"
				+ " COALESCE(SUM(x.qty), 0) AS cups, COALESCE(SUM(x.amount), 0) AS amount"
				+ " FROM sale x"
				+ " JOIN product p ON p.id = x.product_id"
				+ " JOIN store s ON s.id = x.store_id"
				+ " WHERE x.created_at >= CURDATE() AND x.created_at < CURDATE() + INTERVAL 1 DAY"
				+ scopeSql(scope)
				+ " GROUP BY p.id, p.name"
				+ " ORDER BY cups DESC, p.id";
		List<ProductRank> rows = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bindScope(ps, 1, scope, storeId, region, staffId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					ProductRank r = new ProductRank();
					r.setProductId(rs.getInt("product_id"));
					r.setProductName(rs.getString("product_name"));
					r.setCups(rs.getInt("cups"));
					r.setAmount(rs.getBigDecimal("amount"));
					rows.add(r);
				}
			}
		}
		return rows;
	}
	
	/** 按区间统计商品销量（含首尾两天）：报表页用 */
	public List<ProductRank> productRank(Scope scope, Integer storeId, String region, Integer staffId,
			LocalDate from, LocalDate to) throws SQLException {
		String sql = "SELECT p.id AS product_id, p.name AS product_name,"
				+ " COALESCE(SUM(x.qty), 0) AS cups, COALESCE(SUM(x.amount), 0) AS amount"
				+ " FROM sale x"
				+ " JOIN product p ON p.id = x.product_id"
				+ " JOIN store s ON s.id = x.store_id"
				+ " WHERE x.created_at >= ? AND x.created_at < ?"
				+ scopeSql(scope)
				+ " GROUP BY p.id, p.name"
				+ " ORDER BY cups DESC, p.id";
		List<ProductRank> rows = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setTimestamp(1, fromOf(from));
			ps.setTimestamp(2, toOf(to));
			bindScope(ps, 3, scope, storeId, region, staffId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					ProductRank r = new ProductRank();
					r.setProductId(rs.getInt("product_id"));
					r.setProductName(rs.getString("product_name"));
					r.setCups(rs.getInt("cups"));
					r.setAmount(rs.getBigDecimal("amount"));
					rows.add(r);
				}
			}
		}
		return rows;
	}
	
	private Timestamp fromOf(LocalDate d) {
		return Timestamp.valueOf(d.atStartOfDay());
	}

	private Timestamp toOf(LocalDate d) {
		return Timestamp.valueOf(d.plusDays(1).atStartOfDay());
	}

	private String scopeSql(Scope scope) {
		if (scope == Scope.REGION) {
			return " AND s.region = ?";
		}
		if (scope == Scope.STORE) {
			return " AND s.id = ?";
		}
		if (scope == Scope.SELF) {
			return " AND x.staff_id = ?";
		}
		return "";
	}

	private int bindScope(PreparedStatement ps, int i, Scope scope, Integer storeId, String region,
			Integer staffId) throws SQLException {
		if (scope == Scope.REGION) {
			ps.setString(i++, region);
		} else if (scope == Scope.STORE) {
			ps.setInt(i++, storeId);
		} else if (scope == Scope.SELF) {
			ps.setInt(i++, staffId == null ? -1 : staffId);
		}
		return i;
	}

	private BigDecimal avg(BigDecimal amount, int cups) {
		if (amount == null || cups <= 0) {
			return BigDecimal.ZERO;
		}
		return amount.divide(BigDecimal.valueOf(cups), 2, RoundingMode.HALF_UP);
	}
}
