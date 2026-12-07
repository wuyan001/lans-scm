<template>
	<view class="container">
		<view class="header-bg"></view>
		<view class="header">
			<uni-collapse>
				<uni-collapse-item :title="collTitle">
					<view class="content">
						<uni-row>
							<uni-col :span="5">门店名称：</uni-col>
							<uni-col :span="19">{{userinfo.mdName}}</uni-col>
						</uni-row>
						<uni-row>
							<uni-col :span="5">档口名称：</uni-col>
							<uni-col :span="19">{{userinfo.deptName}}</uni-col>
						</uni-row>
						<uni-row>
							<uni-col :span="5">下&ensp;单&ensp;人：</uni-col>
							<uni-col :span="19">{{userinfo.nickname}}</uni-col>
						</uni-row>
						<uni-row @click="dateChange">
							<uni-col :span="5">收货日期：</uni-col>
							<uni-col :span="7">
								<picker mode="date" :value="picker_time" @change="dateChange">
									<text>{{picker_time}}</text>
								</picker>
							</uni-col>
							<uni-col :span="11" offset="1">
								<radio-group @change="radioChange">
									<label>
										<radio style="transform:scale(0.7)" value="1" checked="true" /> 上午
									</label>
									<label>
										<radio style="transform:scale(0.7)" value="2" /> 下午
									</label>
								</radio-group>
							</uni-col>
						</uni-row>
						<uni-row>
							<uni-col :span="5">品类数量：</uni-col>
							<uni-col :span="19">{{count_goods}}</uni-col>
						</uni-row>
						<uni-row>
							<uni-col :span="5">金&ensp;&ensp;额(¥)：</uni-col>
							<uni-col :span="19">{{money.toFixed(1)}}</uni-col>
						</uni-row>
						<uni-row>
							<uni-col :span="5">备&ensp;&ensp;&ensp;&ensp;注：</uni-col>
							<uni-col :span="19">
								<view class="orderps" @click="showps">{{orderps}}</view>
							</uni-col>
						</uni-row>
					</view>
				</uni-collapse-item>

			</uni-collapse>
		</view>
		<view class="ordercontent">
			<uni-section title="订单详情" type="line" />
			<scroll-view scroll-y="true" class="cartdetail">
				<block v-for="item in list_cart " :key="item.id">
					<my-goods :goods="item" :showMultiUnit="true" :show-num="true" @num-change="numchange"></my-goods>
				</block>
			</scroll-view>
			<!-- 	<view class="bottom">
				<button type="primary" style=" background-color:#4f6c7a;  margin-left: 12px; margin-right: 12px;" @click="btsubmit">提交</button>
			</view> -->


			<uni-popup ref="psdialog" type="dialog">
				<uni-popup-dialog ref="inputClose" mode="input" title="单据备注" :value="orderps" placeholder="请输入内容"
					@confirm="dialogInputConfirm"></uni-popup-dialog>
			</uni-popup>
		</view>

		<view class="bottom">
			<button type="primary" style=" background-color:#4f6c7a;  margin-left: 12px; margin-right: 12px;"
				@click="btsubmit">提交</button>
		</view>
	</view>
</template>

