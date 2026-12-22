package com.mixue.service;


import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.LeaveRecord;
import com.mixue.bean.Perm;
import com.mixue.bean.Role;
import com.mixue.bean.Store;
import com.mixue.bean.User;
import com.mixue.dao.DBUtil;
import com.mixue.dao.LeaveRecordDao;
import com.mixue.dao.StoreDao;
import com.mixue.dao.UserDao;
import com.mixue.util.HashUtil;
import com.mixue.util.Validate;

public class UserService {
	private static final String BOSS_USERNAME="boss";
	private static final String BOSS_INIT_PWD="Mixue@2026";
	private static final String INIT_PWD="Mixue@2026";
	
	private static final SecureRandom RND=new SecureRandom();
	private static final char[] HEX="0123456789abcdef".toCharArray();
	
	public static LoginResult login(String username,String password) {
		if(username==null||username.isEmpty()) {
			return LoginResult.fail("username","请输入用户名");
		}
		if(password==null||password.isEmpty()) {
			return LoginResult.fail("password","请输入密码");
		}

		ensureBoss();

		User user=UserDao.findByUsername(username);
		if(user==null) {
			return LoginResult.fail("username","用户名不存在");
		}
		
		if(!HashUtil.sha256(user.getSalt()+password).equals(user.getPassword())){
			return LoginResult.fail("password","密码错误");
		}
		if(user.getStatus()==0) {
			return LoginResult.fail("username","该账户已停用（已离职），请联系人事经理");
		}
		return LoginResult.ok(user);
	}
	
	private static void ensureBoss() {
		if(UserDao.count()>0) {
			return;
		}
		String salt=newSalt();
		UserDao.insertBoss(BOSS_USERNAME, HashUtil.sha256(salt+BOSS_INIT_PWD), salt);
	}
	
	public static String changePassword(User user,String oldPassword,String newPassword) {
		return changePassword(user,oldPassword,newPassword,false);
	}
	
	public static String changePassword(User user,String oldPassword,String newPassword,boolean skipOld) {
		if(!skipOld&&!checkOldPassword(user,oldPassword)) {
			return "原密码不正确";
		}
		String salt=newSalt();
		String hash=HashUtil.sha256(salt+newPassword);
		if(UserDao.updatePassword(user.getId(), hash, salt)!=1) {
			return "修改密码失败，请重试";
		}
		user.setSalt(salt);
		user.setPassword(hash);
		user.setMustChangePwd(0);
		return null;
	}
	
	/** 校验原密码：SHA-256(salt + 明文) 与库里哈希比较 */
	public static boolean checkOldPassword(User user,String oldPassword) {
		return user!=null && oldPassword!=null
				&& HashUtil.sha256(user.getSalt()+oldPassword).equals(user.getPassword());
	}

	/** 用户名查重（AJAX / 表单保存共用） */
	public static boolean usernameExists(String username,Integer excludeId) {
		return UserDao.existsUsername(username, excludeId);
	}

	/** 已有区域经理的区域名列表（门店编辑页下拉用） */
	public static List<String> regionNames() {
		return UserDao.regionNames();
	}

	public static String newSalt() {
	    byte[] b = new byte[8];
	    RND.nextBytes(b);
	    StringBuilder sb = new StringBuilder(16);
	    for (byte x : b) {
	        sb.append(HEX[(x >> 4) & 0xF]).append(HEX[x & 0xF]);
	    }
	    return sb.toString();
	}
	
