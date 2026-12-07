<template>
	<view class="container">
		<view class="header">
			<view>询价期间:&ensp;{{order.quoteStartTime}} 至 {{order.quoteEndTime}}</view>
			<view>报价失效:&ensp;{{order.loseTime}}</view>
			<view>报价属性:&ensp;{{order.allQuote ? '全部报价' : '部分报价'}}</view>
			<view style="display: flex;justify-content: space-between;align-items: center;">
				<text>数&ensp;&ensp;&ensp;&ensp;量:&ensp;{{order.count}}</text>
				<text class="btn_select_suppliers" @click="submit">提交</text>
				<text class="btn_select_suppliers" @click="openSupplierDialogs">供应商选择</text>
			</view>
		</view>
		<scroll-view class="table" :style="{height:scroll_height+'px'}" scroll-y="true">
			<view class="table-header">
				<uni-row>
					<uni-col :span="10">
						<label @click="checkAll">
							<checkbox style="transform:scale(0.7)" :checked="check_all" />商品名称
						</label>
					</uni-col>
					<uni-col :span="6">规格</uni-col>
					<uni-col :span="4">单位</uni-col>
					<uni-col :span="4">订单量</uni-col>
				</uni-row>
			</view>

			<checkbox-group @change="checkItems">
				<view v-for="item in order.list_items" :key="item.id" class="table-item">
					<uni-row>
						<uni-col :span="10">
							<label>
								<checkbox style="transform:scale(0.7)" :value="item.id" :checked="item.checked" />
								{{item.goodsName}}
							</label>
						</uni-col>
						<uni-col :span="6">
							<view style="height: 30px;">{{item.goodsSpec}}</view>
						</uni-col>
						<uni-col :span="4">{{item.goodsUnit}}</uni-col>
						<uni-col :span="4">{{item.orderCount}}</uni-col>
					</uni-row>
					<uni-row>
						<uni-col :offset="2" :span="22">
							<text @click="removeSupplier(item)">供应商:&ensp;{{item.supplierNames}}</text>
						</uni-col>
					</uni-row>
				</view>

			</checkbox-group>
		</scroll-view>
		<!-- 供应商选择 -->
		<uni-popup ref="popup_suppliers" background-color="#fff" :is-mask-click="true">
			<view class="popup-content">
				<view class="header">
					<text class="popbtn" @click="closeSupplierDialogs">取消</text>
					<label @click="checkAllSuppliers">
						全选
						<checkbox style="transform: scale(0.7);" :checked="check_supliers_all" /><text></text>
					</label>
					<text class="popbtn" @click="setSuppliersSure">确定</text>
				</view>
				<scroll-view scroll-y="true" style="height: 32vh;">
					<checkbox-group @change="changeCheckedSuppliers">
						<view class="item" v-for="(item,index) in list_suppliers" :key="index">
							<label>
								<checkbox :value="item.id" :checked="item.checked" style="transform: scale(0.7);" />
								<text>{{item.supplierName}}</text>
							</label>
						</view>
					</checkbox-group>
				</scroll-view>
			</view>
		</uni-popup>
	</view>
</template>

