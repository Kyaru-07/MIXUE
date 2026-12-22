package com.mixue.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Product;

public class ProductDao {
	public List<Product> listAll() throws SQLException {
		List<Product> rows = new ArrayList<>();
		String sql = "SELECT id, name, price, status FROM product ORDER BY id";
		try(Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()){
			while(rs.next()) {
				rows.add(map(rs));
			}
		}
		return rows;
	}

	public Product findById(int id) throws SQLException {
		String sql = "SELECT id, name, price, status FROM product WHERE id = ?";
		try(Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)){
			ps.setInt(1, id);
			try(ResultSet rs = ps.executeQuery()){
				return rs.next() ? map(rs) : null;				
			}
		}
	}

	public void insert(Product p) throws SQLException {
		try (Connection conn = DBUtil.getConnection()) {
			insert(conn, p);
		}
	}

	/** 在给定连接上插入商品，并把自增 id 回填到 p 上（保存配方要用） */
	public int insert(Connection conn, Product p) throws SQLException {
		String sql = "INSERT INTO product (name, price, status) VALUES (?, ?, ?)";
		try(PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)){
			ps.setString(1, p.getName());
			ps.setBigDecimal(2, p.getPrice());
			ps.setInt(3, p.getStatus());
			ps.executeUpdate();
			try (ResultSet keys = ps.getGeneratedKeys()) {
				if (keys.next()) {
					p.setId(keys.getInt(1));
					return p.getId();
				}
			}
		}
		return 0;
	}

	public void update(Product p) throws SQLException {
		try (Connection conn = DBUtil.getConnection()) {
			update(conn, p);
		}
	}

	public int update(Connection conn, Product p) throws SQLException {
		String sql = "UPDATE product SET name = ?, price = ?, status = ? WHERE id = ?";
		try(PreparedStatement ps = conn.prepareStatement(sql)){
			ps.setString(1, p.getName());
			ps.setBigDecimal(2, p.getPrice());
			ps.setInt(3, p.getStatus());
			ps.setInt(4, p.getId());
			return ps.executeUpdate();
		}
	}
	
	private Product map(ResultSet rs) throws SQLException{
		Product p = new Product();
		p.setId(rs.getInt("id"));
		p.setName(rs.getString("name"));
		p.setPrice(rs.getBigDecimal("price"));
		p.setStatus(rs.getInt("status"));
		return p;
	}
}