	public static List<User> list(User operator,String keyword){
		Role op=Role.of(operator==null?null:operator.getRole());
		String kw=keyword==null||keyword.trim().isEmpty()?null:keyword.trim();
		List<User> all;
		if(op==Role.BOSS||op==Role.HR) {
			// 老板看全部；人事经理的查询结果随后由 canManage 过滤，只剩区域经理/采购经理/店长
			all=UserDao.search(kw,null,null);
		}else if(op==Role.REGION) {
			// 区域经理只查本区域的员工，再按 canManage 过滤（只剩本区域店长）
			if(operator.getRegion()==null||operator.getRegion().trim().isEmpty()) {
				return List.of();
			}
			all=UserDao.search(kw,operator.getRegion(),null);
		}else {
			return List.of();
		}
		List<User> out=new ArrayList<>();
		for(User u:all) {
			if(canManage(operator,u)) {
				out.add(u);
			}
		}
		return out;
	}
	
	public static User get(User operator,int id) {
		User target=UserDao.findById(id);
		if(target==null) {
			return null;
		}
		return canManage(operator,target)?target:null;
	}
	
	public static List<Role> assignableRoles(User operator) {
		Role op = Role.of(operator == null ? null : operator.getRole());
		if (op == Role.BOSS) {
			return List.of(Role.HR, Role.REGION, Role.PURCHASE, Role.STORE);
		}
		if (op == Role.HR) {
			return List.of(Role.REGION, Role.PURCHASE, Role.STORE);
		}
		if (op == Role.REGION) {
			return List.of(Role.STORE);
		}
		return List.of();
	}
	
	public static String save(User operator, User form) {
		Role op = Role.of(operator == null ? null : operator.getRole());
		if (op == null || !op.can(Perm.EMP_EDIT)) {
			return "当前角色没有员工管理权限";
		}
		form.setUsername(trim(form.getUsername()));
		form.setRealName(trim(form.getRealName()));
		form.setPhone(trim(form.getPhone()));

		User old = null;
		if (form.getId() > 0) {
			old = UserDao.findById(form.getId());
			if (old == null) {
				return "员工不存在";
			}
			if (!canManage(operator, old)) {
				return "只能管理职责范围内的员工";
			}
		}
		if (form.getRealName().isEmpty() || form.getRealName().length() > 30) {
			return "姓名不能为空且不能超过 30 个字符";
		}
		if (!form.getPhone().isEmpty() && !form.getPhone().matches("[0-9-]{5,20}")) {
			return "电话格式不正确";
		}

		Role target = Role.of(form.getRole());
		if (target == null || !assignableRoles(operator).contains(target)) {
			return "不能设置该角色";
		}
		if (target == Role.REGION) {
			form.setRegion(trim(form.getRegion()));
			if (form.getRegion().isEmpty()) {
				return "区域经理必须填写区域";
			}
			if (form.getRegion().length() > 30) {
				return "区域名称不能超过 30 个字符";
			}
			form.setStoreId(null);
		} else if (target == Role.STORE) {
			if (form.getStoreId() == null) {
				return "请选择所属门店";
			}
			if (!storeAllowed(operator, form.getStoreId())) {
				return "不能选择职责范围外的门店";
			}
			form.setRegion(null);
		} else {
			// 人事经理、采购经理：不绑定门店和区域
			form.setRegion(null);
			form.setStoreId(null);
		}
	
		// 一个区域可以有多个区域经理；只有该区域最后一名在职区域经理不能被停用/调离
		if (old != null && "REGION".equals(old.getRole()) && old.getStatus() == 1
				&& old.getRegion() != null
				&& (target != Role.REGION || !old.getRegion().equals(form.getRegion())
						|| form.getStatus() == 0)) {
			if (UserDao.countActiveRegionManagers(old.getRegion(), old.getId()) == 0) {
				return "该区域只剩最后一名区域经理，请先聘用一个新的区域经理";
			}
		}
		if (form.getId() == operator.getId()
				&& (!target.name().equals(old.getRole()) || form.getStatus() == 0)) {
			return "不能修改自己的角色或停用自己";
		}

		if (form.getId() == 0) {
			String usernameError = Validate.checkUsername(form.getUsername());
			if (usernameError != null) {
				return usernameError;
			}
			if (UserDao.existsUsername(form.getUsername(), null)) {
				return "用户名已存在";
			}
			String salt = newSalt();
			form.setSalt(salt);
			form.setPassword(HashUtil.sha256(salt + INIT_PWD));
			form.setMustChangePwd(1);
			// 新员工一律在职，不能直接新增一个已离职的员工
			form.setStatus(1);
			form.setLeaveTime(null);
			return UserDao.insert(form) == 1 ? null : "新增员工失败，请重试";
		}
		form.setUsername(old.getUsername());
		if (form.getStatus() != 0) {
			form.setStatus(1);
		}
		boolean leaving = old.getStatus() == 1 && form.getStatus() == 0;
		boolean back = old.getStatus() == 0 && form.getStatus() == 1;
		// 状态 1→0 记离职时间；0→1 复职清空
		if (form.getStatus() == 0) {
			form.setLeaveTime(old.getStatus() == 0 ? old.getLeaveTime() : LocalDateTime.now());
		} else {
			form.setLeaveTime(null);
		}
		if (!leaving && !back) {
			return UserDao.update(form) == 1 ? null : "修改员工失败，请重试";
		}
		// 状态发生变化（离职或复职）时，更新账号状态和写离职记录必须在同一事务里
		try (Connection con = DBUtil.getConnection()) {
			con.setAutoCommit(false);
			try {
				int n = UserDao.update(con, form);
				if (n == 1 && leaving) {
					LeaveRecordDao.insert(con, buildLeaveRecord(old, operator, form.getLeaveTime(), "编辑员工时办理离职"));
				}
				if (n == 1 && back) {
					LeaveRecordDao.closeOpen(con, form.getId(), LocalDateTime.now());
				}
				if (n != 1) {
					con.rollback();
					return "修改员工失败，请重试";
				}
				con.commit();
				return null;
			} catch (SQLException e) {
				con.rollback();
				throw e;
			}
		} catch (SQLException e) {
			throw new RuntimeException("修改员工失败", e);
		}
	}

