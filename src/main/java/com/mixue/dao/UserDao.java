package com.mixue.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.User;

public class UserDao {
	private static final String COLS="id,username,password,salt,real_name,phone,role,"
			+ "store_id,region,status,leave_time,must_change_pwd,created_at";
	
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
	
	public static User findById(int id) {
		String sql="select "+COLS+" from sys_user where id=?";
		try(Connection con=DBUtil.getConnection();
			PreparedStatement ps=con.prepareStatement(sql)){
			ps.setInt(1, id);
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
		Timestamp leaveTs = rs.getTimestamp("leave_time");
		u.setLeaveTime(leaveTs == null ? null : leaveTs.toLocalDateTime());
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
	
	public static List<User> search(String keyword,String region,Integer storeId){
		StringBuilder sql=new StringBuilder("select u.id,u.username,u.password,u.salt,"
				+ "u.real_name,u.phone,u.role,u.store_id,"
				+ "u.region,u.status,u.leave_time,u.must_change_pwd,u.created_at "
				+ "from sys_user u left join store s on u.store_id=s.id where 1=1");
		List<Object> args=new ArrayList<>();
		if(region!=null) {
			sql.append(" and (u.region=? or s.region=?)");
			args.add(region);
			args.add(region);
		}
		if(storeId!=null) {
			sql.append(" and u.store_id=?");
			args.add(storeId);
		}
		if(keyword!=null) {
			sql.append(" and (u.username like ? or u.real_name like ? or u.phone like ?)");
			String like = "%" + keyword + "%";
			args.add(like);
			args.add(like);
			args.add(like);
		}
		sql.append(" order by u.id");
		List<User> out=new ArrayList<>();
		try(Connection con=DBUtil.getConnection();
				PreparedStatement ps=con.prepareStatement(sql.toString())){
			for(int i=0;i<args.size();i++) {
				ps.setObject(i+1, args.get(i));
			}
			try(ResultSet rs=ps.executeQuery()){
				while(rs.next()) {
					out.add(mapRow(rs));
				}
			}
		}catch(SQLException e) {
			throw new RuntimeException("查询员工失败",e);
		}
		return out;
	}
	
	public static boolean existsUsername(String username,Integer excludeId) {
		String sql=excludeId==null?
				"select 1 from sys_user where username=? limit 1":
				"select 1 from sys_user where username=? and id<>? limit 1";
		try(Connection con=DBUtil.getConnection();
				PreparedStatement ps=con.prepareStatement(sql)){
			ps.setString(1, username);
			if(excludeId!=null) {
				ps.setInt(2, excludeId);
			}
			try(ResultSet rs=ps.executeQuery()){
				return rs.next();
			}
		}catch(SQLException e) {
			throw new RuntimeException("检查用户名失败",e);
		}
	}
	
	public static int insert(User u) {
		String sql="insert into sys_user(username,password,salt,real_name,phone,role,"
				+ "store_id,region,status,must_change_pwd,leave_time) values(?,?,?,?,?,?,?,?,?,?,?)";
		try (Connection con = DBUtil.getConnection();
				 PreparedStatement ps = con.prepareStatement(sql)) {
				ps.setString(1, u.getUsername());
				ps.setString(2, u.getPassword());
				ps.setString(3, u.getSalt());
				ps.setString(4, u.getRealName());
				ps.setString(5, u.getPhone());
				ps.setString(6, u.getRole());
				if (u.getStoreId() == null) {
					ps.setNull(7, Types.INTEGER);
				} else {
					ps.setInt(7, u.getStoreId());
				}
				ps.setString(8, u.getRegion());
				ps.setInt(9, u.getStatus());
				ps.setInt(10, u.getMustChangePwd());
				if (u.getLeaveTime() == null) {
					ps.setNull(11, Types.TIMESTAMP);
				} else {
					ps.setTimestamp(11, Timestamp.valueOf(u.getLeaveTime()));
				}
				return ps.executeUpdate();
			} catch (SQLException e) {
				throw new RuntimeException("新增员工失败", e);
			}
	}
	
	public static int update(User u) {
		try (Connection con = DBUtil.getConnection()) {
			return update(con, u);
		} catch (SQLException e) {
			throw new RuntimeException("修改员工失败", e);
		}
	}

	/** 带连接的更新，供 Service 层事务使用 */
	public static int update(Connection con, User u) throws SQLException {
		String sql = "update sys_user set real_name=?,phone=?,role=?,store_id=?,region=?,status=?,leave_time=? where id=?";
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, u.getRealName());
			ps.setString(2, u.getPhone());
			ps.setString(3, u.getRole());
			if (u.getStoreId() == null) {
				ps.setNull(4, Types.INTEGER);
			} else {
				ps.setInt(4, u.getStoreId());
			}
			ps.setString(5, u.getRegion());
			ps.setInt(6, u.getStatus());
			if (u.getLeaveTime() == null) {
				ps.setNull(7, Types.TIMESTAMP);
			} else {
				ps.setTimestamp(7, Timestamp.valueOf(u.getLeaveTime()));
			}
			ps.setInt(8, u.getId());
			return ps.executeUpdate();
		}
	}

