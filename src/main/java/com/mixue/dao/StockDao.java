package com.mixue.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Scope;
import com.mixue.bean.StockLog;
import com.mixue.bean.StockView;

public class StockDao {
	public List<StockView> listByScope(Scope scope, Integer storeId, String region) throws SQLException {
		return listByScope(scope, storeId, region, null, null);
	}

	/** filterRegion / filterStore：库存管理页筛选（仅 ALL 范围生效），null 表示不过滤 */
	public List<StockView> listByScope(Scope scope, Integer storeId, String region, Integer filterStore, String filterRegion) throws SQLException {
		String sql = "SELECT k.id, k.store_id, k.material_id, k.qty,"
                + " s.name AS store_name, m.name AS material_name,"
                + " m.unit, m.warn_qty, m.unit_price"
                + " FROM stock k"
                + " JOIN store s ON s.id = k.store_id"
                + " JOIN material m ON m.id = k.material_id"
                + " WHERE 1 = 1" + scopeSql(scope)
                + (filterStore != null && filterStore > 0 ? " AND k.store_id = ?" : "")
                + (filterRegion != null && !filterRegion.isEmpty() && scope == Scope.ALL ? " AND s.region = ?" : "")
                + " ORDER BY k.store_id, k.material_id";
        List<StockView> rows = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = bindScope(ps, 1, scope, storeId, region);
            if (filterStore != null && filterStore > 0) {
                ps.setInt(i++, filterStore);
            }
            if (filterRegion != null && !filterRegion.isEmpty() && scope == Scope.ALL) {
                ps.setString(i, filterRegion);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(mapView(rs));
                }
            }
        }
        return rows;
	}

	public StockView findByStoreAndMaterial(Connection conn, int storeId, int materialId) throws SQLException {
		String sql = "SELECT k.id, k.store_id, k.material_id, k.qty,"
                + " s.name AS store_name, m.name AS material_name,"
                + " m.unit, m.warn_qty, m.unit_price"
                + " FROM stock k"
                + " JOIN store s ON s.id = k.store_id"
                + " JOIN material m ON m.id = k.material_id"
                + " WHERE k.store_id = ? AND k.material_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, storeId);
            ps.setInt(2, materialId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapView(rs) : null;
            }
        }
	}

	public void addQty(Connection conn, int storeId, int materialId, BigDecimal delta) throws SQLException {
		String sql = "UPDATE stock SET qty = qty + ? WHERE store_id = ? AND material_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, delta);
            ps.setInt(2, storeId);
            ps.setInt(3, materialId);
            if (ps.executeUpdate() > 0) {
                return;
            }
        }
        String insert = "INSERT INTO stock (store_id, material_id, qty) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(insert)) {
            ps.setInt(1, storeId);
            ps.setInt(2, materialId);
            ps.setBigDecimal(3, delta);
            ps.executeUpdate();
        }
	}

	public void setQty(Connection conn, int storeId, int materialId, BigDecimal qty) throws SQLException {
		String sql = "UPDATE stock SET qty = ? WHERE store_id = ? AND material_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, qty);
            ps.setInt(2, storeId);
            ps.setInt(3, materialId);
            ps.executeUpdate();
        }
	}

	/**
	 * 出品扣料：只有库存足够时才扣（条件更新，避免先查后减的并发问题）。
	 * 返回 true 表示扣减成功；false 表示库存不足或该门店没有该原料库存。
	 */
	public boolean deduct(Connection conn, int storeId, int materialId, BigDecimal need) throws SQLException {
		String sql = "UPDATE stock SET qty = qty - ? WHERE store_id = ? AND material_id = ? AND qty >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, need);
            ps.setInt(2, storeId);
            ps.setInt(3, materialId);
            ps.setBigDecimal(4, need);
            return ps.executeUpdate() == 1;
        }
	}

	public void insertLog(Connection conn, StockLog log) throws SQLException {
		String sql = "INSERT INTO stock_log (store_id, material_id, change_qty, type, supplier_id, ref_id, operator_id, remark)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, log.getStoreId());
            ps.setInt(2, log.getMaterialId());
            ps.setBigDecimal(3, log.getChangeQty());
            ps.setString(4, log.getType());
            if (log.getSupplierId() == null) {
                ps.setNull(5, Types.INTEGER);
            } else {
                ps.setInt(5, log.getSupplierId());
            }
            if (log.getRefId() == null) {
                ps.setNull(6, Types.INTEGER);
            } else {
                ps.setInt(6, log.getRefId());
            }
            ps.setInt(7, log.getOperatorId());
            ps.setString(8, log.getRemark());
            ps.executeUpdate();
        }
	}

	public List<StockLog> listLogs(Scope scope, Integer storeId, String region, int limit) throws SQLException {
		return listLogs(scope, storeId, region, limit, null, null);
	}

	public List<StockLog> listLogs(Scope scope, Integer storeId, String region, int limit, Integer filterStore, String filterRegion) throws SQLException {
		String sql = "SELECT l.id, l.store_id, l.material_id, l.change_qty, l.type, l.supplier_id, l.ref_id,"
                + " l.operator_id, l.remark, l.created_at,"
                + " s.name AS store_name, m.name AS material_name, sp.name AS supplier_name"
                + " FROM stock_log l"
                + " JOIN store s ON s.id = l.store_id"
                + " JOIN material m ON m.id = l.material_id"
                + " LEFT JOIN supplier sp ON sp.id = l.supplier_id"
                + " WHERE 1 = 1" + scopeSql(scope)
                + (filterStore != null && filterStore > 0 ? " AND l.store_id = ?" : "")
                + (filterRegion != null && !filterRegion.isEmpty() && scope == Scope.ALL ? " AND s.region = ?" : "")
                + " ORDER BY l.created_at DESC, l.id DESC"
                + " LIMIT ?";
        List<StockLog> rows = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = bindScope(ps, 1, scope, storeId, region);
            if (filterStore != null && filterStore > 0) {
                ps.setInt(i++, filterStore);
            }
            if (filterRegion != null && !filterRegion.isEmpty() && scope == Scope.ALL) {
                ps.setString(i++, filterRegion);
            }
            ps.setInt(i, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(mapLog(rs));
                }
            }
        }
        return rows;
	}
	
	private String scopeSql(Scope scope) {
        if (scope == Scope.REGION) {
            return " AND s.region = ?";
        }
        if (scope == Scope.STORE || scope == Scope.SELF) {
            // stock / stock_log 没有 staff_id：店长按本店；店员按本店只读（前期分析 2.2：库存查询 ○本店只读）
            return " AND s.id = ?";
        }
        return "";
    }

    private int bindScope(PreparedStatement ps, int i, Scope scope, Integer storeId, String region)
            throws SQLException {
        if (scope == Scope.REGION) {
            ps.setString(i++, region);
        } else if (scope == Scope.STORE || scope == Scope.SELF) {
            ps.setInt(i++, storeId);
        }
        return i;
    }

    private StockView mapView(ResultSet rs) throws SQLException {
        StockView v = new StockView();
        v.setId(rs.getInt("id"));
        v.setStoreId(rs.getInt("store_id"));
        v.setStoreName(rs.getString("store_name"));
        v.setMaterialId(rs.getInt("material_id"));
        v.setMaterialName(rs.getString("material_name"));
        v.setUnit(rs.getString("unit"));
        v.setQty(rs.getBigDecimal("qty"));
        v.setWarnQty(rs.getBigDecimal("warn_qty"));
        v.setUnitPrice(rs.getBigDecimal("unit_price"));
        return v;
    }

    private StockLog mapLog(ResultSet rs) throws SQLException {
        StockLog l = new StockLog();
        l.setId(rs.getInt("id"));
        l.setStoreId(rs.getInt("store_id"));
        l.setMaterialId(rs.getInt("material_id"));
        l.setChangeQty(rs.getBigDecimal("change_qty"));
        l.setType(rs.getString("type"));
        int sup = rs.getInt("supplier_id");
        l.setSupplierId(rs.wasNull() ? null : sup);
        l.setSupplierName(rs.getString("supplier_name"));
        int ref = rs.getInt("ref_id");
        l.setRefId(rs.wasNull() ? null : ref);
        l.setOperatorId(rs.getInt("operator_id"));
        l.setRemark(rs.getString("remark"));
        l.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        l.setStoreName(rs.getString("store_name"));
        l.setMaterialName(rs.getString("material_name"));
        return l;
    }
}
