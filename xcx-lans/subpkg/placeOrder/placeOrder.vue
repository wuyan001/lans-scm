<template>
	<view class="container">
		<!-- 顶部title -->
		<view class="header">
			<view class="change">
				<view class="bt" @click="changeTab(1)" :class="{active:currtab == 1}">全部</view>
				<view class="bt" @click="changeTab(2)" :class="{active:currtab == 2}">收藏</view>
			</view>
			<view class="search" @click="gotoSearch">
				<!-- <image src="@/static/icon_search.png" style="width: 30px;height: 30px;"></image> -->
				<uni-icons type="search" color="#8a8a8a" size="25"></uni-icons>
			</view>
		</view>

		<!-- 顶部类别 -->
		<view class="cate_top">
			<scroll-view scroll-y="true" class="top-scroll-view">
				<van-tabs :ellipsis="false" :active="top_select" ref="tabref" color="#00f" @change="changtab">
					<van-tab v-for=" (item,i) in list_cate" :key="item.id" :title="item.name"></van-tab>
				</van-tabs>
			</scroll-view>
		</view>
		<view class="content" :style="{height: wh + 'px'}">
			<!-- 侧边类别 -->
			<scroll-view scroll-y="true" class="left-scroll-view">
				<block v-for=" (item,i) in list_cate_left" :key="item.id">
					<view :class="['left-scroll-view-item', i === left_select ? 'active' : '']" @click="changeleft(i)">
						<text class="catelist">{{item.name}}</text>
						<text v-if="item.jiaobiao > 0 " class="jiaobiao">{{item.jiaobiao}}</text>
					</view>
				</block>
			</scroll-view>
			<!-- 右边商品 -->
			<scroll-view scroll-y="true" class="cate_right" @scrolltolower="toBottom">
				<block v-for="(goods, i) in list_goods" :key="goods.id">
					<my-goods :goods="goods" :showSupplier="showSupplier" :showMultiUnit="true" :show-num="true"
						@num-change="numchange" :unit-change="unitchange"></my-goods>
				</block>
			</scroll-view>
		</view>
		<view class="bottom">
			<my-settle></my-settle>
		</view>
	</view>
</template>

