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
		<view class="content">
			<view class="item" @click="gotoDetail(item)" v-for="(item,i) in list_data " :key="i">
				<view class="title1">
					<text>送货日期:&nbsp;&nbsp;{{item.plainTime}}</text>
					<text>订货金额(¥):&nbsp;&nbsp;{{item.sum}}</text>
				</view>

				<view class="title2">
					<text>品种数量:&nbsp;&nbsp;{{item.count_orderitem}}</text>
					<text>门店:&nbsp;&nbsp;{{item.count_md}}</text>

				</view>


				<view class="title3" v-if="item.exterpurchase">
					<text v-if="item.handler" style="color:red">
						<text v-if="!item.dailyXj">外采合同(已处理)</text>
						<text v-if="item.dailyXj">外采询价(已处理)</text>
					</text>
					<text v-else style="color: red;">
						<text v-if="!item.dailyXj">外采合同(未处理)</text>
						<text v-if="item.dailyXj">外采询价(未处理)</text>
					</text>
					<text>进货金额(¥):&nbsp;&nbsp;{{item.sum2}}</text>
				</view>
				<view class="title3" v-else>
					<text style="color:white"> 仓配单</text>
					<!-- <text>进货金额(¥):&nbsp;&nbsp;{{item.sum}}</text> -->
				</view>
			</view>
		</view>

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
		onPullDownRefresh,
		onShow
	} from '@dcloudio/uni-app'
	import {
		role_gys,
		role_pszx
	} from '@/utils/commonutils';
	const userinfo = useUserStore().userinfo
	const list_roleTags = userinfo.list_roleTags
	const list_data = ref([])
	import {
		timeformate_ymd_tomorrow,
		OrderType
	} from '@/utils/commonutils.js'
	const plainTime = ref(timeformate_ymd_tomorrow())
	// onMounted(() => {
	// 	search()
	// })

	onShow(() => {
		search()
	})
	const dateChange = (e) => {
		plainTime.value = e.detail.value
		search()
	}
	const search = async (cb) => {
	 if (list_roleTags.includes(role_pszx)) { //配送中心
			const {
				data
			} = await uni.$http.get("xcx/supplier/listIdleReceipt_ps", {
				supplierId: userinfo.supplierId,
				plainTime: plainTime.value
			})
			list_data.value = data.data
		} else  if (list_roleTags.includes(role_gys)) { //总部供应商,
			const {
				data
			} = await uni.$http.get("xcx/supplier/listIdleReceipt", {
				supplierId: userinfo.supplierId,
				plainTime: plainTime.value
			})
			list_data.value = data.data
		}
		cb && cb()


	}
	onPullDownRefresh(() => {
		search(() => uni.stopPullDownRefresh())
	})
	const gotoDetail = (item) => {

		//日询价并且没有处理的单据
		if (item.dailyXj && !item.handler) {
			uni.navigateTo({
				url: '/subpkg/dailyxjps/dailyxjps?&plainTime=' + plainTime.value +
					"&exterpurchase=" + item.exterpurchase + "&handler=" + item.handler + "&dailyXj=" + item
					.dailyXj
			})
		} else {
			uni.navigateTo({
				url: '/subpkg/pssupplierlist/pssupplierlist?&plainTime=' + plainTime.value +
					"&exterpurchase=" + item.exterpurchase + "&handler=" + item.handler + "&dailyXj=" + item
					.dailyXj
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
			margin-top: 20px;
			padding: 0px 6px;

			.item {
				color: white;
				font-size: 14px;
				height: 50px;
				border-radius: 6px;
				display: flex;
				flex-direction: column;
				justify-content: space-between;
				padding: 8px;
				margin-bottom: 12px;
				background-image: linear-gradient(to right, rgb(42, 70, 179), rgb(80, 244, 247));

				&:active {
					background-image: linear-gradient(to right, rgb(28, 55, 162), rgb(80, 244, 247));
				}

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
</style>