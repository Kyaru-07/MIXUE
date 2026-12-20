package com.mixue.service;


import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.mixue.bean.Perm;
import com.mixue.bean.Role;
import com.mixue.bean.Store;
import com.mixue.bean.User;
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
		if(username==null||username.isEmpty()||password==null||password.isEmpty()) {
			return LoginResult.fail("username","请输入用户名和密码");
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
			return LoginResult.fail("username","该账户已停用");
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
		if(!skipOld&&!HashUtil.sha256(user.getSalt()+oldPassword).equals(user.getPassword())) {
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
		if(op==Role.BOSS) {
			all=UserDao.search(kw,null,null);
		}else if(op==Role.REGION&&operator.getRegion()!=null) {
			all=UserDao.search(kw,operator.getRegion(),null);
		}else if(op==Role.STORE&&operator.getStoreId()!=null) {
			all=UserDao.search(kw, null, operator.getStoreId());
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
			return List.of(Role.REGION, Role.STORE, Role.STAFF);
		}
		if (op == Role.REGION) {
			return List.of(Role.STORE, Role.STAFF);
		}
		if (op == Role.STORE) {
			return List.of(Role.STAFF);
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
		} else {
			if (form.getStoreId() == null) {
				return "请选择所属门店";
			}
			if (!storeAllowed(operator, form.getStoreId())) {
				return "不能选择职责范围外的门店";
			}
			form.setRegion(null);
		}
	
		if (old != null && old.getRegion() != null
				&& (target != Role.REGION || !old.getRegion().equals(form.getRegion())
						|| (form.getStatus() == 0 && old.getStatus() != 0))
				&& (StoreDao.countByRegion(old.getRegion()) > 0
						|| UserDao.countByRegion(old.getRegion(), old.getId()) > 0)) {
			return "该区域下还有门店或在职员工，不能修改或取消区域经理的区域";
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
			if (form.getStatus() != 0) {
				form.setStatus(1);
			}
			return UserDao.insert(form) == 1 ? null : "新增员工失败，请重试";
		}
		form.setUsername(old.getUsername());
		if (form.getStatus() != 0) {
			form.setStatus(1);
		}
		return UserDao.update(form) == 1 ? null : "修改员工失败，请重试";
	}
	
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
	
	private static boolean canManage(User operator,User target) {
		Role op=Role.of(operator==null?null:operator.getRole());
		Role tg=Role.of(target==null?null:target.getRole());
		if(op==null||tg==null) {
			return false;
		}
		if(op==Role.BOSS) {
			return tg!=Role.BOSS;
		}
		if(op==Role.REGION) {
			return (tg==Role.STORE||tg==Role.STAFF)&&inRegion(operator,target);
		}
		if(op==Role.STORE) {
			return tg==Role.STAFF&&Objects.equals(operator.getStoreId(), target.getStoreId());
		}
		return false;
	}
	
	private static boolean inRegion(User operator,User target) {
		if (operator.getRegion() == null || operator.getRegion().isEmpty()) {
			return false;
		}
		if (operator.getRegion().equals(target.getRegion())) {
			return true;
		}
		if (target.getStoreId() != null) {
			Store s = StoreDao.findById(target.getStoreId());
			return s != null && operator.getRegion().equals(s.getRegion());
		}
		return false;
	}
	
	private static boolean storeAllowed(User operator, int storeId) {
		Role op = Role.of(operator.getRole());
		Store s = StoreDao.findById(storeId);
		if (s == null) {
			return false;
		}
		if (op == Role.BOSS) {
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