<script setup>
	import {
		onLoad,
		onShow,
		onUnload,
		onReachBottom
	} from "@dcloudio/uni-app"
	import {
		nextTick,
		onMounted,
		ref
	} from "vue"
	import {
		useCartStore
	} from "@/stores/cart.js"

	import {
		useUserStore
	} from "@/stores/user.js"
	import {
		role_dkdhy,
		role_csz,
		role_pszx,

	} from '@/utils/commonutils';
	const wh = ref()
	const cartStore = useCartStore()
	const userinfo = useUserStore().userinfo
	const top_select = ref(0)
	const left_select = ref(0)
	const list_cate = ref([])
	const list_cate_left = ref([])
	const list_goods = ref([])
	const currtab = ref(1)

	const showSupplier = userinfo.list_roleTags.includes(role_csz)

	// console.log("xx:" + showSupplier);

	onLoad((options) => {
		const sysInfo = uni.getSystemInfoSync()
		wh.value = sysInfo.windowHeight - 136
		getCateList()
		// 监听 searchsupplier2 选择供应商后更新当前商品供应商信息
		uni.$on('updateGoodsSupplier', handleUpdateGoodsSupplier)
	})
	onUnload(() => {
		uni.$off('updateGoodsSupplier', handleUpdateGoodsSupplier)
	})
	const handleUpdateGoodsSupplier = (e) => {
		const goods = list_goods.value.find(item => item.id == e.goodsId)
		if (goods) {
			goods.supplierName = e.supplierName
			goods.supplierId = e.supplierId
			if (e.goodsPrice != null && e.goodsPrice !== '') {
				goods.price = e.goodsPrice
			}
		}
	}
	onShow(() => {
		updateUI()
	})

	const getCateList = async () => {
		const {
			data
		} = await uni.$http.get("mobile/placeorder/listCates_twolayer?enterpriseId=" + userinfo.enterpriseId)
		list_cate.value = data.data
		list_cate_left.value = data.data[0].list_sub
		searchGoods()
	}

	const getCateList_favourite = async () => {
		const {
			data
		} = await uni.$http.get("xcx/goodslist/getFavourite_Cates_twolayer?uid=" + userinfo.uid)
		list_cate.value = data.data
		list_cate_left.value = data.data[0].list_sub
		searchGoods()
	}




	const changtab = (e) => {
		if (!request_can.value) {
			request_can.value = true
			return
		}
		top_select.value = e.detail.index
		left_select.value = 0
		list_cate_left.value = list_cate.value[top_select.value].list_sub
		currPage.value = 1
		isAllData.value = false
		list_goods.value = []
		searchGoods()
	}
	const changeleft = (index) => {
		left_select.value = index
		currPage.value = 1
		isAllData.value = false
		list_goods.value = []
		searchGoods()

	}

	const currPage = ref(1)
	const pageSize = 14
	const loading = ref(false)
	const isAllData = ref(false)

	const toBottom = () => {
		//所有数据了就结束
		if (isAllData.value) {
			uni.$showMsg('数据已全部加载完!')
			return
		}
		//加载中就结束
		if (loading.value) return
		currPage.value++
		searchGoods()
	}
	const searchGoods = async () => {
		loading.value = true
		var top_select_cate = list_cate.value[top_select.value]
		var left_select_cate = list_cate_left.value[left_select.value]




		const queryobj = {}
		if (top_select_cate.id != null) {
			queryobj.cate1_id = top_select_cate.id
		}
		if (left_select_cate.id != null) {
			queryobj.cate2_id = left_select_cate.id
		}
		//增加门店id
		// queryobj.mdId = userinfo.mdId
		queryobj.uid = userinfo.uid
		queryobj.pageSize = pageSize
		queryobj.currPage = currPage.value
		queryobj.enterpriseId = userinfo.enterpriseId


		let url = ''
		if (currtab.value == 1) {
			url = 'mobile/placeorder/listGoodsByCate'
		} else if (currtab.value == 2) {
			url = 'xcx/goodslist/listGoodsByCate'
		}

		const {
			data
		} = await uni.$http.get(url, queryobj)

		data.data?.forEach(goods => {
			const cart_goods = cartStore.list_cart.find(item => item.id === goods.id)
			if (cart_goods != null) {
				goods.order_count = cart_goods.order_count
				goods.unit_base = cart_goods.unit_base
				goods.price = cart_goods.price
			}
			if (goods.price == null) {
				goods.price = "0"
			}
		})
		list_goods.value = [...list_goods.value, ...data.data]

		isAllData.value = data.data.length < pageSize

		//设置角标
		list_cate_left.value.forEach(leftCate => {
			//获取当前类别的商品
			var leftCart_goods = cartStore.list_cart.filter(item => item.goodsTypeId == leftCate.id)

			const jiaobiao = leftCart_goods.filter(item => parseFloat(item.order_count) > 0).length
			//选择左边类别应当是哪个类别
			leftCate.jiaobiao = jiaobiao
		})

		loading.value = false

	}
	const numchange = (e) => {
		//判断角标
		const jiaobiao = list_goods.value.filter(item => parseFloat(item.order_count) > 0).length
		//选择左边类别应当是哪个类别
		var index = list_cate_left.value.findIndex(leftcate => leftcate.id == e.goodsTypeId)
		if (index != -1) {
			list_cate_left.value[index].jiaobiao = jiaobiao
		}
		cartStore.updateCart(e)
	}
	const unitchange = (e) => {
		//1.判断数量是否是1--是的话就保存
		var orderCount = e.order_count
		if (orderCount > 0) {
			cartStore.updateCart(e)
		}


	}
	const updateUI = () => {
		const pre_result = list_goods.value
		if (cartStore.list_cart.length == 0) {
			pre_result.forEach(goods => {
				goods.order_count = 0
			})
			//将角标进行复位，都是0
			list_cate_left.value.forEach(item => item.jiaobiao = 0)
		} else {
			pre_result.forEach(goods => {
				const cart_goods = cartStore.list_cart.find(item => item.id === goods.id)
				if (cart_goods != null) {
					goods.order_count = cart_goods.order_count
				}
			})
		}
		list_goods.value = pre_result
	}

	//自动触发加载--tab函数
	const request_can = ref(true)
	const tabref = ref()
	const changeTab = (tabindex) => {
		//1.判断是否有改变
		let change = top_select.value != 0 //有改变,就会触发changetab
		if (change) {
			request_can.value = false
		}
		top_select.value = 0
		left_select.value = 0
		currtab.value = tabindex
		currPage.value = 1
		isAllData.value = false
		list_goods.value = []
		if (tabindex == 1) {
			getCateList()
		} else if (tabindex == 2) {
			getCateList_favourite()
		}
		setTimeout(() => {
			tabref.value.resize()
		}, 500)
	}

	const gotoSearch = () => {
		uni.navigateTo({
			url: '/subpkg/goodssearch/goodssearch'
		})
	}
</script>

<style lang="scss">
	.container {
		position: relative;
		height: 100vh;
		overflow: hidden;

		.header {
			display: flex;
			justify-content: center;
			align-items: center;
			height: 30px;
			padding: 6px 0px;

			.change {
				display: flex;
				align-items: center;

				.bt {
					width: 180rpx;
					font-size: 13px;
					line-height: 30px;
					text-align: center;
				}

				.bt:nth-child(1) {
					border-right: 1px gray solid;
				}


				.active {
					color: blue;

				}
			}

			.search {
				margin-left: 12px;
			}
		}

		.cate_top {
			width: 100%;

			.top-scroll-view {}

			// .van-ellipsis {
			// 	text-overflow: clip;
			// }
		}

		.content {

			width: 100%;
			display: flex;

			.left-scroll-view {
				width: 80px;
				padding-left: 4px;
				position: relative;



				.left-scroll-view-item {
					background-color: #eff0f1;
					font-size: 12px;
					height: 50px;
					padding-left: 6px;

					.catelist {
						display: inline-block;
						width: 100%;
						line-height: 50px;
						white-space: nowrap;
						text-overflow: ellipsis;
						overflow: hidden;

					}

					.jiaobiao {
						position: absolute;
						right: 4px;
						display: inline-block;
						width: 16px;
						height: 16px;
						margin-left: 4px;
						text-align: center;
						color: white;
						font-size: 12px;
						line-height: 16px;
						border-radius: 50%;
						background-color: red;
					}

					&.active {
						position: relative;
						background-color: #fffef8;

						// &::before {
						// 	content: ' ';
						// 	display: block;
						// 	width: 3px;
						// 	height: 30px;
						// 	background-color: #C00000;
						// 	position: absolute;
						// 	top: 50%;
						// 	left: 0;
						// 	transform: translateY(-50%);
						// }
					}
				}
			}

			.cate_right {
				flex: 1;
				background-color: white;
				height: 100%;
			}
		}

		.bottom {
			width: 100%;
			position: absolute;
			left: 0;
			bottom: 0;
		}
	}
</style>