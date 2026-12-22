package com.mixue.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Supplier;

public class SupplierDao {
	private static final String COLS = "id,name,contact,phone,region,address,status,remark,created_at";

	public List<Supplier> list(String keyword) throws SQLException {
		StringBuilder sql = new StringBuilder("SELECT " + COLS + " FROM supplier WHERE 1=1");
		List<Object> args = new ArrayList<>();
		if (keyword != null) {
			sql.append(" AND (name LIKE ? OR contact LIKE ? OR phone LIKE ?)");
			String like = "%" + keyword + "%";
			args.add(like);
			args.add(like);
			args.add(like);
		}
		sql.append(" ORDER BY id");
		List<Supplier> out = new ArrayList<>();
		try (Connection con = DBUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql.toString())) {
			for (int i = 0; i < args.size(); i++) {
				ps.setObject(i + 1, args.get(i));
			}
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					out.add(map(rs));
				}
			}
		}
		return out;
	}

	/** 入库下拉用：只返回启用中的供应商 */
	public List<Supplier> listEnabled() throws SQLException {
		String sql = "SELECT " + COLS + " FROM supplier WHERE status=1 ORDER BY name";
		List<Supplier> out = new ArrayList<>();
		try (Connection con = DBUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					out.add(map(rs));
				}
			}
		}
		return out;
	}

	public Supplier findById(int id) throws SQLException {
		String sql = "SELECT " + COLS + " FROM supplier WHERE id=?";
		try (Connection con = DBUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setInt(1, id);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? map(rs) : null;
			}
		}
	}

	public boolean existsName(String name, Integer excludeId) throws SQLException {
		String sql = excludeId == null
				? "SELECT 1 FROM supplier WHERE name=? LIMIT 1"
				: "SELECT 1 FROM supplier WHERE name=? AND id<>? LIMIT 1";
		try (Connection con = DBUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, name);
			if (excludeId != null) {
				ps.setInt(2, excludeId);
			}
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next();
			}
		}
	}

	public int insert(Supplier s) throws SQLException {
		String sql = "INSERT INTO supplier(name,contact,phone,region,address,status,remark) VALUES(?,?,?,?,?,?,?)";
		try (Connection con = DBUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, s.getName());
			ps.setString(2, s.getContact());
			ps.setString(3, s.getPhone());
			ps.setString(4, s.getRegion());
			ps.setString(5, s.getAddress());
			ps.setInt(6, s.getStatus());
			ps.setString(7, s.getRemark());
			return ps.executeUpdate();
		}
	}

	public int update(Supplier s) throws SQLException {
		String sql = "UPDATE supplier SET name=?,contact=?,phone=?,region=?,address=?,status=?,remark=? WHERE id=?";
		try (Connection con = DBUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, s.getName());
			ps.setString(2, s.getContact());
			ps.setString(3, s.getPhone());
			ps.setString(4, s.getRegion());
			ps.setString(5, s.getAddress());
			ps.setInt(6, s.getStatus());
			ps.setString(7, s.getRemark());
			ps.setInt(8, s.getId());
			return ps.executeUpdate();
		}
	}

	private Supplier map(ResultSet rs) throws SQLException {
		Supplier s = new Supplier();
		s.setId(rs.getInt("id"));
		s.setName(rs.getString("name"));
		s.setContact(rs.getString("contact"));
		s.setPhone(rs.getString("phone"));
		s.setRegion(rs.getString("region"));
		s.setAddress(rs.getString("address"));
		s.setStatus(rs.getInt("status"));
		s.setRemark(rs.getString("remark"));
		Timestamp ts = rs.getTimestamp("created_at");
		s.setCreatedAt(ts == null ? null : ts.toLocalDateTime());
		return s;
	}
}
