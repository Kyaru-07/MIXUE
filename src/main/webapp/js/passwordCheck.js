/* 修改密码页：失去焦点后用 AJAX 校验（原密码/新密码/确认密码） */
(function(){
	'use strict';
	var form=document.getElementById('passwordForm');
	if(!form){
		return;
	}
	var ctx=(form.getAttribute('action')||'').replace(/\/secure\/[^\/]+$/,'');

	function hintOf(input){
		return document.getElementById(input.id+'Hint');
	}
	function showError(input,msg){
		var h=hintOf(input);
		if(!h){return;}
		h.className='hint error';
		h.textContent=msg;
	}
	function clearError(input){
		var h=hintOf(input);
		if(!h){return;}
		if(h.classList.contains('error')){
			h.className='hint';
			h.textContent='';
		}
	}
	function check(input,field){
		var oldP=document.getElementById('oldPassword');
		var newP=document.getElementById('newPassword');
		var conf=document.getElementById('confirmPassword');
		var value=input.value;
		var url=ctx+'/secure/password?action=check&field='+field
			+'&oldPassword='+encodeURIComponent(oldP?oldP.value:'')
			+'&newPassword='+encodeURIComponent(newP?newP.value:'')
			+'&confirmPassword='+encodeURIComponent(conf?conf.value:'');
		fetch(url).then(function(r){return r.text();}).then(function(text){
			if(input.value!==value){return;}
			if(text==='ok'){
				clearError(input);
			}else{
				showError(input,text);
			}
		}).catch(function(){/* 网络异常不打扰，提交时后端仍会校验 */});
	}

	['oldPassword','newPassword','confirmPassword'].forEach(function(id){
		var input=document.getElementById(id);
		if(!input){return;}
		input.addEventListener('blur',function(){
			check(input,id);
		});
		input.addEventListener('input',function(){
			clearError(input);
		});
	});

	var newP=document.getElementById('newPassword');
	var conf=document.getElementById('confirmPassword');
	if(newP&&conf){
		newP.addEventListener('input',function(){
			if(conf.value){
				check(conf,'confirmPassword');
			}
		});
	}
})();