<script setup>
	import {
		onLoad
	} from "@dcloudio/uni-app"
	import {
		ref
	} from "vue";
	import {
		useUserStore
	} from "@/stores/user";
	const order = ref({})
	const check_all = ref(false) //用来记录的
	var check_ids = []
	const userInfo = useUserStore().userinfo
	const enterpriseId = userInfo.enterpriseId
	const uid = userInfo.uid
	const checkAll = () => {
		check_all.value = !check_all.value
		order.value.list_items.forEach(item => {
			item.checked = check_all.value
		})
		if (check_all.value) {
			check_ids = order.value.list_items.map(item => item.id + "")
		} else {
			check_ids = []
		}


	}
	const checkItems = (e) => {
		let values = e.detail.value;
		check_ids = values
		//应当设置为true
		order.value.list_items.forEach(item => {
			item.checked = values.includes(item.id + "")
		})
	}
	const scroll_height = ref(300)

	onLoad((options) => {
		let orderId = options.orderId
		scroll_height.value = uni.getSystemInfoSync().windowHeight - 110
		onSearch(orderId)
	})
	const onSearch = (orderId) => {
		//获取详单
		uni.$http.get("xcx/xy/findById_cg", {
			orderId,cgId:uid
		}).then(res => {
			if (res.data.code == 200) {
				order.value = res.data.data
				uni.setNavigationBarTitle({
					title: order.value.title
				})
			}
		});
		//获取供应商
		uni.$http.get("xcx/supplier/getZBSuppliers", {
			enterpriseId
		}).then(res => {
			if (res.data.code == 200) {
				list_suppliers.value = res.data.data
			}
		});


	}
	const list_suppliers = ref([])
	const popup_suppliers = ref()

	const openSupplierDialogs = () => {
		//先判断是否有选择的商品
		if (check_ids.length > 0) {
			popup_suppliers.value.open("bottom")
		} else {
			uni.$showMsg("请选择货品")
		}


	}
	const closeSupplierDialogs = () => {
		popup_suppliers.value.close()
	}

	var check_supplierIds = []
	const check_supliers_all = ref(false)
	const checkAllSuppliers = () => {
		check_supliers_all.value = !check_supliers_all.value
		list_suppliers.value.forEach(item => {
			item.checked = check_supliers_all.value
		})
		if (check_supliers_all.value) {
			check_supplierIds = list_suppliers.value.map(item => item.id + "")
		} else {
			check_supplierIds = []
		}
	}
	const changeCheckedSuppliers = (e) => {
		let values = e.detail.value;
		check_supplierIds = values
		list_suppliers.value.forEach(item => item.checked = values.includes(item.id + ""))


	}
	const removeSupplier = (item) => {
		uni.showModal({
			content: "确定重置此供应商吗",
			success: (res) => {
				if (res.confirm) {
					item.supplierNames = null
					item.supplierIds = null
				}
			}
		})
	}
	const setSuppliersSure = () => {
		if (check_supplierIds.length > 0) {
			//将货品选出来
			let list_orderItems = order.value.list_items.filter(item => check_ids.includes(item.id + ""))
			//将供应商选出来
			let list_checked_suppliers = list_suppliers.value.filter(item => check_supplierIds.includes(item.id + ""))

			let supplierNames_s = list_checked_suppliers.map(item => item.supplierName).join(",")
			let supplierIds_s = check_supplierIds.join(",")
			list_orderItems.forEach(item => {
				item.supplierIds = supplierIds_s
				item.supplierNames = supplierNames_s
				item.checked = false
			})

			// console.log(list_orderItems)
			// console.log(check_supplierIds)
			// console.log(check_ids)
			// console.log(supplierNames_s)

			//将选择好的清空,并关闭弹窗
			list_checked_suppliers.forEach(item => item.checked = false)
			check_ids = []
			check_supplierIds = []
			check_all.value = false
			check_supliers_all.value = false

			popup_suppliers.value.close()


		} else {
			uni.$showMsg("请选择供应商")
		}
	}
	const submit = () => {
		if (order.value.allQuote) { //全部报价---必须都有供应商
			let item_goods = order.value.list_items.find(item => item.supplierNames == null)
			if (item_goods) return uni.$showMsg(item_goods.goodsName + "未选择供应商")
		} else { //部分报价--有一个选了供应商就可以了
			let item_goods = order.value.list_items.find(item => item.supplierNames)
			if (item_goods == null) return uni.$showMsg("请给商品绑定供应商")
		}

		uni.showModal({
			content: "确认提交吗",
			success: (res) => {
				if (res.confirm) {
					uni.$http.post("xcx/xy/bindSuppliers", order.value).then(res => {
						if(res.data.code == 200){
							uni.$showMsg("已提交")
						}
					})
				}
			}
		})
	}
</script>

<style lang="scss">
	.container {
		font-size: 13px;

		.header {
			padding: 10px;
			background-color: white;
			margin: 4px 8px;
			border-radius: 8px;

			.btn_select_suppliers {
				padding: 4px 10px;
				background-color: aquamarine;
				border-radius: 4px;
				font-size: 12px;

				&:active {
					background-color: aqua;
				}
			}
		}

		.table {
			background-color: white;

			.table-header {
				border-bottom: 1px lightgray solid;
				font-size: 15px;
				color: black;
				font-weight: bold;
			}

			.table-item {
				border-bottom: 1px lightgray solid;
				padding: 2px 0px 8px;
			}
		}

		.popup-content {
			height: 40vh;
			padding: 0px 10px;

			.header {
				display: flex;
				justify-content: space-between;
				align-items: center;

				.popbtn {
					padding: 4px 12px;

					&:active {
						background-color: lightgray;
					}
				}
			}

			.item {
				padding: 4px 0px;
			}
		}

	}
</style>