package com.mixue.bean;

import java.time.LocalDateTime;

/** 员工离职/复职记录：一条记录对应一次离职，复职只回填 reinstateTime，不删除记录 */
public class LeaveRecord {
	private int id;
	private int userId;
	private String username;
	private String realName;
	private String role;
	private Integer storeId;
	private String region;
	private LocalDateTime leaveTime;
	private LocalDateTime reinstateTime;
	private Integer operatorId;
	private String operatorName;
	private String remark;

	public int getId() {
		return id;
	}

	public void setId(int id) {
		this.id = id;
	}

	public int getUserId() {
		return userId;
	}

	public void setUserId(int userId) {
		this.userId = userId;
	}

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getRealName() {
		return realName;
	}

	public void setRealName(String realName) {
		this.realName = realName;
	}

	public String getRole() {
		return role;
	}

	public void setRole(String role) {
		this.role = role;
	}

	public Integer getStoreId() {
		return storeId;
	}

	public void setStoreId(Integer storeId) {
		this.storeId = storeId;
	}

	public String getRegion() {
		return region;
	}

	public void setRegion(String region) {
		this.region = region;
	}

	public LocalDateTime getLeaveTime() {
		return leaveTime;
	}

	public void setLeaveTime(LocalDateTime leaveTime) {
		this.leaveTime = leaveTime;
	}

	public LocalDateTime getReinstateTime() {
		return reinstateTime;
	}

	public void setReinstateTime(LocalDateTime reinstateTime) {
		this.reinstateTime = reinstateTime;
	}

	public Integer getOperatorId() {
		return operatorId;
	}

	public void setOperatorId(Integer operatorId) {
		this.operatorId = operatorId;
	}

	public String getOperatorName() {
		return operatorName;
	}

	public void setOperatorName(String operatorName) {
		this.operatorName = operatorName;
	}

	public String getRemark() {
		return remark;
	}

	public void setRemark(String remark) {
		this.remark = remark;
	}
}
