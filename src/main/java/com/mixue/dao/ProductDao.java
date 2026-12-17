package com.mixue.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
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
		String sql = "INSERT INTO product (name, price, status) VALUES (?, ?, ?)";
		try(Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)){
			ps.setString(1, p.getName());
			ps.setBigDecimal(2, p.getPrice());
			ps.setInt(3, p.getStatus());
			ps.executeUpdate();
		}
	}

	public void update(Product p) throws SQLException {
		String sql = "UPDATE product SET name = ?, price = ?, status = ? WHERE id = ?";
		try(Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)){
			ps.setString(1, p.getName());
			ps.setBigDecimal(2, p.getPrice());
			ps.setInt(3, p.getStatus());
			ps.setInt(4, p.getId());
			ps.executeUpdate();
		}
	}
	
	private Product map(ResultSet rs) throws SQLException{
		// TODO 自动生成的方法存根
		Product p = new Product();
		p.setId(rs.getInt("id"));
		p.setName(rs.getString("name"));
		p.setPrice(rs.getBigDecimal("price"));
		p.setStatus(rs.getInt("status"));
		return p;
	}
}
