<template>
	<view class="container">
		<view class="header-bg"></view>
		<view class="header">
			<uni-collapse>
				<uni-collapse-item title="领料单信息">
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
						<uni-row>
							<uni-col :span="5">品类数量：</uni-col>
							<uni-col :span="19">{{count_goods}}</uni-col>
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
					<my-goods :goods="item" :show-num="true" :show-price="false" @num-change="numchange"></my-goods>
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
	} from '@/stores/pickcart.js';
	import {
		useUserStore
	} from '@/stores/user';
	import {
		storeToRefs
	} from "pinia"
	import {
		timeformateCode
	} from '@/utils/commonutils';
	import {
		ref
	} from 'vue';
	const inputDialog = ref()
	const cartStore = useCartStore()
	const userStore = useUserStore()

	const {
		userinfo
	} = userStore
	const {
		list_cart,
		count_goods
	} = storeToRefs(cartStore)
	const numchange = (e) => {
		cartStore.updateCart(e)
	}
	const orderps = ref()
	const psdialog = ref()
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
		var order = {
			code: 'LLX' + timeformateCode(),
			count: count_goods.value,
			createBy: userinfo.nickname,
			deptId: userinfo.deptId,
			mdId: userinfo.mdId,
			deptName: userinfo.deptName,
			enterpriseId: userinfo.enterpriseId,
			ps: orderps.value,
			uid: userinfo.uid
		}
		const list_items = list_cart.value.map(item => ({
			goodsName: item.name,
			goodsCode: item.code,
			goodsSpec: item.spec,
			goodsId: item.id,
			orderCount: item.order_count,
			unit: item.unit_base,
			mdId: userinfo.mdId,
			enterpriseId: userinfo.enterpriseId
		}))
		order.list_items = list_items
		const {
			data
		} = await uni.$http.post("xcx/pick/saveOrUpdate", order)
		if (data.code == 200) {
			list_cart.value.length = 0
			cartStore.clearCartStorage()
			uni.navigateBack({
				delta: 2
			})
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