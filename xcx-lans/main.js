// #ifndef VUE3
import Vue from 'vue'
import App from './App'


Vue.config.productionTip = false
App.mpType = 'app'

const app = new Vue({
	...App
})
app.$mount()
// #endif

// #ifdef VUE3
import { createSSRApp } from 'vue'
import App from './App.vue'
import * as Pinia from 'pinia';
import { $http } from '@lishugao/uni-request'

uni.$http = $http
$http.baseUrl = 'http://192.168.0.102:3000/'
// $http.baseUrl = 'https://www.lansdata.online:3000/'


$http.beforeRequest = options => {
	uni.showLoading({
		title: '加载中....',
		mask: true
	})
}
$http.afterRequest = () => {
	uni.hideLoading()
}

uni.$showMsg = function(title = "数据加载失败", duration = 1500) {
	uni.showToast({
		title,
		duration,
		icon: 'none'
	})
}
export function createApp() {
	const app = createSSRApp(App)
	app.use(Pinia.createPinia());
	return {
		app,
		Pinia
	}
}

// #endif