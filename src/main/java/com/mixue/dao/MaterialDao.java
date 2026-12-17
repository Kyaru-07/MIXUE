package com.mixue.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Material;
public class MaterialDao {
	public List<Material> list() throws SQLException{
		String sql = "SELECT id, name, unit, unit_price, warn_qty, status FROM material ORDER BY id";
		List<Material> rows = new ArrayList<>();
		try(Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()){
			while(rs.next()) {
				rows.add(map(rs));
			}
		}
		return rows;
	}
	public Material findById(int id) throws SQLException{
		String sql = "SELECT id, name, unit, unit_price, warn_qty, status FROM material WHERE id = ?";
		try(Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)){
			ps.setInt(1, id);
			try(ResultSet rs = ps.executeQuery()){
				return rs.next() ? map(rs) : null;
			}
		}
	}
	public void insert(Material m) throws SQLException{
		String sql = "INSERT INTO material (name, unit, unit_price, warn_qty, status) VALUES (?, ?, ?, ?, ?)";
		try(Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)){
			ps.setString(1, m.getName());
			ps.setString(2, m.getUnit());
			ps.setBigDecimal(3, m.getUnitPrice());
			ps.setBigDecimal(4, m.getWarnQty());
			ps.setInt(5, m.getStatus());
			ps.executeUpdate();
		}
	}
	public void update(Material m) throws SQLException{
		String sql = "UPDATE material SET name = ?, unit = ?, unit_price = ?, warn_qty = ?, status = ? WHERE id = ?";
		try(Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)){
			ps.setString(1, m.getName());
			ps.setString(2, m.getUnit());
			ps.setBigDecimal(3, m.getUnitPrice());
			ps.setBigDecimal(4, m.getWarnQty());
			ps.setInt(5, m.getStatus());
			ps.setInt(6, m.getId());
			ps.executeUpdate();
		}
	}
	private Material map(ResultSet rs) throws SQLException{
		// TODO 自动生成的方法存根
		Material m = new Material();
		m.setId(rs.getInt("id"));
		m.setName(rs.getString("name"));
		m.setUnit(rs.getString("unit"));
		m.setUnitPrice(rs.getBigDecimal("unit_price"));
		m.setWarnQty(rs.getBigDecimal("warn_qty"));
		m.setStatus(rs.getInt("status"));
		return m;
	}
}
