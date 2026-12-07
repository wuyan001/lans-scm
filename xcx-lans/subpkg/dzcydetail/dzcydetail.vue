<template>
	<view class="container">
		<view class="orderinfo">
			<view class="title">
				<text>品种数量:{{order?.count}}</text>
				<text>实际金额:{{order?.sum}}</text>
			</view>
			<view class="title">
				<text>送货时间:{{convertTime(order?.plainTime)}}</text>
				<text :class="{'btn':userinfo.roleType == RoleType.GYS}"
					@click="changeDz(2,{})">优惠金额:{{order?.yhSum}}</text>
			</view>
			<view class="title">
				<text>验收时间:{{convertTime(order?.ysTime)}}</text>
				<text>结算金额:{{order?.zzSum}}</text>
			</view>
		</view>
		<view class="list">
			<view class="item" v-for="(item,index) in order?.list_items" :key="index">
				<view class="right">
					<view class="title">
						<text class="goods-name">{{item.goodsName}}</text>
					</view>
					<uni-row>
						<uni-col :span="8">
							<text> 单位:{{item.unit}}</text>
						</uni-col>
						<uni-col :span="8">
							<text>订单量:{{item.orderCount}}</text>
						</uni-col>
						<uni-col :span="8">
							<text>金额:{{item.sum}}</text>

						</uni-col>
					</uni-row>
					<uni-row>
						<uni-col :span="8">
							<text> 实收单价:{{item.actualPrice}}</text>
						</uni-col>
						<uni-col :span="8">实收量:{{item.actualCount}}</uni-col>
						<uni-col :span="8">
							<text :class="{'btn': item.cyStarter == userinfo.roleType }"
								@click="changeDz(1,item)">主张价格:{{item.dzPrice}}</text>
						</uni-col>
					</uni-row>
					<uni-row>

						<uni-col :span="8">
							<text class="btn" @click="openLogsDialog(item)">沟通日志</text>
						</uni-col>
						<uni-col :span="8" v-if="item.cyStarter != userinfo.roleType">
							<text class="btn" @click="agreenPrice(item)">同意</text>
						</uni-col>
						<uni-col :span="8" v-if="item.cyStarter != userinfo.roleType">
							<text class="btn" @click="changeDz(3,item)">拒绝</text>
						</uni-col>
					</uni-row>
					<uni-row>
						<uni-col>发起方:{{item.cyStarter == RoleType.GYS ? '供应方' : '采购方'}}</uni-col>
					</uni-row>
				</view>
				<view class="dz-state" :class="[
				item.dzState == DzState.NORMAL ? 'dz-state-normal' :'',
				item.dzState == DzState.AGREEN ? 'dz-state-hd' :'',
				item.dzState == DzState.REJECT ? 'dz-state-cy' :'',
				item.dzState == DzState.REJECT_BD ? 'dz-state-cybd' :'',
				item.dzState == DzState.AGREEN_ALL ? 'dz-state-dzend' :'',
				]">
					{{convertDzState(item.dzState)}}
				</view>
			</view>
		</view>


		<view class="bottom">
			<button @click="submitDzOrder">批量实收价格提交</button>
		</view>
		<uni-popup ref="popup" :is-mask-click="false" background-color="#fff" :animation="false">
			<view class="pop-container">
				<view class="title">{{pop_title}}</view>
				<uni-row v-if="changeType == 2">
					<uni-col :span="5">优惠金额:</uni-col>
					<uni-col :span="19">
						<uni-easyinput type="digit" trim="both" :clearable="false" v-model="pop_yhsum"
							placeholder="请输入金额" /></uni-col>
				</uni-row>
				<uni-row v-if="changeType ==1 || changeType == 3">
					<uni-col :span="5">主张价格:</uni-col>
					<uni-col :span="19">
						<uni-easyinput type="digit" trim="both" :clearable="false" v-model="pop_price"
							placeholder="请输入价格" /></uni-col>
				</uni-row>
				<uni-row v-if="changeType ==1 || changeType == 3">
					<uni-col :span="5">理由:</uni-col>
					<uni-col :span="19">
						<uni-easyinput v-model="pop_ps" placeholder="请填写理由" /></uni-col>
				</uni-row>

				<view class="btns">
					<button type="default" size="mini" @click="btcancel">取消</button>
					<button type="primary" size="mini" @click="btchange">确定</button>
				</view>
			</view>
		</uni-popup>

		<uni-popup ref="popup_logs" background-color="#fff">
			<view class="pop-container-logs">
				<view class="title">差异沟通日志</view>
				<view class="list">
					<view class="item-log" v-for="(item,index) in dz_logs" :key="index">
						<view class="header">
							<view class="time-container">
								<text class="yq"></text>
								<text>{{item.dzTime}}</text>
							</view>
							<text class="laiyuan">来源:{{item.roleType == RoleType.GYS ?  '供应方' : '采购方'}}</text>
						</view>
						<view class="price" v-if="item.dzPrice != null && item.dzPrice.trim().length > 0 ">
							<text>主张价格:{{item.dzPrice}}</text>
						</view>
						<view class="liyou">
							<text>{{item.dzPs}}</text>
						</view>
					</view>
				</view>
			</view>
		</uni-popup>
	</view>
