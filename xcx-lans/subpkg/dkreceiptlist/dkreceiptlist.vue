<!-- 厨师长的下单首页 -->



<template>
	<view class="container">

		<view class="header">
			<view class="notify">
				<view class="left">
					<view class="tqyb">
						<text>天气预报</text>
					</view>
				</view>
				<view class="right">
					<view class="plainTime">
						<picker style="width: 100%;" mode="date" :value="plainTime" @change="dateChange">
							<text style="color:black;">到货日期:&emsp;&emsp;</text>
							<text style="color:#fbb957;font-weight: 700;">{{plainTime}}</text>
						</picker>
					</view>
					<!-- 	<view  v-if="userinfo.roleType == RoleType.MD || userinfo.roleType == RoleType.PSZX" class="notidetail">
						<view  class="item"  @click="gotosupplierlist" >有{{count_uncheck_order}}份申购单未审核</view>
						<view  class="item">有{{count_uncheck_order}}份采购单</view>
					</view> -->
					<!-- <view  v-if="userinfo.roleType == RoleType.MD || userinfo.roleType == RoleType.PSZX" class="notidetail2"> -->
					<view class="notidetail2">
						<view class="item" @click="gotoSgOrder">
							<!-- <text>原始单据({{allOrderCount}})</text> -->
							<text>申购单据</text>
						</view>
						<view style="width:1px;height:100%;background-color: darkgray;margin: 0px 6px;"></view>
						<view class="item" @click="gotosupplierlist">
							<text>申购审核({{unCheckOrderCount}})</text>
						</view>
					</view>
				</view>
			</view>

		</view>
		<view style="font-size: 13px; margin-left: 7%;color: darkgray;margin-bottom: 8px;">采购列表</view>
		<scroll-view scroll-y="true" class="content">
			<view class="item" @click="gotoDetail(item)" v-for="(item,i) in list_data " :key="i">
				<view class="title2 plainTime">
					<text>供应商名称:&nbsp;&nbsp;{{item.supplierName}}</text>


					<!-- 					<text v-if="item.supplierId == item.supplierId2">供应商名称:&nbsp;&nbsp;{{item.supplierName}}</text>
					<text v-else>供应商名称:&nbsp;&nbsp;{{item.supplierName2}}</text> -->
				</view>
				<view class="title1">
					<text>单据编号:&nbsp;&nbsp;{{item.code}}</text>
					<!-- <text>{{item.deptName}}</text> -->
				</view>
				<view class="title2 plainTime">
					<text>收货日期:&nbsp;&nbsp;{{item.plainTime}}</text>
				</view>

				<view class="title2">
					<text>门店名称:&nbsp;&nbsp;{{item.mdName}}</text>
				</view>
				<view class="title2">
					<text>品种数量:&nbsp;&nbsp;{{item.count}}</text>
				</view>

				<!-- 		<view class="title3">
					<text>接单进度:&nbsp;&nbsp;</text>
					<progress active-color="#fbb957" font-size="13" stroke-width="3" :percent="item.percent_weight" />
					<text>{{item.count_weight}}/{{item.count}}</text>
				</view> -->
				<view class="title3">
					<text>验收进度:&nbsp;&nbsp;</text>
					<progress active-color="#fbb957" font-size="13" stroke-width="3"
						:percent="item.percent_weight_back" />
					<text>{{item.count_weight_back}}/{{item.count}}</text>
				</view>
				<view class="title2">
					<text>{{item.createTime}}</text>
					<view class="titlesub2">
						<text>合计&nbsp;</text>
						<text class="money">¥{{item.sum}}</text>
					</view>
					<!-- <text>下单人:nbsp;&nbsp;{{item.linkman}}</text> -->
				</view>
			</view>
		</scroll-view>
		<view class="bottom">
			<button type="primary" style="background-color: #4f6c7a; width: 96%;" @click="createReceipt">新建申购单</button>
		</view>
	</view>
</template>