	/** 办理离职（status=0 + 记录离职时间）或复职（status=1 + 清空离职时间） */
	public static int updateStatus(int id, int status, java.time.LocalDateTime leaveTime) {
		try (Connection con = DBUtil.getConnection()) {
			return updateStatus(con, id, status, leaveTime);
		} catch (SQLException e) {
			throw new RuntimeException("修改员工状态失败", e);
		}
	}

	/** 带连接的状态更新，供 Service 层事务使用 */
	public static int updateStatus(Connection con, int id, int status, java.time.LocalDateTime leaveTime)
			throws SQLException {
		String sql = "update sys_user set status=?,leave_time=? where id=?";
		try (PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setInt(1, status);
			if (leaveTime == null) {
				ps.setNull(2, Types.TIMESTAMP);
			} else {
				ps.setTimestamp(2, Timestamp.valueOf(leaveTime));
			}
			ps.setInt(3, id);
			return ps.executeUpdate();
		}
	}
	
	public static int resetPassword(int id,String hash,String salt) {
		String sql = "update sys_user set password=?,salt=?,must_change_pwd=1 where id=?";
		try (Connection con = DBUtil.getConnection();
			 PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, hash);
			ps.setString(2, salt);
			ps.setInt(3, id);
			return ps.executeUpdate();
		} catch (SQLException e) {
			throw new RuntimeException("重置密码失败", e);
		}
	}
	
	public static boolean hasActiveRegionManager(String region) {
		String sql="select 1 from sys_user where role='REGION' and status =1 and region=? limit 1";
		try(Connection c=DBUtil.getConnection();
				PreparedStatement ps=c.prepareStatement(sql)){
			ps.setString(1,region);
			try(ResultSet rs=ps.executeQuery()){
				return rs.next();
			}
		}catch(SQLException e) {
			throw new RuntimeException("查询区域经理失败",e);
		}
	}
	
	public static List<String> regionNames(){
		List<String> out=new ArrayList<>();
		String sql="select distinct region from sys_user where role='REGION' and region is"
				+ " not null and region<>'' order by region";
		try(Connection c=DBUtil.getConnection();
			PreparedStatement ps=c.prepareStatement(sql);
			ResultSet rs=ps.executeQuery()){
			while(rs.next()) {
				out.add(rs.getString(1));
			}
		}catch(SQLException e) {
			throw new RuntimeException("查询区域失败",e);
		}
		return out;
	}

	/** 统计某区域内除 excludeId 之外的在职区域经理数 */
	public static int countActiveRegionManagers(String region, Integer excludeId) {
		String sql = "select count(*) from sys_user where role='REGION' and status=1 and region=?"
				+ (excludeId == null ? "" : " and id<>?");
		try (Connection c = DBUtil.getConnection();
				PreparedStatement ps = c.prepareStatement(sql)) {
			ps.setString(1, region);
			if (excludeId != null) {
				ps.setInt(2, excludeId);
			}
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getInt(1) : 0;
			}
		} catch (SQLException e) {
			throw new RuntimeException("统计区域经理失败", e);
		}
	}

	/** 统计某区域内除 excludeId 之外的在职员工数（用于判断区域改名/取消是否还有依赖） */
	public static int countByRegion(String region, Integer excludeId) {
		String sql="select count(*) from sys_user where region=? and status=1"
				+ (excludeId==null?"":" and id<>?");
		try(Connection c=DBUtil.getConnection();
				PreparedStatement ps=c.prepareStatement(sql)){
			ps.setString(1,region);
			if(excludeId!=null) {
				ps.setInt(2,excludeId);
			}
			try(ResultSet rs=ps.executeQuery()){
				return rs.next()?rs.getInt(1):0;
			}
		}catch(SQLException e) {
			throw new RuntimeException("统计区域员工失败",e);
		}
	}

	/** 修改用户名（仅用户名，其它字段不动） */
	public static int updateUsername(int id, String username) {
		String sql = "update sys_user set username=? where id=?";
		try (Connection con = DBUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setString(1, username);
			ps.setInt(2, id);
			return ps.executeUpdate();
		} catch (SQLException e) {
			throw new RuntimeException("修改用户名失败", e);
		}
	}
}
