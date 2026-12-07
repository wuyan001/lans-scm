<template>
	<view class="container">
		<view class="notify">
			<view class="left">
				<view class="tqyb">
					<text>天气预报</text>
				</view>
			</view>
			<view class="right">
				<uni-notice-bar show-icon scrollable text="您有新的询价单,请尽快处理." />
				<view class="notidetail">
					<view>收到订单23份</view>
					<view>收到订单23份</view>
					<view>收到订单23份</view>
				</view>
			</view>
		</view>
		<view style="margin-bottom: 8px;">
			<van-tabs :ellipsis="false" ref="tabref" color="#00f" @change="changtab">
				<van-tab title="未发布"></van-tab>
				<van-tab title="询价"></van-tab>
				<!-- <van-tab title="报价截止"></van-tab> -->
				<!-- <van-tab title="已公布"></van-tab> -->
				<van-tab title="评标"></van-tab>
				<van-tab title="授标"></van-tab>
			</van-tabs>
		</view>

		<scroll-view scroll-y="true" :style="{height:scrollview_height+'px'}">
			<view class="item" v-for="item in list_data" :key="item.id" @click="gotoPage(item)">
				<view style="display: flex;justify-content: space-between;">
					<text style="color: #fbb957;">标&ensp;&ensp;&ensp;&ensp;题:&ensp;{{item.title}}</text>
					<text>数量:&ensp;{{item.count}}</text>
				</view>
				<view>创建日期:&ensp;{{item.createTime}}</view>
				<view>报价时间:&ensp;{{item.quoteStartTime}}&ensp;至&ensp;{{item.quoteEndTime}}</view>
				<view>公布日期:&ensp;{{item.publicTime}}</view>
				<view class="title3" v-if="tab_index != 0 ">
					<text>报价进度:&nbsp;&nbsp;</text>
					<progress active-color="#fbb957" font-size="13" stroke-width="3" :percent="item.percent_quote" />
					<text>{{item.count_quote}}/{{item.count}}</text>
				</view>	
				<view :class="item.allQuote ? 'allquote' : 'partquote'">
					<view>报价失效:&ensp;{{item.loseTime}}</view>
					标&ensp;&ensp;&ensp;&ensp;签:&ensp;{{item.allQuote ? '全部报价' : '部分报价'}}
				</view>
			</view>
		</scroll-view>
	</view>
</template>

<script setup>
	import {
		onPullDownRefresh
	} from "@dcloudio/uni-app"
	import {
		onMounted,
		ref
	} from "vue";
	import {
		useUserStore
	} from "@/stores/user";
	import {
		XyOrderState
	} from "../../utils/commonutils";
	const list_data = ref([])
	const uid = useUserStore().userinfo.uid
	const scrollview_height = ref(300)
	onMounted(() => {
		//获取屏幕高度
		let windowheight = uni.getSystemInfoSync().windowHeight
		scrollview_height.value = windowheight * 0.82 - 100

		onSearch()
	})
	onPullDownRefresh(() => {
		onSearch(() => uni.stopPullDownRefresh())
	})
	const gotoPage = (item) => {
		console.log(tab_index)
		if (tab_index == 0) {
			uni.navigateTo({
				url: "/subpkg/xjbinding/xjbinding?orderId=" + item.id
			})
		} else {
			uni.navigateTo({
				url: "/subpkg/xjtender/xjtender?orderId=" + item.id + "&uid=" + uid+"&tab_index="+tab_index
			})
		}

	}
	const onSearch = async (cb) => {
		const {
			data
		} = await uni.$http.get("xcx/xy/list_cg", {
			cgId: uid,
			orderState
		})

        

		data.data.forEach(order => {
			let percent_quote = (order.count_quote * 100 / order.count).toFixed(1)
			order.percent_quote = percent_quote
		})

		list_data.value = data.data
		cb && cb()
	}
	var orderState = XyOrderState.INIT
	var tab_index = 0
	const changtab = (e) => {
		tab_index = e.detail.index
		//请求服务端
		if (tab_index == 0) {
			orderState = XyOrderState.INIT
		} else if (tab_index == 1) {
			orderState = XyOrderState.QUOTERECEIVED
		} else if (tab_index == 2) {
			orderState = XyOrderState.QUOTEEND
		} else if (tab_index == 3) {
			orderState = XyOrderState.PUBLISHED
		}
		onSearch()
	}
</script>

<style lang="scss">
	.container {
		padding-top: 20px;

		.notify {
			display: flex;
			width: 80%;
			margin: 0 auto 20px;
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

		.item {
			padding: 8px;
			width: 86%;
			margin: 0 auto;
			font-size: 13px;
			background-color: white;
			margin-bottom: 8px;
			border-radius: 8px;

			&:active {
				background-color: lightgray;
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

			.allquote {
				color: #00aa00;
			}

			.partquote {
				color: #005500,
			}

		}
	}
</style>