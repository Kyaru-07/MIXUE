package com.mixue.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Store;

public class StoreDao {
	private static final String COLS="id,code,name,region,address,phone,status";
	
	public static List<Store> search(String keyword,String region){
		List<Store> out=new ArrayList<>();
		StringBuilder sql=new StringBuilder("select "+COLS+" from store where 1=1");
		List<Object> args=new ArrayList<>();
		if(region!=null) {
			sql.append(" and region=?");
			args.add(region);
		}
		if(keyword!=null) {
			sql.append(" and (code like ? or name like ? or region like ?)");
			String like="%"+keyword+"%";
			args.add(like);
			args.add(like);
			args.add(like);
		}
		sql.append(" order by id");
		try(Connection c=DBUtil.getConnection();
				PreparedStatement ps=c.prepareStatement(sql.toString())){
			for(int i=0;i<args.size();i++) {
				ps.setObject(i+1,args.get(i));
			}
			try(ResultSet rs=ps.executeQuery()){
				while(rs.next()) {
					out.add(mapRow(rs));
				}
			}
		}catch(SQLException e) {
			throw new RuntimeException("查询门店失败",e);
		}
		return out;
	}
	
	/** 库存管理筛选下拉用：全部（或指定）区域的去重列表，按名称排序 */
	public static List<String> listRegions(String region) {
		List<String> out = new ArrayList<>();
		String sql = "select distinct region from store"
				+ (region == null ? "" : " where region=?")
				+ " order by region";
		try(Connection c=DBUtil.getConnection();
				PreparedStatement ps=c.prepareStatement(sql)){
			if(region!=null) {
				ps.setString(1,region);
			}
			try(ResultSet rs=ps.executeQuery()){
				while(rs.next()) {
					out.add(rs.getString(1));
				}
			}
		}catch(SQLException e) {
			throw new RuntimeException("查询区域列表失败",e);
		}
		return out;
	}

	/** 统计某区域下的门店数，用于判断区域经理的区域能否改名/取消 */
	public static int countByRegion(String region) {
		String sql="select count(*) from store where region=?";
		try(Connection c=DBUtil.getConnection();
				PreparedStatement ps=c.prepareStatement(sql)){
			ps.setString(1,region);
			try(ResultSet rs=ps.executeQuery()){
				return rs.next()?rs.getInt(1):0;
			}
		}catch(SQLException e) {
			throw new RuntimeException("统计区域门店失败",e);
		}
	}
	
	public static Store findById(int id) {
		String sql="select "+COLS+" from store where id=?";
		try(Connection c=DBUtil.getConnection();
				PreparedStatement ps=c.prepareStatement(sql)){
			ps.setInt(1, id);
			try(ResultSet rs=ps.executeQuery()){
				return rs.next()?mapRow(rs):null;
			}
		}catch(SQLException e) {
			throw new RuntimeException("查询门店失败",e);
		}
	}
	
	public static boolean existsCode(String code,Integer excludeId) {
		String sql=excludeId==null?
				"select 1 from store where code=? limit 1":
				"select 1 from store where code=? and id<>? limit 1";
		try(Connection c=DBUtil.getConnection();
				PreparedStatement ps=c.prepareStatement(sql)){
			ps.setString(1, code);
			if(excludeId!=null) {
				ps.setInt(2, excludeId);
			}
			try(ResultSet rs=ps.executeQuery()){
				return rs.next();
			}
		}catch(SQLException e) {
			throw new RuntimeException("检查门店编码失败",e);
		}
	}
	public static int insert(Store s) {
		String sql="insert into store(code,name,region,address,phone,status) "
				+ "values(?,?,?,?,?,?)";
		try(Connection c=DBUtil.getConnection();
				PreparedStatement ps=c.prepareStatement(sql)){
			ps.setString(1, s.getCode());
			ps.setString(2, s.getName());
			ps.setString(3, s.getRegion());
			ps.setString(4, s.getAddress());
			ps.setString(5, s.getPhone());
			ps.setInt(6, s.getStatus());
			return ps.executeUpdate();
		}catch(SQLException e) {
            throw new RuntimeException("新增门店失败", e);
        }
	}
	
	public static int update(Store s) {
		String sql="update store set code=?,name=?,region=?,address=?,phone=?,status=? "
				+ "where id=?";
		try(Connection c=DBUtil.getConnection();
				PreparedStatement ps=c.prepareStatement(sql)){
			ps.setString(1, s.getCode());
			ps.setString(2, s.getName());
			ps.setString(3, s.getRegion());
			ps.setString(4, s.getAddress());
			ps.setString(5, s.getPhone());
			ps.setInt(6, s.getStatus());
			ps.setInt(7, s.getId());
			return ps.executeUpdate();
		}catch(SQLException e) {
            throw new RuntimeException("修改门店失败", e);	
        }
	}
	
    private static Store mapRow(ResultSet rs) throws SQLException {
        Store s = new Store();
        s.setId(rs.getInt("id"));
        s.setCode(rs.getString("code"));
        s.setName(rs.getString("name"));
        s.setRegion(rs.getString("region"));
        s.setAddress(rs.getString("address"));
        s.setPhone(rs.getString("phone"));
        s.setStatus(rs.getInt("status"));
        return s;
    }
}
