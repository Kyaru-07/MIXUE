package com.mixue.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.LeaveRecord;

public class LeaveRecordDao {
	/** 写入一条离职记录（由调用方管理事务） */
	public static int insert(Connection conn, LeaveRecord r) throws SQLException {
		String sql = "insert into user_leave_record(user_id,username,real_name,role,store_id,region,"
				+ "leave_time,reinstate_time,operator_id,operator_name,remark) values(?,?,?,?,?,?,?,?,?,?,?)";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, r.getUserId());
			ps.setString(2, r.getUsername());
			ps.setString(3, r.getRealName());
			ps.setString(4, r.getRole());
			if (r.getStoreId() == null) {
				ps.setNull(5, Types.INTEGER);
			} else {
				ps.setInt(5, r.getStoreId());
			}
			ps.setString(6, r.getRegion());
			ps.setTimestamp(7, Timestamp.valueOf(r.getLeaveTime()));
			if (r.getReinstateTime() == null) {
				ps.setNull(8, Types.TIMESTAMP);
			} else {
				ps.setTimestamp(8, Timestamp.valueOf(r.getReinstateTime()));
			}
			if (r.getOperatorId() == null) {
				ps.setNull(9, Types.INTEGER);
			} else {
				ps.setInt(9, r.getOperatorId());
			}
			ps.setString(10, r.getOperatorName());
			ps.setString(11, r.getRemark());
			return ps.executeUpdate();
		}
	}

	/** 复职：给该员工最新一条未复职的记录回填复职时间，记录本身保留 */
	public static int closeOpen(Connection conn, int userId, LocalDateTime reinstateTime) throws SQLException {
		String sql = "update user_leave_record set reinstate_time=? "
				+ "where user_id=? and reinstate_time is null";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setTimestamp(1, Timestamp.valueOf(reinstateTime));
			ps.setInt(2, userId);
			return ps.executeUpdate();
		}
	}

	/** 某个员工的全部离职记录，按离职时间倒序 */
	public static List<LeaveRecord> listByUser(int userId) {
		String sql = "select id,user_id,username,real_name,role,store_id,region,leave_time,"
				+ "reinstate_time,operator_id,operator_name,remark from user_leave_record "
				+ "where user_id=? order by leave_time desc, id desc";
		List<LeaveRecord> out = new ArrayList<>();
		try (Connection con = DBUtil.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {
			ps.setInt(1, userId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					out.add(mapRow(rs));
				}
			}
		} catch (SQLException e) {
			throw new RuntimeException("查询离职记录失败", e);
		}
		return out;
	}

	private static LeaveRecord mapRow(ResultSet rs) throws SQLException {
		LeaveRecord r = new LeaveRecord();
		r.setId(rs.getInt("id"));
		r.setUserId(rs.getInt("user_id"));
		r.setUsername(rs.getString("username"));
		r.setRealName(rs.getString("real_name"));
		r.setRole(rs.getString("role"));
		int storeId = rs.getInt("store_id");
		r.setStoreId(rs.wasNull() ? null : storeId);
		r.setRegion(rs.getString("region"));
		Timestamp leaveTs = rs.getTimestamp("leave_time");
		r.setLeaveTime(leaveTs == null ? null : leaveTs.toLocalDateTime());
		Timestamp reinstateTs = rs.getTimestamp("reinstate_time");
		r.setReinstateTime(reinstateTs == null ? null : reinstateTs.toLocalDateTime());
		int operatorId = rs.getInt("operator_id");
		r.setOperatorId(rs.wasNull() ? null : operatorId);
		r.setOperatorName(rs.getString("operator_name"));
		r.setRemark(rs.getString("remark"));
		return r;
	}
}
