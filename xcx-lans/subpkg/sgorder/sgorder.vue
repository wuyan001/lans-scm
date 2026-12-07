<!-- 厨师长查看各档口原始单据列表页 -->
<!-- 配送中心查看自己下的采购单列表 -->
<template>
	<view class="container">
		<view class="header">
			<view class="plainTime">
				<picker style="width: 100%;" mode="date" :value="plainTime" @change="dateChange">
					<text style="color:black;">到货日期:&ensp;</text>
					<text style="color:#fbb957;font-weight: 700;">{{plainTime}}</text>
				</picker>
			</view>
		</view>
		<scroll-view scroll-y="true" class="content">
			<view class="item" @click="gotoDetail(item)" v-for="(item,i) in list_data " :key="i">
				<view class="title1">
					<!--  -->
					<text>单据编号:&nbsp;&nbsp;{{item.code}}</text>
					<text>{{item.deptName}}</text>
				</view>
				<view class="title2 plainTime">
					<text>收货日期:&nbsp;&nbsp;{{item.plainTime}}</text>
				</view>

				<view class="title2">
					<!-- <text>门店名称:&nbsp;&nbsp;{{userinfo.mdName}}</text> -->
					<text>门店名称:&nbsp;&nbsp;{{item.mdName}}</text>
				</view>
				<view class="title2">
					<text>品种数量:&nbsp;&nbsp;{{item.count}}</text>
				</view>

				<view class="title3">
					<text>审核进度:&nbsp;&nbsp;</text>
					<progress active-color="#fbb957" font-size="13" stroke-width="3" :percent="item.percent_weight" />
					<text>{{item.count_weight}}/{{item.count}}</text>
				</view>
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
	</view>
</template>

<script setup>
	import {
		onMounted,
		ref
	} from 'vue';
	import {
		onLoad,
		onPullDownRefresh
	} from "@dcloudio/uni-app"
	import {
		useUserStore
	} from '@/stores/user.js'
	import {
		OrderState,
		RoleType
	} from '@/utils/commonutils';
	const userinfo = useUserStore().userinfo
	const list_data = ref([])
	const plainTime = ref()
	var count_uncheck_order = 0
	onMounted(() => {
		onSearch()
	})
	onLoad((options) => {
		plainTime.value = options.plainTime
	})
	const onSearch = async (cb) => {
		count_uncheck_order = 0;
		const {
			data
		} = await uni.$http.get('mobile/order/listByRole', {
			uid: userinfo.uid,
			plainTime: plainTime.value
		})
		cb && cb()
		data.data.forEach(order => {
			let count = parseInt(order.count)
			if (count != 0) {
				let percent_weight = (order.count_weight * 100 / count).toFixed(1)
				let percent_weight_back = (order.count_weight_back * 100 / count).toFixed(1)
				order.percent_weight = percent_weight
				order.percent_weight_back = percent_weight_back
			}
			if (order.state == OrderState.INIT) {
				count_uncheck_order++
			}
		})
		list_data.value = data.data
	}
	onPullDownRefresh(() => {
		onSearch(() => uni.stopPullDownRefresh())
	})
	const dateChange = (e) => {
		plainTime.value = e.detail.value
		onSearch()
	}
	const gotoDetail = (order) => {
		uni.navigateTo({
			url: '/subpkg/orderdetail/orderdetail?orderId=' + order.id
		})
	}
</script>

<style lang="scss">
	.container {
		width: 92%;
		margin: 0px auto;

		.header {
			font-size: 14px;
			margin-top: 12px;

			.plainTime {
				padding: 4px 8px;
				padding-left: 20px;
				background-color: #C8E6C9;
				border-radius: 8px;
				&:active {
					background-color: #E3F2FD;
				}
			}
		}

		.content {
			overflow-y: auto;
			margin-top: 12px;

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
	}
</style>