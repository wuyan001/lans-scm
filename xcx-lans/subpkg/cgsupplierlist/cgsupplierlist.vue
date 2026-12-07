<!-- 厨师长,配送中心---进入到供应商列表--给电子秤下发单据---生成采购单页面 -->
<template>
	<view class="container">
		<view class="list">
			<view class="raido-title">
				<label class="radio" @click="changeAll">
					<checkbox style="transform:scale(0.7)" :checked="cball" /><text>全选</text>
				</label>
			</view>
			<scroll-view scroll-y="true" :style="{height:scroll_height+'px'}">
				<view class="item" v-for="(item,i) in list_data " :key="i">
					<view class="titles">
						<view class="left">
							<!-- 	<checkbox :disabled="item.state == '1' || item.supplierId == 0 || item.exterpurchase"
								@click="checkItem(item)" style="transform:scale(0.7)" :checked="item.checked" /> -->
							<checkbox :disabled="item.supplierId == 0" @click=" checkItem(item)"
								style="transform:scale(0.7)" :checked="item.checked" />

						</view>
						<view class="right" @click="gotoDetail(item)" @longpress="gotoFenxiang(item)">
							<view class="title1">
								<view>
									<text>供应商名称:&nbsp;&nbsp;</text>
									<text style="color: black; font-weight: bold;">{{item.supplierName}}</text>
								</view>
							</view>
							<view>
								<text>派送时间: </text>
								<text>{{item.ampm}}</text>
							</view>
							<view>服务门店数:&nbsp;&nbsp;{{item.count_md}}</view>
							<view class="title2">
								<text>供应品种数:&nbsp;&nbsp;{{item.count_orderitem}}</text>

							</view>
							<view class="title3">
								<view>
									<text>金额(¥):&nbsp;&nbsp;</text>
									<text>{{item.sum}}</text>
								</view>
								<view v-if="item.exterpurchase">
									<text style="color: red;">外采明细</text>
								</view>


							</view>

						</view>
					</view>
				</view>
			</scroll-view>
		</view>
		<view class="bottom">
			<button type="primary" style="background-color: #4f6c7a; width: 96%;" :disabled="is_role_cg"
				@click="submit">生成采购单</button>

		</view>
	</view>
</template>

