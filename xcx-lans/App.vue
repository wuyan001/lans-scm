<script>
	export default {
		onLaunch: function() {
			console.warn('当前组件仅支持 uni_modules 目录结构 ，请升级 HBuilderX 到 3.1.0 版本以上！')
			console.log('App Launch')
			// // #ifndef H5
			// const updateManager = uni.getUpdateManager();
			// updateManager.onCheckForUpdate(function(res) {
			// 	if (res.hasUpdate) {
			// 	   uni.showLoading({   //强制升级
			// 	   	title:"更新下载中...."
			// 	   })
			// 	} else {
			// 		console.log("没有新版本")
			// 	}
			// });

			// //小程序下载完毕
			// updateManager.onUpdateReady(function(res) {
			// 	uni.hideLoading()
			// 	uni.showModal({
			// 		title: "更新提示",
			// 		content: "新版本已经准备好，是否重启小程序？",
			// 		success(res) {
			// 			if (res.confirm) {
			// 				// 新的版本已经下载好，调用 applyUpdate 应用新版本并重启应用
			// 				updateManager.applyUpdate();
			// 			}
			// 		},
			// 	});
			// });
			// // 监听更新过程中的错误
			// updateManager.onUpdateFailed(function() {
			// 	// 新版本下载失败
			// 	uni.showModal({
			// 		title: '更新提示',
			// 		content: '新版本下载失败，请稍后再试',
			// 		showCancel: false
			// 	});
			// });
			// // #endif
		},
		// onShow: function() {
		// 	console.log('App Show')

		// },
		onShow: function() {
			// #ifndef H5
			const updateManager = uni.getUpdateManager();
			updateManager.onCheckForUpdate(function(res) {
				console.log(res)
				if (res.hasUpdate) {
					updateManager.onUpdateReady(function(res) { //后台下载
						uni.showModal({
							title: "更新提示",
							content: "新版本已经准备好，是否重启小程序？",
							success(res) {
								if (res.confirm) {
									// 新的版本已经下载好，调用 applyUpdate 应用新版本并重启应用
									updateManager.applyUpdate();
								}
							},
						});
					});
				} else {
					console.log("没有新版本")
				}
			});
			// 监听更新过程中的错误
			updateManager.onUpdateFailed(function() {
				// 新版本下载失败
				uni.showModal({
					title: '更新提示',
					content: '新版本下载失败，请稍后再试',
					showCancel: false
				});
			});
			// #endif
		},
		onHide: function() {
			console.log('App Hide')
		}
	}
</script>

<style lang="scss">
	@import "@/static/iconfont.css";
	@import "@/static/rich_text.css";

	page {
		background-color: #f5f5f5;
	}
</style>