</template>

<script setup>
	import {
		onLoad,
		onPullDownRefresh
	} from '@dcloudio/uni-app'
	import {
		ref
	} from 'vue';
	import {
		DzState,
		RoleType,
		OrderItemDzType
	} from '@/utils/commonutils';
	import {
		useUserStore
	} from '@/stores/user';
	import {
		role_gys
	} from '@/utils/commonutils';
	const orderId = ref()
	const order = ref()
	const popup_logs = ref()
	const userinfo = useUserStore().userinfo
	onLoad((options) => {
		orderId.value = options.orderId
		onSearch()
	})
	const onSearch = async (cb) => {
		const {
			data
		} = await uni.$http.get("xcx/dz/getCyDetailByOrderId", {
			orderId: orderId.value,
			uid: userinfo.uid
		})
		let order_ = data.data
		let zzSum = (order_.sum - order_.yhSum).toFixed(1)
		order_.zzSum = zzSum
		order.value = order_
		uni.setNavigationBarTitle({
			title: order.value.djTitle
		})
		cb && cb()
	}

	//要使用下拉刷新-----------中间滑动区域,需要使用scrollview才可以--事件处理
	// onPullDownRefresh(() => {
	// 	onSearch(() => uni.stopPullDownRefresh())
	// })



	const convertTime = (time) => {
		if (!time) return ''
		let am = '09:00:00'
		let pm = '15:00:00'
		if (time.includes(am)) {
			return time.replace(am, '上午')
		} else if (time.includes(pm)) {
			return time.replace(pm, '下午')
		} else {
			return time
		}
	}

	const popup = ref()
	const clickitem = ref({})
	const changeType = ref(1) //1:金额 2:价格
	const pop_price = ref('')
	const pop_yhsum = ref('')
	const pop_title = ref('')
	const pop_ps = ref('')
	const changeDz = (type, item) => {
		changeType.value = type
		clickitem.value = item
		if (type == 1) { //详单单价
			if (item.cyStarter != userinfo.roleType) return
			if (item.dzState == DzState.AGREEN_ALL) return uni.$showMsg('已完成对账,不允许修改')
			pop_title.value = item.goodsName
			pop_price.value = item.dzPrice
			pop_ps.value = item.dzPs
		} else if (type == 2) { //单据优惠金额
			//如果不是供应商---直接退出--不允许修改优惠金额
			if (userinfo.roleType != RoleType.GYS) return
			pop_title.value = "优惠金额"
			pop_yhsum.value = order.value.yhSum
		} else if (type == 3) { //点击拒绝
			if (item.dzState == DzState.AGREEN_ALL) return uni.$showMsg('已完成对账,不允许修改')
			pop_title.value = "拒绝事项"
			pop_price.value = ''
			pop_ps.value = ''
		}

		popup.value.open('center')
	}
	const btcancel = () => {
		popup.value.close()
	}
	const btchange = () => {
		const regex = /^\d+(\.\d+)?$/;
		if (changeType.value == 1) { //详单价格---跟实收价格不一致,才可以走这里
			if (regex.test(pop_price.value)) {
				clickitem.value.dzPrice = pop_price.value
				clickitem.value.dzPs = pop_ps.value
				clickitem.value.orderItemDzType = OrderItemDzType.REQUEST
				let url = 'xcx/dz/updateDzOrderItemInfo?uid=' + userinfo.uid
				uni.$http.post(url, clickitem.value).then(res => {
					if (res.data.code == 200) {
						popup.value.close()
					} else {
						uni.$showMsg(res.data.msg)
					}
				}).catch(err => {
					uni.$showMsg(err)
				})
			} else {
				uni.$showMsg('输入格式不正确')
			}
		} else if (changeType.value == 2) { //单据金额--优惠金额
			if (regex.test(pop_yhsum.value)) {
				order.value.yhSum = pop_yhsum.value
				//进行提交---修改优惠金额与备注
				uni.$http.post('xcx/dz/updateDzYhSum', order.value).then(res => {
					if (res.data.code == 200) {
						let zzSum = (order.value.sum - order.value.yhSum).toFixed(1)
						order.value.zzSum = zzSum
						popup.value.close()
					} else {
						uni.$showMsg(res.data.msg)
					}
				}).catch(err => {
					uni.$showMsg(err)
				})
			} else {
				uni.$showMsg('输入格式不正确')
			}

		} else if (changeType.value == 3) { //拒绝---价格可输可不输,理由必须输入
			if (pop_ps.value.length == 0) return uni.$showMsg('请输入拒绝理由')
			if (pop_price.value.length > 0 && !regex.test(pop_price.value)) return uni.$showMsg('输入格式不正确')

			let pre_dzprice = clickitem.value.dzPrice

			clickitem.value.dzPrice = pop_price.value
			clickitem.value.dzPs = pop_ps.value
			clickitem.value.orderItemDzType = OrderItemDzType.REJECT

			clickitem.value.type = DzState.REJECT //将类型设置为拒绝
			let url = 'xcx/dz/updateDzOrderItemInfo?uid=' + userinfo.uid
			uni.$http.post(url, clickitem.value).then(res => {
				if (res.data.code == 200) {
					clickitem.value.dzPrice = pre_dzprice
					popup.value.close()
				} else {
					uni.$showMsg(res.data.msg)
				}
			}).catch(err => {
				uni.$showMsg(err)
			})

		}
	}
	const convertDzState = (state) => {
		if (state == DzState.NORMAL) {
			return '未核对'
		} else if (state == DzState.REJECT) {
			return '有异议'
		} else if (state == DzState.AGREEN) {
			return '已核对'
		} else if (state == DzState.REJECT_BD) {
			return '已锁定'
		} else if (state == DzState.AGREEN_ALL) {
			return '对账完成'
		} else if (state == DzState.END) {
			return '结束'
		} else {
			return '错误'
		}
	}
	const dz_logs = ref([])
	const openLogsDialog = (item) => {
		clickitem.value = item
		popup_logs.value.open('center')
		requestLogs()
	}
	const requestLogs = async () => {
		const {
			data
		} = await uni.$http.get('xcx/dz/requestLogsByYsItemId', {
			ysItemId: clickitem.value.id
		})
		if (data.code == 200) {
			dz_logs.value = data.data.reverse()
		} else {
			uni.$showMsg(data.msg)
		}
	}
	//同意价格--同意的是对方的价格
	const agreenPrice = (item) => {
		if (item.dzState == DzState.AGREEN_ALL) return uni.$showMsg('已完成对账,不允许修改')
		uni.showModal({
			title: '提示',
			content: '确认同意当前价格吗',
			success: async (res) => {
				if (res.confirm) {
					item.orderItemDzType = OrderItemDzType.AGREE
					let url = 'xcx/dz/agreenCy?uid=' + userinfo.uid
					const {
						data
					} = await uni.$http.post(url, item)
					if (data.code == 200) {
						clickitem.value = item
						clickitem.value.dzState = DzState.AGREEN_ALL
					} else {
						uni.$showMsg(data.msg)
					}


				} else if (res.cancel) {
					console.log('用户点击取消');
				}
			}
		});



	}
