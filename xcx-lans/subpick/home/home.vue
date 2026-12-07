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
					<uni-notice-bar background-color="#fff" color="#fbb957" show-icon scrollable
						text="您有新的档口单据,请尽快处理." />
					<view class="notidetail">
						<view>收到订单23份</view>
						<view>收到订单23份</view>
						<view>收到订单23份</view>
					</view>
				</view>
			</view>
		</view>
		<scroll-view scroll-y="true" class="content" >
			<view class="item" @click="gotoDetail(item)" v-for="(item,i) in list_data " :key="i">
				<view class="title1">
					<text>单据编号:&nbsp;&nbsp;{{item.code}}</text>
					<text>{{item.linkman}}</text>
				</view>
				<view class="title2 plainTime">
					<text>收货日期:&nbsp;&nbsp;{{item.plainTime}}</text>
				</view>
			
				<view class="title2">
					<text>下单部门:&nbsp;&nbsp;{{item.deptName}}</text>
				</view>
				<view class="title2">
					<text>品种数量:&nbsp;&nbsp;{{item.count}}</text>
				</view>
				
		<!-- 		<view class="title3">
					<text>接单进度:&nbsp;&nbsp;</text>
					<progress  active-color="#fbb957"    font-size="13" stroke-width="3"    :percent="item.percent_weight" />
				    <text>{{item.count_weight}}/{{item.count}}</text>
				</view> -->
				<view class="title3">
					<text>验收进度:&nbsp;&nbsp;</text>
					<progress active-color="#fbb957"    font-size="13" stroke-width="3"   :percent="item.percent_weight_back" />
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
			<button type="primary" style="background-color: #4f6c7a; width: 96%;" @click="createReceipt">新建领料单</button>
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
		RoleType
	} from '@/utils/commonutils';

	const userinfo = useUserStore().userinfo
	const list_data = ref([])
	onShow(() => {
		onSearch()
	})
	const onSearch = async (cb) => {
		const {
			data
		} = await uni.$http.get('xcx/pick/getOrders', {
			uid: userinfo.uid
		})
		cb && cb()
		data.data.forEach(order =>{
		let count = 	parseInt(order.count)
			if(count != 0 ){
				// let percent_weight =( order.count_weight *100 /count).toFixed(1)
				let percent_weight_back = (order.count_weight_back * 100 / count).toFixed(1)
			    // order.percent_weight = percent_weight
				order.percent_weight_back = percent_weight_back
			}
		})
		list_data.value = data.data
	}
	const createReceipt = () => {
		uni.navigateTo({
			url: '/subpick/placeOrder/placeOrder'
		})
	}
	const gotoDetail = (order) => {
		uni.navigateTo({
			url: '/subpkg/orderdetail/orderdetail?orderId=' + order.id
		})
	}
	onPullDownRefresh(() => {
		onSearch(() => uni.stopPullDownRefresh())
	})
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
				margin-bottom: 20px;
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

					.notidetail {
						padding: 4px;
						flex: 1;
						display: flex;
						justify-content: space-between;
						flex-direction: column;
						background-color: white;
					}
				}
			}

			.btn {
				width: 100%;
				display: flex;
				margin-top: 6px;
				justify-content: flex-end;

				.pipei {
					// background-color: #4f6c7a;
					// margin-right: 2px;
					padding: 2px 10px;
					color: black;
					background-color: #fbb957;
					// margin-right: 20px;
					font-weight: 700;
					// float: right;
					border: 1px #fbb957 solid;
					// box-shadow: 2px 2px 2px 2px darkgray;
					font-size: 12px;
					border-radius: 4px;

					&:active {
						color: gray;
					}

				}
			}

			// .line{
			// 	height: 0.1px;
			// 	margin-top: 8px;
			// 	background-color: lightgray;
			// }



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
				.plainTime{
					color: #fbb957;
				}
				.title3{
					display: flex;
					align-items: center;
					progress{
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