<script setup>
	import {
		onLoad,
		onShow,
		onPullDownRefresh
	} from '@dcloudio/uni-app'
	import {
		ref
	} from 'vue'
	import {
		useUserStore
	} from '@/stores/user.js'
	import {
		RoleType
	} from '../../utils/commonutils';
	var plainTime = ''
	const userStore = useUserStore()
	const userinfo = userStore.userinfo
	const list_data = ref([])
	const cball = ref(false)
	const scroll_height = ref(300)
	onLoad((options) => {
		plainTime = options.plainTime
		uni.setNavigationBarTitle({
			title: options.plainTime
		})

		const systeminfo = uni.getSystemInfoSync()
		scroll_height.value = systeminfo.windowHeight - 120

	})
	onShow(() => {
		search()
	})
	onPullDownRefresh(() => {
		search(() => uni.stopPullDownRefresh())
	})
	const is_role_cg = ref(false)
	const search = async (cb) => {
		let url = "xcx/cg/listIdelReceiptByDate"
		if (userinfo.roleType == RoleType.CGY) {
			url = "xcx/cg/listIdelReceiptByDate_cg"
			is_role_cg.value = true
		}
		const {
			data
		} = await uni.$http.get(url, {
			uid: userinfo.uid,
			plainTime: plainTime
		})
		cb && cb()
		if (data.code == 200) {

			//如果是配送中心---并且详单都是外采的--那么不可进行关单
			data.data.forEach(item => {
				item.ampm = item.plainTime.includes('09:00:00') ? '上午' : '下午'
				//如果有供应商--默认才可以进行选择--没有供应商的话--是不能选择的
				if (item.supplierId != 0) {
					item.checked = true
				}
			})
			cball.value = true
			list_data.value = data.data
		} else {
			uni.$showMsg(data.msg)
		}

	}
	const gotoDetail = (item) => {
		//进入匹配
		uni.navigateTo({
			url: '/subpkg/cgpipeisupplier/cgpipeisupplier?plainTime=' + plainTime + '&supplierId=' + item
				.supplierId
		})
	}
	const gotoFenxiang = (item) => {
		uni.navigateTo({
			url: '/subpkg/supplierdategoodscsz/supplierdategoodscsz?supplierId=' + item.supplierId +
				'&plainTime=' +
				item.plainTime + '&state=' + item.state + '&supplierName=' + item.supplierName
		})


	}
	const changeAll = () => {
		cball.value = !cball.value
		// console.log(list_data.value)
		list_data.value.filter(item => item.state == '2' && item.supplierId != 0 && !item.exterpurchase).forEach(
			item => item
			.checked = cball.value)
	}
	const checkItem = (item) => {
		item.checked = !item.checked
		//判断是否都选中了
		var checked_false = list_data.value.findIndex(ii => !ii.checked)
		cball.value = checked_false == -1
	}
	const submiting = ref(false)
	const submit = () => {
		if (submiting.value) {
			uni.$showMsg('数据提交中.....')
			return
		}
		uni.showModal({
			title: '注意',
			content: '确认将单据下发到电子秤吗？',
			success: function(res) {
				if (res.confirm) {
					submitOrder()
				} else if (res.cancel) {
					console.log('用户点击取消');
				}
			}
		})




	}

	const submitOrder = async () => {
		try {
			var list_checked = list_data.value.filter(item => item.checked)
			if (list_checked.length == 0) return uni.$showMsg('请选择单据')
			submiting.value = true

			// console.log("list_checked::" + JSON.stringify(list_checked));
			const {
				data
			} = await uni.$http.post('mobile/order/generateWeightorders?&uid=' +
				userStore.userinfo.uid, list_checked)
			if (data.code == 200) {
				submiting.value = true
				uni.$showMsg('已下发')
				// search()
				//直接回到下单首页即可
				if (userinfo.roleType == RoleType.MD) {
					//reLaunch(返回的页面成了首页,不可再后退),
					//redirectTo----只是当前页面不在页面栈中了而已---当前页面不参与返回了,但是其他的中间页面还是会参与返回的
					//navigateTo
					uni.redirectTo({
						url: '/subpkg/dkreceiptlist/dkreceiptlist'
					})
				} else if (userinfo.roleType == RoleType.PSZX) {
					uni.redirectTo({
						url: '/subpkg/pssgorder/pssgorder'
					})
				}
			} else {
				uni.$showMsg(data.msg)
				submiting.value = false
			}
		} catch (e) {
			uni.$showMsg(JSON.stringify(e))
			submiting.value = false
		} finally {
			// setTimeout(() => {
			// 	submiting.value = false;
			// }, 10 * 1000); //10s后才可以 
		}
	}
</script>

<style lang="scss">
	.container {
		height: 100vh;
		box-sizing: border-box;
		padding: 14px 6px;
		display: flex;
		flex-direction: column;

		.list {
			flex: 1;
			overflow: auto;

			.raido-title {
				font-size: 13px;
				margin-bottom: 8px;
			}

			.item {
				// color: white;
				font-size: 14px;
				height: 100px;
				border-radius: 6px;
				display: flex;
				flex-direction: column;
				justify-content: space-between;
				padding: 8px;
				margin-bottom: 12px;
				border-bottom: 0.5px lightgray solid;
				// background-image: linear-gradient(to right, rgb(42, 70, 179), rgb(80, 244, 247));

				&:active {
					// background-image: linear-gradient(to right, rgb(28, 55, 162), rgb(80, 244, 247));
				}

				.titles {
					display: flex;
					align-items: center;
					height: 100%;

					.left {
						height: 100%;
						display: flex;
						padding-right: 4px;
						flex-direction: column;
						justify-content: center;

					}

					.right {
						flex: 1;
						display: flex;
						flex-direction: column;
						justify-content: space-between;

						.title1 {
							display: flex;
							justify-content: space-between;
						}

						.title2 {
							display: flex;
							justify-content: space-between;
						}

						.title3 {
							display: flex;
							justify-content: space-between;

						}
					}
				}
			}
		}


		.bottom {}

	}
</style>