<script setup>
	import {
		onMounted,
		ref
	} from 'vue';
	import {
		onShow,
		onPullDownRefresh
	} from "@dcloudio/uni-app"
	import {
		useUserStore
	} from '@/stores/user.js'
	import {
		OrderState,
		RoleType
	} from '@/utils/commonutils';
	import {
		timeformate_ymd_tomorrow
	} from '@/utils/commonutils.js'
	const userinfo = useUserStore().userinfo
	const list_data = ref([])
	const plainTime = ref(timeformate_ymd_tomorrow())
	onShow(() => {
		onSearch()
	})
	const onSearch = async (cb) => {
		requestListOrder(cb)
		requestNotiyInfo()
	}
	const allOrderCount = ref(0)
	const unCheckOrderCount = ref(0)
	const requestNotiyInfo = async () => {
		const {
			data
		} = await uni.$http.get('mobile/order/listnotiyinfo', {
			uid: userinfo.uid,
			plainTime: plainTime.value
		})
		allOrderCount.value = data.data.allOrderCount
		unCheckOrderCount.value = data.data.unCheckOrderCount


	}
	const requestListOrder = async (cb) => {
		const {
			data
		} = await uni.$http.get('mobile/order/listMdPurchaseOrder', {
			uid: userinfo.uid,
			plainTime: plainTime.value
		})
		cb && cb()
		data.data.forEach(order => {
			let count = parseInt(order.count)
			if (count != 0) {
				// let percent_weight = (order.count_weight * 100 / count).toFixed(1)
				let percent_weight_back = (order.count_weight_back * 100 / count).toFixed(1)
				// order.percent_weight = percent_weight
				order.percent_weight_back = percent_weight_back
			}

		})
		list_data.value = data.data
	}
	const createReceipt = () => {
		uni.navigateTo({
			url: '/subpkg/placeOrder/placeOrder'
		})
	}
	const gotoDetail = (order) => {
		// uni.navigateTo({
		// 	url: '/subpkg/orderdetail/orderdetail?orderId=' + order.id
		// })
		var supplierName = order.supplierName
		// if (order.supplierId != order.supplierId2) {
		// 	supplierName = order.supplierName2

		// }
		uni.navigateTo({
			url: '/subpkg/supplierdategoodscsz/supplierdategoodscsz?orderId=' + order.id +
				'&plainTime=' + plainTime.value + '&supplierName=' + supplierName
		})



	}
	onPullDownRefresh(() => {
		onSearch(() => uni.stopPullDownRefresh())
	})
	const gotopipei = () => {
		uni.navigateTo({
			url: '/subpkg/cgpipeisupplier/cgpipeisupplier'
		})
	}
	const gotosupplierlist = () => {
		if (userinfo.roleType == RoleType.MD || userinfo.roleType == RoleType.PSZX) {
			uni.navigateTo({
				url: '/subpkg/cgsupplierlist/cgsupplierlist?plainTime=' + plainTime.value
			})
		} else {
			uni.$showMsg("禁止访问")
		}

	}
	const gotoSgOrder = () => {
		uni.navigateTo({
			url: '/subpkg/sgorder/sgorder?plainTime=' + plainTime.value
		})
	}
	const dateChange = (e) => {
		plainTime.value = e.detail.value
		onSearch()
	}
</script>

<style lang="scss">
	.container {
		display: flex;
		padding: 8px 10px;
		height: 100vh;
		background-color: #eff0f1;
		box-sizing: border-box;
		flex-direction: column;
		position: relative;

		.header {
			width: 86%;
			margin: 0px auto;
			margin-bottom: 8px;

			.notify {
				display: flex;
				// margin-bottom: 20px;
				border-radius: 6px;
				font-size: 12px;
				overflow: hidden;
				box-shadow: 4px 4px 4px darkgray;
				height: 18vh;

				.left {
					background-color: white;
					width: 70px;
					margin-right: 5px;

					.tqyb {
						display: flex;
						height: 100%;
						width: 100%;
						justify-content: center;
						writing-mode: vertical-rl;
						align-items: center;

					}

				}

				.right {
					display: flex;
					flex-direction: column;
					flex: 1;

					.plainTime {
						padding-left: 12px;
						background-color: white;
						line-height: 40px;
						border-bottom: darkgray 1px solid;
					}

					// .notidetail {
					//      padding: 0px 6px;  
					// 	flex: 1;
					// 	background-color: white;

					// 	.item{
					// 		color: crimson;
					// 		margin-top: 4px;
					// 		background-color: #F5F5F5 ;
					// 		padding: 6px 6px;
					// 		&:active{
					// 			background-color: #E0E0E0 ;
					// 		}
					// 	}
					// }
					.notidetail2 {
						padding: 8px 6px;
						flex: 1;
						background-color: white;
						display: flex;

						.item {
							color: gray;
							flex: 1;
							height: 100%;
							display: flex;
							font-size: 16px;
							align-items: center;
							justify-content: center;

							&:active {
								border-radius: 8px;
								background-color: #E0E0E0;
							}

							text {}
						}
					}
				}
			}


		}

		.content {
			flex: 1;
			overflow-y: auto;
			padding-bottom: 50px;
			margin-top: 4px;
			width: 86%;
			margin: 0px auto;

			.item {

				color: black;
				font-size: 12px;
				height: 120px;
				margin: 0px auto;
				border-radius: 6px;
				display: flex;
				flex-direction: column;
				justify-content: space-between;
				padding: 8px;
				margin-bottom: 12px;
				background-color: white;
				// background-image: linear-gradient(to right, rgb(42, 70, 179), rgb(80, 244, 247));

				&:active {
					background-color: lightgray;
					// background-image: linear-gradient(to right, rgb(28, 55, 162), rgb(80, 244, 247));
				}

				.title1 {
					display: flex;
					justify-content: space-between;
				}

				.title2 {
					display: flex;
					justify-content: space-between;

					.titlesub2 {
						.money {
							font-weight: 700;
						}
					}
				}

				.plainTime {
					color: #fbb957;
				}

				.title3 {
					display: flex;
					align-items: center;

					progress {
						flex: 1;
						display: inline-block;
						margin-right: 4px;
					}
				}
			}
		}

		.bottom {
			width: 100%;
			position: absolute;
			left: 0;
			bottom: 0;
			height: 50px;
		}

	}
</style>