<script setup>
	import {
		useCartStore
	} from '@/stores/cart';
	import {
		useUserStore
	} from '@/stores/user';
	import {
		storeToRefs
	} from "pinia"
	import {
		timeformate,
		timeformateCode,
		timeformate_ymd_tomorrow,
		OrderState,
		OrderType
	} from '@/utils/commonutils';
	import {
		ref,
		computed
	} from 'vue';
	import {
		role_pszx,
		role_csz
	} from '@/utils/commonutils';
	const inputDialog = ref()
	const cartStore = useCartStore()
	const userStore = useUserStore()

	const picker_time = ref(timeformate_ymd_tomorrow())
	// const plainTime = ref(timeformate_ymd_tomorrow() + " 09:00:00")
	const ampm = ref('上午')
	const collTitle = computed(() => {
		return '到货日期：' + picker_time.value + '●' + ampm.value
	})

	const radioChange = (evt) => {
		let time_ampm = evt.detail.value
		if (evt.detail.value == 1) {
			ampm.value = '上午'
		} else if (evt.detail.value == 2) {
			ampm.value = '下午'
		}
	}
	const plainTime = computed(() => {
		if (ampm.value == '上午') {
			return picker_time.value + " " + '09:00:00'
		} else if (ampm.value == '下午') {
			return picker_time.value + " " + '15:00:00'
		}
	})




	const {
		userinfo
	} = userStore
	const {
		list_cart,
		money,
		count_goods
	} = storeToRefs(cartStore)
	const numchange = (e) => {
		cartStore.updateCart(e)
	}
	const orderps = ref()
	const psdialog = ref()
	const dateChange = (e) => {
		picker_time.value = e.detail.value

	}
	const showps = () => {
		psdialog.value.open()
	}
	const dialogInputConfirm = (val) => {
		orderps.value = val
		psdialog.value.close()
	}
	const btsubmit = () => {
		if (count_goods.value == 0) {
			return uni.$showMsg("请选择商品")
		}

		uni.showModal({
			title: '注意',
			content: '确定提交此单据吗？',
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
		const list_roleTags = userinfo.list_roleTags
		// var orderType = list_roleTags.includes(role_pszx) ? OrderType.CG : OrderType.SG
		var order = {
			id: 0,
			code: 'DHX' + timeformateCode(),
			createTime: timeformate(),
			state: OrderState.INIT,
			type: OrderType.SG,
			// type: orderType,
			count: count_goods.value,
			plainTime: plainTime.value,
			sum: money.value.toFixed(1),
			createBy: userinfo.nickname,
			deptId: userinfo.deptId,
			mdId: userinfo.mdId,
			deptName: userinfo.deptName,
			linkman: userinfo.nickname,
			likmanmobile: userinfo.mobile,
			enterpriseId: userinfo.enterpriseId,
			ps: orderps.value,
			uid: userinfo.uid,
			userDept: userinfo.deptName
		}
		const list_items = list_cart.value.map(item => ({
			...item
		}))
		list_items.forEach(item => {
			item.goodsName = item.name
			item.goodsCode = item.code
			item.goodsPrice = item.price
			item.supplierName = item.supplierName
			item.supplierId = item.supplierId
			item.orderType = OrderType.SG,
				// item.orderType = orderType,
				item.goodsSpec = item.spec
			item.goodsId = item.id
			item.ratio = item.ratio
			// item.orderUnitId = item.orderUnitId //订货单位id--进行传导
			item.sn = item.sn
			item.multiUnit = item.multiUnit //多单位标志--也携带上
			item.materialTypes = item.materialTypes
			item.enterpriseId = userinfo.enterpriseId
			item.plainTime = plainTime.value
			item.id = 0
			item.mdId = userinfo.mdId
			item.deptId = userinfo.deptId
			item.orderCount = item.order_count
			item.unit = item.unit_base

		})
		order.list_items = list_items

		// console.log("order::" + JSON.stringify(order));
		const {
			data
		} = await uni.$http.post("mobile/order/saveOrUpdate", order)
		if (data.code == 200) {
			list_cart.value.length = 0
			cartStore.clearCartStorage()
			//如果是厨师长
			if (list_roleTags.includes(role_csz) || list_roleTags.includes(role_pszx)) {
				uni.navigateTo({
					url: '/subpkg/cgsupplierlist/cgsupplierlist?plainTime=' + picker_time.value
				})
			} else {
				uni.navigateBack({
					delta: 2
				})
			}

			uni.$showMsg("提交成功")
		} else {
			uni.$showMsg(data.msg)
		}
	}
</script>

<style lang="scss">
	.container {
		height: 100vh;
		display: flex;
		flex-direction: column;
		box-sizing: border-box;
		overflow: hidden;
		position: relative;
		background-color: #eff0f1;

		.header-bg {
			height: 22px;
			position: absolute;
			border-bottom-right-radius: 50%;
			border-bottom-left-radius: 50%;
			width: 100%;
			top: 0px;
			left: 0px;
			background-color: #4f6c7a;
		}

		.header {
			padding: 0px 16px;
			z-index: 99;

			.uni-collapse {
				box-shadow: 2px 2px 6px 2px darkgray;
			}

			.content {
				padding: 0px 12px;

				.uni-row {
					height: 30px;
					line-height: 30px;
					font-size: 12px;

				}

				.uni-col {}

				.orderps {
					height: 30px;
				}
			}
		}


		.ordercontent {
			flex: 1;
			padding: 0px 16px;
			margin-bottom: 50px;
			overflow: auto;

			.uni-section .uni-section-header__decoration {
				background-color: #c1402b;
			}

			.cartdetail {
				height: 100%;
				background-color: white;
			}
		}

		.bottom {
			position: absolute;
			height: 50px;
			width: 100%;
			bottom: 0;
			left: 0;
		}
	}
</style>