	/** 重置密码为初始密码 */
	public static String resetPassword(User operator, int id) {
		User target = UserDao.findById(id);
		if (target == null) {
			return "员工不存在";
		}
		if (!canManage(operator, target)) {
			return "只能管理职责范围内的员工";
		}
		String salt = newSalt();
		String hash = HashUtil.sha256(salt + INIT_PWD);
		return UserDao.resetPassword(id, hash, salt) == 1 ? null : "重置密码失败，请重试";
	}

	/** 查询某个员工的全部离职记录（只给有员工管理权限且在其管理范围内的人看） */
	public static List<LeaveRecord> leaveRecords(User operator, int id) {
		return checkManage(operator, id) == null ? LeaveRecordDao.listByUser(id) : List.of();
	}

	private static LeaveRecord buildLeaveRecord(User target, User operator, LocalDateTime leaveTime, String remark) {
		LeaveRecord r = new LeaveRecord();
		r.setUserId(target.getId());
		r.setUsername(target.getUsername());
		r.setRealName(target.getRealName());
		r.setRole(target.getRole());
		r.setStoreId(target.getStoreId());
		r.setRegion(target.getRegion());
		r.setLeaveTime(leaveTime);
		r.setOperatorId(operator == null ? null : operator.getId());
		r.setOperatorName(operator == null ? null : operator.getRealName());
		r.setRemark(remark);
		return r;
	}

