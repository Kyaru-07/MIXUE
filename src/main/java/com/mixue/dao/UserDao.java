package com.mixue.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

import com.mixue.bean.User;

public class UserDao {
	private static final String COLS="id,username,password,salt,real_name,phone,role,"
			+ "store_id,region,status,must_change_pwd,created_at";
	
	public static User findByUsername(String username) {
		String sql="select "+COLS+" from sys_user where username= ? limit 1";
		try(Connection con=DBUtil.getConnection();
			PreparedStatement ps=con.prepareStatement(sql)){
			ps.setString(1, username);
			try(ResultSet rs=ps.executeQuery()){
				return rs.next()?mapRow(rs):null;
			}
		}catch(SQLException e) {
			throw new RuntimeException("查询用户失败",e);
		}
	}
	
	private static User mapRow(ResultSet rs) throws SQLException{
		User u=new User();
		u.setId(rs.getInt("id"));
		u.setUsername(rs.getString("username"));
		u.setPassword(rs.getString("password"));
		u.setSalt(rs.getString("salt"));
		u.setRealName(rs.getString("real_name"));
		u.setPhone(rs.getString("phone"));
		u.setRole(rs.getString("role"));
		int storeId = rs.getInt("store_id");
		u.setStoreId(rs.wasNull() ? null : storeId);
		u.setRegion(rs.getString("region"));
		u.setStatus(rs.getInt("status"));
		u.setMustChangePwd(rs.getInt("must_change_pwd"));
		Timestamp ts = rs.getTimestamp("created_at");
		u.setCreatedAt(ts == null ? null : ts.toLocalDateTime());
		return u;
	}
	
	public static int count() {
		String sql="select count(*) from sys_user";
		try(Connection con=DBUtil.getConnection();
			PreparedStatement ps=con.prepareStatement(sql);
			ResultSet rs=ps.executeQuery()){
					return rs.next()?rs.getInt(1):0;
		}catch(SQLException e) {
			throw new RuntimeException("查询用户失败",e);
		}
	}
	
	public static boolean insertBoss(String username,String passwordHash,String salt) {
		String sql="insert ignore into sys_user "+
				"(username,password,salt,real_name,role,status,must_change_pwd) "+
				"values (?,?,?,'老板','BOSS',1,1)";
		try(Connection con=DBUtil.getConnection();
				PreparedStatement ps=con.prepareStatement(sql)){
			ps.setString(1,username);
			ps.setString(2,passwordHash);
			ps.setString(3,salt);
			return ps.executeUpdate()>0;
		}catch(SQLException e) {
			throw new RuntimeException("创建老板账号失败",e);
		}
	}
	
	public static int updatePassword(int id,String hash,String salt) {
		String sql="update sys_user set password=?,salt=?,must_change_pwd=0 where id=?";
		try(Connection con=DBUtil.getConnection();
			PreparedStatement ps=con.prepareStatement(sql)){
			ps.setString(1, hash);
			ps.setString(2, salt);
			ps.setInt(3, id);
			return ps.executeUpdate();
		}catch(SQLException e) {
			throw new RuntimeException("修改密码失败",e);
		}
	}
}
