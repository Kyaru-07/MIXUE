/* 前端校验：规则与后端 com.mixue.util.Validate 保持一致 */

function containsSeparator(value){
	for(var i=0;i<value.length;i++){
		var c=value.charAt(i);
		if(c===' '||c==='\t'||c==='\n'||c==='\r'){
			return true;
		}
	}
	return false;
}

function checkAccount(value,label){
	if(!value){
		return label+'不能为空';
	}
	if(containsSeparator(value)){
		return label+'不能包含空格、制表符或者换行';
	}
	if(value.length<8){
		return label+'长度至少 8 个字符（当前 '+value.length+' 个）';
	}
	var letters=0,digits=0,upper=0,lower=0;
	for(var i=0;i<value.length;i++){
		var c=value.charAt(i);
		if(c>='A'&&c<='Z'){
			letters++;
			upper++;
		}
		if(c>='a'&&c<='z'){
			letters++;
			lower++;
		}
		if(c>='0'&&c<='9'){
			digits++;
		}
	}
	if(letters<2){
		return label+'至少包含 2 个字母（当前 '+letters+' 个）';
	}
	if(upper<1){
		return label+'至少包含 1 个大写字母';
	}
	if(lower<1){
		return label+'至少包含 1 个小写字母';
	}
	if(digits<2){
		return label+'至少包含 2 个数字（当前 '+digits+' 个）';
	}
	return null;
}

function checkPassword(value){
	return checkAccount(value,'密码');
}

function checkUsername(value){
	if(!value){
		return '用户名不能为空';
	}
	if(value.length>30){
		return '用户名长度不能超过 30 个字符';
	}
	if(!/^[A-Za-z0-9_]+$/.test(value)){
		return '用户名只能包含字母、数字、下划线';
	}
	return checkAccount(value,'用户名');
}

function checkConfirm(value,password){
	if(!value){
		return '请再次输入密码';
	}
	if(value!==password){
		return '两次输入的密码不一致';
	}
	return null;
}

function checkRequired(label){
	return function(value){
		return value ? null : label+'不能为空';
	};
}

(function(){
	'use strict';

	function setHint(input,state,text){
		var hint=document.getElementById(input.id+'Hint');
		if(!hint){
			return;
		}
		hint.className='hint'+(state?' '+state:'');
		hint.textContent=text||'';
	}

	function showTop(message){
		var box=document.getElementById('topMsg');
		if(!box){
			box=document.querySelector('.msg.error');
		}
		if(!box){
			return;
		}
		box.className='msg error';
		box.textContent=message;
	}

	function validateField(field){
		var input=document.getElementById(field.id);
		if(!input){
			return null;
		}
		var err=field.check(input.value);
		if(err){
			setHint(input,'error',err);
			return {input:input,message:err};
		}
		setHint(input,'','');
		return null;
	}

	function bind(fields,form){
		fields.forEach(function(field){
			var input=document.getElementById(field.id);
			if(!input){
				return;
			}
			input.addEventListener('blur',function(){
				input.dataset.checked='1';
				validateField(field);
			});
			input.addEventListener('input',function(){
				if(input.dataset.checked==='1'){
					validateField(field);
				}
			});
		});
		if(!form){
			return;
		}
		form.addEventListener('submit',function(event){
			var firstError=null;
			fields.forEach(function(field){
				var err=validateField(field);
				if(err&&!firstError){
					firstError=err;
				}
			});
			if(firstError){
				event.preventDefault();
				showTop(firstError.message);
				firstError.input.focus();
			}
		});
	}

	/* 登录页：只校验非空，种子账号密码 123456 不满足复杂度 */
	var loginForm=document.getElementById('loginForm');
	if(loginForm){
		bind([
			{id:'username',check:checkRequired('用户名')},
			{id:'password',check:checkRequired('密码')}
		],loginForm);
		return;
	}

	/* 修改密码页：新密码按复杂度校验，确认密码与之一致，原密码只判空 */
	var passwordForm=document.getElementById('passwordForm');
	if(passwordForm){
		var fields=[
			{id:'oldPassword',check:checkRequired('原密码')},
			{id:'newPassword',check:checkPassword},
			{id:'confirmPassword',check:function(v){
				var pwd=document.getElementById('newPassword');
				return checkConfirm(v,pwd?pwd.value:'');
			}}
		];
		bind(fields,passwordForm);

		var newPwd=document.getElementById('newPassword');
		if(newPwd){
			newPwd.addEventListener('input',function(){
				var cp=document.getElementById('confirmPassword');
				if(cp&&cp.dataset.checked==='1'){
					validateField(fields[2]);
				}
			});
		}
		return;
	}

	/* 员工新增/编辑页：校验用户名（编辑时用户名只读，校验仍可通过） */
	if(document.querySelector('select[name="role"]')){
		var uname=document.getElementById('username');
		bind([{id:'username',check:checkUsername}],uname?uname.form:null);
	}
})();
