import { defineStore } from 'pinia';
import { ref } from 'vue';

export const useUserStore = defineStore('user', ()=>{
	var userinfo = ref(JSON.parse(uni.getStorageSync("user") || '{}' )) 
	const updateUserInfo = (user)=>{
		userinfo.value = user
		uni.setStorageSync("user",JSON.stringify(user))
	}

	return {userinfo,updateUserInfo}
});