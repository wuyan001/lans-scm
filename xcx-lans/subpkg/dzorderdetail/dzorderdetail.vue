<template>
	<view class="container">
		<view class="orderinfo">
			<view class="title">
				<text>品种数量:{{order?.count}}</text>
				<text>实际金额:{{order?.sum}}</text>
			</view>
			<view class="title">
				<text>送货时间:{{convertTime(order?.plainTime)}}</text>
				<text :class="{'btn':list_roleTags.includes(role_gys)}"
					@click="changeDz(2,{})">优惠金额:{{order?.yhSum}}</text>
			</view>
			<view class="title">
				<text>验收时间:{{convertTime(order?.ysTime)}}</text>
				<text>结算金额:{{order?.zzSum}}</text>
			</view>
		</view>
		<view class="raido-title">
			<label class="radio" @click="changeAll">
				<checkbox style="transform:scale(0.7)" :checked="cball" /><text>全选</text>
			</label>
		</view>
		<view class="list">
			<view class="item" v-for="(item,index) in order?.list_items" :key="index">
				<view class="left">
					<label>
						<checkbox :disabled="item.dzState != DzState.NORMAL" @click="checkItem(item)"
							style="transform:scale(0.7)" :checked="item.checked" />
					</label>
				</view>
				<view class="right">
					<uni-row>
						<uni-col :span="8">
							<text class="goods-name">{{item.goodsName}}</text>
						</uni-col>
						<uni-col :span="8">实收量:{{item.actualCount}}</uni-col>
						<uni-col :span="8">
							<text>金额:{{item.sum}}</text>

						</uni-col>
					</uni-row>
					<uni-row>
						<uni-col :span="8">订单量:{{item.orderCount}}</uni-col>
						<uni-col :span="8">
							<text>实收价格:{{item.actualPrice}}</text>
						</uni-col>
						<uni-col :span="8">单位:{{item.unit}}</uni-col>
					</uni-row>
					<uni-row>
						<uni-col>
							<text class="btn" @click="changeDz(1,item)">{{item.dzState == DzState.AGREEN_ALL ? '对账单价':'申请单价'}}:{{item.dzPrice}}</text>
						</uni-col>
					</uni-row>
					<uni-row>
						<text>备注:</text>
						<text>
							{{item.dzPs}}
						</text>
					</uni-row>
				</view>


				<view class="dz-state" :class="[
				item.dzState == DzState.NORMAL ? 'dz-state-normal' :'',
				item.dzState == DzState.AGREEN ? 'dz-state-hd' :'',
				item.dzState == DzState.REJECT ? 'dz-state-cy' :'',
				item.dzState == DzState.AGREEN_ALL ? 'dz-state-dzend' :''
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
				<uni-row v-if="changeType ==1">
					<uni-col :span="5">价格:</uni-col>
					<uni-col :span="19">
						<uni-easyinput type="digit" trim="both" :clearable="false" v-model="pop_price"
							placeholder="请输入价格" /></uni-col>
				</uni-row>
				<uni-row v-if="changeType ==1">
					<uni-col :span="5">备注:</uni-col>
					<uni-col :span="19">
						<uni-easyinput v-model="pop_ps" placeholder="请输入备注" /></uni-col>
				</uni-row>

				<view class="btns">
					<button type="default" size="mini" @click="btcancel">取消</button>
					<button type="primary" size="mini" @click="btchange">确定</button>
				</view>
			</view>
		</uni-popup>
	</view>
</template>

<script setup>
	import {
		onLoad
	} from '@dcloudio/uni-app'
	import {
		ref
	} from 'vue';
	import {
		DzState,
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
	const userinfo = useUserStore().userinfo
	const list_roleTags = userinfo.list_roleTags
	onLoad((options) => {
		orderId.value = options.orderId
		onSearch()
	})
	const onSearch = async () => {
		const {
			data
		} = await uni.$http.get("xcx/dz/findById", {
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
	}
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
			if (item.dzState == DzState.AGREEN_ALL) return uni.$showMsg('已完成对账,不允许修改')
			pop_title.value = item.goodsName
			pop_price.value = item.dzPrice
			pop_ps.value = item.dzPs
		} else { //单据优惠金额
			//如果不是供应商---直接退出--不允许修改优惠金额
			if (!list_roleTags.includes(role_gys)) {
				return
			}
			pop_title.value = "优惠金额"
			pop_yhsum.value = order.value.yhSum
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
						let popprice = parseFloat(pop_price.value)
						let actualprice = parseFloat(clickitem.value.actualPrice)
						if (popprice == actualprice) {
							clickitem.value.dzState = DzState.AGREEN
						} else {
							clickitem.value.dzState = DzState.REJECT
						}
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

		}
	}
	const convertDzState = (state) => {
		if (state == DzState.NORMAL) {
			return '未核对'
		} else if (state == DzState.REJECT) {
			return '有异议'
		} else if (state == DzState.AGREEN) {
			return '已核对'
		} else if (state == DzState.AGREEN_ALL) {
			return '对账完成'
		} else if (state == DzState.END) {
			return '结束'
		} else {
			return '错误'
		}
	}
	const cball = ref(false)
	const changeAll = () => {
		cball.value = !cball.value
		//只能选择默认的
		order.value.list_items.filter(item => item.dzState == DzState.NORMAL).forEach(item => item.checked = cball
			.value)
	}
	const checkItem = (item) => {
		item.checked = !item.checked
		//判断是否都选中了
		var checked_false = order.value.list_items.filter(item => item.dzState == DzState.NORMAL).findIndex(ii => !ii
			.checked)
		cball.value = checked_false == -1
	}
	const submitDzOrder = async () => {
		//1.将勾选的提取出来
		let items_checked = order.value.list_items.filter(item => item.checked)
		if (items_checked.length > 0) {
			items_checked.forEach(item => item.orderItemDzType = OrderItemDzType.INIT)
			let url = "xcx/dz/updateDzOrderItems?uid=" + userinfo.uid
			const {
				data
			} = await uni.$http.post(url, items_checked)
			if (data.code == 200) {
				//手动更改状态
				order.value.list_items.filter(item => item.checked).forEach(item => {
					item.checked = false
					item.dzState = DzState.AGREEN
				})
				//1.返回上个页面----如果全部已核对即可
				let index = order.value.list_items.findIndex(item => item.dzState == DzState.NORMAL)
				if (index == -1) { //没有未核对的
					uni.navigateBack()
				}
			} else {
				uni.$showMsg(data.msg)
			}
		} else {
			uni.$showMsg('请先选择单据')
		}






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

				.left {
					margin-right: 4px;
				}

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

		.bottom {
			width: 100%;
			// position: absolute;
			// bottom: 0;
			// left: 0;
		}
	}
</style>