<!-- 总部供应商接单首页 -->

<template>
	<view class="container">
		<view class="header">
			<view class="bg"></view>
			<view class="plainTime">
				<picker style="width: 100%;" mode="date" :value="plainTime" @change="dateChange">
					<text style="color:black;">到货日期:&emsp;&emsp;</text>
					<text style="color:#fbb957;font-weight: 700;">{{plainTime}}</text>
				</picker>
			</view>
		</view>
		<!-- 	<view class="content">
			<view class="item" @click="gotoDetail(item)" v-for="(item,i) in list_data " :key="i">
				<view class="title1">
					<text>送货日期:&nbsp;&nbsp;{{item.plainTime}}</text>
					<text>金额(¥):&nbsp;&nbsp;{{item.money}}</text>
				</view>
				<view class="title2">
					<text>品种数量:&nbsp;&nbsp;{{item.itemCount}}</text>
					<text>门店:&nbsp;&nbsp;{{item.mdCount}}</text>

				</view>
			</view>
		</view> -->
		<scroll-view scroll-y="true" class="content">
			<view class="item" @click="gotoDetail(item)" v-for="(item,i) in list_data " :key="i">
				<view class="title2 plainTime">
					<text>采购方名称:&nbsp;&nbsp;{{item.puchaseName}}</text>
				</view>
				<view class="title1" v-if="!item.exterpurchase">
					<text>单据编号:&nbsp;&nbsp;{{item.billcode}}</text>
					<!-- <text>{{item.deptName}}</text> -->
				</view>
				<!-- <view class="title2 plainTime"> -->
				<view class="title2">
					<text>收货日期:&nbsp;&nbsp;{{item.plainTime}}</text>
				</view>

				<view class="title2 plainTime" v-if="item.exterpurchase">
					<text>门店数量:&nbsp;&nbsp;{{item.mdCount}}</text>
				</view>
				<view class="title2">
					<text>品种数量:&nbsp;&nbsp;{{item.itemCount}}</text>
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
					<text>{{item.count_weight_back}}/{{item.itemCount}}</text>
				</view>
				<view class="title2">
					<!-- <text>{{item.plainTime}}</text> -->
					<view class="titlesub2">
						<text>合计&nbsp;</text>
						<text class="money">¥{{item.money}}</text>
					</view>
					<!-- <text>下单人:nbsp;&nbsp;{{item.linkman}}</text> -->
				</view>
			</view>
		</scroll-view>
	</view>
</template>

<script setup>
	import {
		onMounted,
		ref
	} from 'vue';
	import {
		useUserStore
	} from '@/stores/user.js'
	import {
		onPullDownRefresh
	} from '@dcloudio/uni-app'
	import {
		role_cgy
	} from '@/utils/commonutils';
	import {
		timeformate_ymd_tomorrow
	} from '@/utils/commonutils.js'
	const userinfo = useUserStore().userinfo
	const list_roleTags = userinfo.list_roleTags
	const list_data = ref([])
	const plainTime = ref(timeformate_ymd_tomorrow())
	onMounted(() => {
		search()
	})

	const search = async (cb) => {
	     //普通供应商,总部供应商,配送中心,厨师长
			const {
				data
				// } = await uni.$http.get("xcx/supplier/listIdleReceipt", {
			} = await uni.$http.get("xcx/supplier/listIdleReceipt_zb", {
				supplierId: userinfo.supplierId,
				plainTime: plainTime.value
			})
			list_data.value = data.data
		cb && cb()


	}
	onPullDownRefresh(() => {
		search(() => uni.stopPullDownRefresh())
	})
	const dateChange = (e) => {
		plainTime.value = e.detail.value
		search()
	}
	const gotoDetail = (item) => {

		// uni.navigateTo({
		// 	url: '/subpkg/supplierdategoods/supplierdategoods?supplierId=' + item.supplierId + '&plainTime=' +
		// 		plainTime.value + '&state=3' + '&orderType=' + item.orderType
		// })
		// uni.navigateTo({
		// 	url: '/subpkg/supplierdategoods/supplierdategoods?supplierId=' + item.supplierId + '&plainTime=' +
		// 		plainTime.value + '&orderType=' + item.orderType
		// })
		if (item.exterpurchase) {
			uni.navigateTo({
				url: '/subpkg/supplierdategoods/supplierdategoods?supplierId=' + userinfo.supplierId +
					'&plainTime=' +
					plainTime.value
			})
		} else {
			uni.navigateTo({
				url: '/subpkg/orderdetail/orderdetail?orderId=' + item.orderIds
			})
		}


	}
</script>

<style lang="scss">
	.container {
		display: flex;
		height: 100vh;
		box-sizing: border-box;
		overflow: hidden;
		flex-direction: column;
		position: relative;

		.header {
			position: relative;

			.bg {
				height: 40px;
				width: 100%;
				border-bottom-left-radius: 50%;
				border-bottom-right-radius: 50%;
				position: absolute;
				top: 0;
				background-color: #4f6c7a;

			}

			.plainTime {
				display: flex;
				justify-content: center;
				position: relative;
				text-align: center;
				width: 80%;
				height: 50px;
				line-height: 50px;
				background-color: white;
				border-radius: 8px;
				box-shadow: 2px 2px 2px 2px darkgray;
				margin: 0 auto;
				z-index: 99;
				font-size: 13px;
			}
		}

		.content {

			overflow-y: auto;
			width: 86%;
			padding: 0px 6px;
              margin:  20px auto;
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

		// .content {
		// 	padding: 0px 6px;
		// 	margin-top: 20px;

		// 	.item {
		// 		color: white;
		// 		font-size: 14px;
		// 		height: 50px;
		// 		border-radius: 6px;
		// 		display: flex;
		// 		flex-direction: column;
		// 		justify-content: space-between;
		// 		padding: 8px;
		// 		margin-bottom: 12px;
		// 		background-image: linear-gradient(to right, rgb(42, 70, 179), rgb(80, 244, 247));

		// 		&:active {
		// 			background-image: linear-gradient(to right, rgb(28, 55, 162), rgb(80, 244, 247));
		// 		}

		// 		.title1 {
		// 			display: flex;
		// 			justify-content: space-between;
		// 		}

		// 		.title2 {
		// 			display: flex;
		// 			justify-content: space-between;
		// 		}
		// 	}
		// }
	}
</style>