	/** 办理离职：停用账号（status=0）、记录离职时间，并写入一条离职记录，全部在同一事务里 */
	public static String leave(User operator, int id) {
		if (operator != null && operator.getId() == id) {
			return "不能给自己办理离职";
		}
		String check = checkManage(operator, id);
		if (check != null) {
			return check;
		}
		User target = UserDao.findById(id);
		if (target.getStatus() == 0) {
			return "该员工已经离职";
		}
		if ("REGION".equals(target.getRole()) && target.getRegion() != null
				&& UserDao.countActiveRegionManagers(target.getRegion(), target.getId()) == 0) {
			return "该区域只剩最后一名区域经理，请先聘用一个新的区域经理";
		}
		LocalDateTime now = LocalDateTime.now();
		try (Connection con = DBUtil.getConnection()) {
			con.setAutoCommit(false);
			try {
				int n = UserDao.updateStatus(con, id, 0, now);
				if (n != 1) {
					con.rollback();
					return "办理离职失败，请重试";
				}
				LeaveRecordDao.insert(con, buildLeaveRecord(target, operator, now, null));
				con.commit();
				return null;
			} catch (SQLException e) {
				con.rollback();
				throw e;
			}
		} catch (SQLException e) {
			throw new RuntimeException("办理离职失败", e);
		}
	}

	/** 复职：恢复在职（status=1）、清空当前离职时间，只给历史记录回填复职时间，不删除记录 */
	public static String reinstate(User operator, int id) {
		String check = checkManage(operator, id);
		if (check != null) {
			return check;
		}
		User target = UserDao.findById(id);
		if (target.getStatus() == 1) {
			return "该员工在职，无需复职";
		}
		LocalDateTime now = LocalDateTime.now();
		try (Connection con = DBUtil.getConnection()) {
			con.setAutoCommit(false);
			try {
				int n = UserDao.updateStatus(con, id, 1, null);
				if (n != 1) {
					con.rollback();
					return "办理复职失败，请重试";
				}
				LeaveRecordDao.closeOpen(con, id, now);
				con.commit();
				return null;
			} catch (SQLException e) {
				con.rollback();
				throw e;
			}
		} catch (SQLException e) {
			throw new RuntimeException("办理复职失败", e);
		}
	}

	private static String checkManage(User operator, int id) {
		Role op = Role.of(operator == null ? null : operator.getRole());
		if (op == null || !op.can(Perm.EMP_EDIT)) {
			return "当前角色没有员工管理权限";
		}
		User target = UserDao.findById(id);
		if (target == null) {
			return "员工不存在";
		}
		if (!canManage(operator, target)) {
			return "只能管理职责范围内的员工";
		}
		return null;
	}
	
	/** 个人信息页：修改自己的用户名 */
	public static String changeUsername(User user, String newUsername) {
		String name = trim(newUsername);
		String err = Validate.checkUsername(name);
		if (err != null) {
			return err;
		}
		if (name.equals(user.getUsername())) {
			return "新用户名与原用户名相同";
		}
		if (UserDao.existsUsername(name, user.getId())) {
			return "该用户名已被占用";
		}
		if (UserDao.updateUsername(user.getId(), name) != 1) {
			return "修改用户名失败，请重试";
		}
		user.setUsername(name);
		return null;
	}
	
	private static boolean canManage(User operator,User target) {
		Role op=Role.of(operator==null?null:operator.getRole());
		Role tg=Role.of(target==null?null:target.getRole());
		if(op==null||tg==null) {
			return false;
		}
		if(op==Role.BOSS) {
			return tg!=Role.BOSS;
		}
		if(op==Role.HR) {
			return tg==Role.REGION||tg==Role.PURCHASE||tg==Role.STORE;
		}
		if(op==Role.REGION) {
			return tg==Role.STORE&&target.getStoreId()!=null&&storeAllowed(operator,target.getStoreId());
		}
		return false;
	}
	
	private static boolean storeAllowed(User operator, int storeId) {
		Role op = Role.of(operator.getRole());
		Store s = StoreDao.findById(storeId);
		if (s == null) {
			return false;
		}
		if (op == Role.BOSS || op == Role.HR) {
			return true;
		}
		if (op == Role.REGION) {
			return operator.getRegion() != null && operator.getRegion().equals(s.getRegion());
		}
		return op == Role.STORE && operator.getStoreId() != null && operator.getStoreId() == storeId;
	}

	private static String trim(String s) {
		return s == null ? "" : s.trim();
	}
}