</script>

<style lang="scss">
	.container {
		height: 100vh;
		box-sizing: border-box;
		padding: 2px 8px;
		position: relative;
		display: flex;
		flex-direction: column;

		.btn {
			background-color: lightgray;
			color: black;
			font-weight: bold;

			&:active {
				background-color: darkgray;
			}
		}

		.orderinfo {
			position: sticky;
			top: 0;
			padding: 4px 12px;
			background-color: white;
			font-size: 13px;
			box-sizing: border-box;
			box-shadow: 2px 2px 2px darkgray;

			.title {
				display: flex;
				justify-content: space-between;
				padding: 4px 0px;
				border-radius: 4px;
			}

		}

		.list {
			overflow: auto;

			.item {
				margin-bottom: 8px;
				border-bottom: 1px lightgray solid;
				padding: 4px 0px;
				display: flex;
				align-items: center;
				position: relative;



				.right {
					width: 100%;

					.uni-row {
						font-size: 13px;
						padding: 4px 0px;
					}

					.goods-name {
						color: black;
						font-weight: bold;
					}

				}

				.dz-state {
					font-size: 12px;
					position: absolute;
					right: 10px;
					writing-mode: vertical-rl;
					top: 30px;
				}

				.dz-state-cy {
					color: red;
				}

				.dz-state-cybd {
					color: #7f0000;
				}

				.dz-state-hd {
					color: green;
				}

				.dz-state-normal {
					color: darkgray;
				}

				.dz-state-dzend {
					color: orange;
				}
			}
		}


		.pop-container {
			width: 700rpx;
			padding: 10px 8px;

			.title {
				text-align: center;
				color: black;
				font-weight: bold;
				margin-bottom: 12px;
			}

			.uni-row {
				font-size: 14px;
				display: flex;
				align-items: center;
				margin-bottom: 4px;
			}

			.btns {
				margin-top: 8px;
				display: flex;
			}
		}

		.pop-container-logs {
			width: 700rpx;
			padding: 10px 8px;
			font-size: 13px;

			.title {
				text-align: center;
				font-weight: bold;
				color: black;
				font-size: 16px;
				margin-bottom: 12px;

			}

			.list {
				max-height: 400px;

				.item-log {
					padding: 4px 0px;
					border-bottom: 1px lightgray solid;

					.header {
						display: flex;
						justify-content: space-between;
						align-items: center;

						.time-container {
							display: flex;
							align-items: center;

							.yq {
								display: inline-block;
								width: 6px;
								height: 6px;
								margin-right: 4px;
								border-radius: 50%;
								background-color: red;
							}
						}

						.laiyuan {}

					}

					.price {
						padding-left: 10px;
					}

					.liyou {
						padding-left: 10px;
					}
				}
			}
		}

		.bottom {
			width: 100%;
		}
	}
</style>