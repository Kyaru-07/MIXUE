(function(){
	var uname=document.getElementById('newUsername');
	var hint=document.getElementById('newUsernameHint');
	if(!uname||!hint){
		return;
	}
	var ctx=uname.getAttribute('data-ctx')||'';
	var userId=uname.getAttribute('data-user-id')||'';

	function setHint(state,text){
		hint.className='hint'+(state?' '+state:'');
		hint.textContent=text||'';
	}

	uname.addEventListener('blur',function(){
		var v=uname.value.trim();
		if(!v){
			setHint('error','请输入新用户名');
			return;
		}
		if(typeof checkUsername==='function'){
			var err=checkUsername(v);
			if(err){
				setHint('error',err);
				return;
			}
		}
		var url=ctx+'/secure/checkUsername?username='+encodeURIComponent(v)
			+(userId?'&id='+encodeURIComponent(userId):'');
		fetch(url).then(function(r){return r.text();}).then(function(text){
			if(uname.value.trim()!==v||document.activeElement===uname){
				return;
			}
			if(text==='ok'){
				setHint('ok','用户名可用');
			}else{
				setHint('error',text);
			}
		}).catch(function(){/* 网络异常不打扰，提交时后端仍会判重 */});
	});
	uname.addEventListener('input',function(){
		setHint('','');
	});
})();
