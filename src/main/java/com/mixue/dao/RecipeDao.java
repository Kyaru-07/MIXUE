package com.mixue.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Recipe;

public class RecipeDao {
	public List<Recipe> listByProduct(int productId) throws SQLException {
		try (Connection conn = DBUtil.getConnection()) {
			return listByProduct(conn, productId);
		}
	}

	/** 在已有连接上查询配方（出品扣料时在事务里用） */
	public List<Recipe> listByProduct(Connection conn, int productId) throws SQLException {
		String sql = "SELECT r.id, r.product_id, r.material_id, r.qty_per_unit,"
				+ " m.name AS material_name, m.unit"
				+ " FROM recipe r JOIN material m ON m.id = r.material_id"
				+ " WHERE r.product_id = ? ORDER BY r.material_id";
		List<Recipe> rows = new ArrayList<>();
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, productId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					Recipe r = new Recipe();
					r.setId(rs.getInt("id"));
					r.setProductId(rs.getInt("product_id"));
					r.setMaterialId(rs.getInt("material_id"));
					r.setQtyPerUnit(rs.getBigDecimal("qty_per_unit"));
					r.setMaterialName(rs.getString("material_name"));
					r.setUnit(rs.getString("unit"));
					rows.add(r);
				}
			}
		}
		return rows;
	}

	/** 整体替换某商品的配方：先删后插（在事务里调用） */
	public void replaceForProduct(Connection conn, int productId, List<Recipe> rows) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement("DELETE FROM recipe WHERE product_id = ?")) {
			ps.setInt(1, productId);
			ps.executeUpdate();
		}
		String sql = "INSERT INTO recipe (product_id, material_id, qty_per_unit) VALUES (?, ?, ?)";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			for (Recipe r : rows) {
				ps.setInt(1, productId);
				ps.setInt(2, r.getMaterialId());
				ps.setBigDecimal(3, r.getQtyPerUnit());
				ps.addBatch();
			}
			ps.executeBatch();
		}
	}
}
