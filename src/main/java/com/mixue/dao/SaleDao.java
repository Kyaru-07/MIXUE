package com.mixue.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Sale;
import com.mixue.bean.Scope;

public class SaleDao {
	public List<Sale> listByScope(Scope scope, Integer storeId, String region, Integer staffId) throws SQLException {
		String sql = "SELECT x.id, x.store_id, x.product_id, x.qty, x.amount, x.staff_id, x.created_at,"
                + " s.name AS store_name, p.name AS product_name, u.real_name AS staff_name"
                + " FROM sale x"
                + " JOIN store s ON s.id = x.store_id"
                + " JOIN product p ON p.id = x.product_id"
                + " JOIN sys_user u ON u.id = x.staff_id"
                + " WHERE 1 = 1" + scopeSql(scope)
                + " ORDER BY x.created_at DESC, x.id DESC";
        List<Sale> rows = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            if (scope == Scope.REGION) {
                ps.setString(1, region);
            } else if (scope == Scope.STORE) {
                ps.setInt(1, storeId);
            } else if (scope == Scope.SELF) {
                ps.setInt(1, staffId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(map(rs));
                }
            }
        }
        return rows;
	}
	
	public int insert(Connection conn, Sale sale) throws SQLException {
		String sql = "INSERT INTO sale (store_id, product_id, qty, amount, staff_id) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, sale.getStoreId());
            ps.setInt(2, sale.getProductId());
            ps.setInt(3, sale.getQty());
            ps.setBigDecimal(4, sale.getAmount());
            ps.setInt(5, sale.getStaffId());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    sale.setId(keys.getInt(1));
                    return sale.getId();
                }
            }
        }
        return 0;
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

    private Sale map(ResultSet rs) throws SQLException {
        Sale x = new Sale();
        x.setId(rs.getInt("id"));
        x.setStoreId(rs.getInt("store_id"));
        x.setProductId(rs.getInt("product_id"));
        x.setQty(rs.getInt("qty"));
        x.setAmount(rs.getBigDecimal("amount"));
        x.setStaffId(rs.getInt("staff_id"));
        x.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        x.setStoreName(rs.getString("store_name"));
        x.setProductName(rs.getString("product_name"));
        x.setStaffName(rs.getString("staff_name"));
        return x;
    }
}
