<template>
	<view class="container">
		<view class="header">
			<checkbox-group @change="checkAllF">
				<label>
					<checkbox :checked="checkAll" style="transform:scale(0.7)" /><text>全选</text>
				</label>
			</checkbox-group>
		</view>
		<scroll-view scroll-y="true" class="scrollview" :style="{height:scrollview_height+'px'}">
			<uni-collapse>
				<view class="item" v-for="(supplier,index) in list_data" :key="supplier.id">

					<uni-collapse-item class="coll-item" :show-arrow="false">
						<template v-slot:title>
							<view class="title">
								<view class="left" @click.stop="()=>{}">
									<checkbox-group
										@change=" e => changeCheckAllItem(e.detail.value.length > 0,supplier)">
										<checkbox :value="supplier.id" :checked="supplier.checked" style="transform:scale(0.7)"></checkbox>
									</checkbox-group>
								</view>
								<view class="right">
									<view>{{supplier.supplierName}}</view>
									<view class="subtitle">
										<text
											style=" font-size: 12px;margin-right: 10px;">盘点数量:&emsp;{{supplier.pdCount || 0 }} /
											{{supplier.list_invenItems.length}}</text>
										<view @click.stop="()=>{}">
											<picker @change="e => selectPdUser(e,supplier)"
												:range="list_md_user_nickNames">
												<view style="font-size: 12px;">盘点人:&emsp;<text style="color: #fbb957;">{{supplier.pdr || '请选择'}}</text>
												</view>
											</picker>
										</view>

									</view>
								</view>
							</view>

						</template>
						<view class="content" v-for="(invenItem,i) in supplier.list_invenItems" :key="invenItem.id">
							<label>
								<uni-row>
									<uni-col :span="8">{{invenItem.goodsName}}</uni-col>
									<uni-col :span="6">规格:&emsp;{{invenItem.goodsSpec}}</uni-col>
									<uni-col :span="5">单位:&emsp;{{invenItem.goodsUnit}}</uni-col>
								     <uni-col  :span="3">
										 <checkbox-group @change="e => changeCheckItem(e,supplier,invenItem)">
										 	<checkbox  style="transform:scale(0.7)" :value="invenItem.id"
										 		:checked="invenItem.checked"></checkbox>
										 </checkbox-group>
									 </uni-col>
								</uni-row>
							</label>
						</view>
					</uni-collapse-item>
				</view>

			</uni-collapse>
		</scroll-view>

		<view class="bottom">
			<button  style="background-color: #4f6c7a; color: white;margin: 4px;"   type="default"  @click="submit">提交</button>
		</view>


	</view>
</template>

<script setup>
	import {
		ref,
		onMounted
	} from "vue"
	import {onLoad} from "@dcloudio/uni-app"
	import {
		useUserStore
	} from "@/stores/user";
	const userinfo = useUserStore().userinfo
	const list_data = ref([])
	const list_md_user = ref([])
	const list_md_user_nickNames = ref(['请选择'])
	const scrollview_height = ref(300)
	let inventoryId = -1
	onLoad((options)=>{
		inventoryId = options.inventoryId || -1
		
		const systemInfo = uni.getSystemInfoSync()
		scrollview_height.value = systemInfo.windowHeight - 100
		onSearch()
		listMdAccounts()
	})
	// onMounted(() => {
	// 	const systemInfo = uni.getSystemInfoSync()
	// 	scrollview_height.value = systemInfo.windowHeight - 100
	// 	onSearch()
	// 	listMdAccounts()
	// })
	const onSearch = async () => {
		const {
			data
		} = await uni.$http.get("xcx/pd/listMdGoods", {
			mdId: userinfo.mdId,
			inventoryId
		})
		list_data.value = data.data
	}
	const listMdAccounts = async () => {
		const {
			data
		} = await uni.$http.get("xcx/pd/listMdAccounts", {
			mdId: userinfo.mdId,
			inventoryId
		})
		list_md_user.value = data.data
		list_md_user_nickNames.value = data.data.map(user => user.nickname)

	}
	//key:supplierId,value为数组(invenItemId)
	// const map_supplierId_invenItemIds = new Map()
	const changeCheckItem = (e, supplier, inventoryItem) => {
		let checked = e.detail.value.length > 0   
		//1,修改结果集中的数据
		// let list_supplier_invenItemIds = map_supplierId_invenItemIds.get(supplier.id) || []
		// if (checked) { //选中
		// 	list_supplier_invenItemIds.push(supplier.id)
		// 	map_supplierId_invenItemIds.set(supplier.id, list_supplier_invenItemIds)
		// } else { //删除
		// 	list_supplier_invenItemIds = map_supplierId_invenItemIds.get(supplier.id)
		// 	let index = list_supplier_invenItemIds.indexOf(supplier.id)
		// 	list_supplier_invenItemIds.splice(index, 1)
		// }
		//2.修改数据
		inventoryItem.checked = checked
		//3.校验当前供应商下商品,是否都选中
		let supplier_checked = supplier.list_invenItems.every(item => item.checked)
		supplier.checked = supplier_checked

		//4.设置当前供应商盘点数量
		supplier.pdCount = supplier.list_invenItems.filter(item => item.checked).length

		//6.检查顶部全选是否满足条件
		checkAll.value = list_data.value.every(supplier =>supplier.checked)

	}
	const changeCheckAllItem = (checked, supplier) => {
		// let checked = e.detail.value.length > 0
		//1.修改供应商的状态
		supplier.checked = checked
		//2.修改详单中checkbox状态
		supplier.list_invenItems.forEach(invenItem => {
			invenItem.checked = checked
		})
		//3.先都删除掉
		// map_supplierId_invenItemIds.delete(supplier.id)
		// //4.如果是选中,那么再一次性添加
		// if (checked) {
		// 	let list_invenItemIds = supplier.list_invenItems.map(invenItem => invenItem.id)
		// 	map_supplierId_invenItemIds.set(supplier.id, list_invenItemIds)
		// }

		//5.设置当前供应商盘点数量
		supplier.pdCount = checked ? supplier.list_invenItems.length : 0


		//6.检查顶部全选是否满足条件
		checkAll.value = list_data.value.every(supplier =>supplier.checked)

	}


	const selectPdUser = (e, supplier) => {
		let pdr_index = e.detail.value
		let user_pd = list_md_user.value[pdr_index]
		supplier.pdr = user_pd.nickname
		let pdUid = user_pd.id
		supplier.pdUid = pdUid
		
		supplier.list_invenItems.forEach(item => {
			item.pdUid = pdUid
			item.pdUname =  user_pd.nickname
		})
		
		
		
		
	}
	const checkAll = ref(false)
	const checkAllF = (e) => {
		let checked = e.detail.value.length > 0
		checkAll.value = checked
		list_data.value.forEach(supplier => {
			changeCheckAllItem(checked, supplier)
		})
	}
	const submit = () => {
		// //1.校验是否满足提交的提交
		// if (map_supplierId_invenItemIds.size == 0) return uni.$showMsg("请选择盘点商品")
		// //2.判断供应商上,是否选择了盘点人
		// for (let [supplierId, list_invenItemIds] of map_supplierId_invenItemIds) {
		// 	let supplier = list_data.value.find(supplier => supplier.id == supplierId)
		// 	if (!supplier.pdrId) return uni.$showMsg(supplier.supplierName + "未选择盘点人")
		// }
		//3.依据盘点人----构建数据
		
		let list_inventoryItems = []
		list_data.value.forEach(supplier =>{
			let list_supplier_inventory_checked = supplier.list_invenItems.filter(inventoryItem => inventoryItem.checked && inventoryItem.pdUid)
			list_inventoryItems = [...list_inventoryItems,...list_supplier_inventory_checked]
		})
		
		if(list_inventoryItems.length == 0 ){
			return uni.$showMsg("请选择商品或盘点人!")
		}
		
		// //进行提交
		uni.$http.post("xcx/pd/submitPds?uid="+userinfo.uid, list_inventoryItems).then(res => {
			if (res.data.code == 200) {
				uni.$showMsg("提交成功")
				uni.navigateBack()
			}
		}).catch(err => {
			uni.$showMsg(err.msg)
		})
		
		
		
		
		// const map_pdrId_items = new Map() //key为盘点人id,value为数组(invenItem)
		// list_data.value.forEach(supplier => {
		// 	if (supplier.pdrId) {
		// 		//获取当前供应商下已选择的盘点商品
		// 		let list_invenitems_checked = supplier.list_invenItems.filter(invenItem => invenItem.checked)
		// 		if (map_pdrId_items.has(supplier.pdrId)) {
		// 			list_invenitems_checked = [...map_pdrId_items.get(supplier.pdrId), ...
		// 				list_invenitems_checked
		// 			]
		// 		}
		// 		map_pdrId_items.set(supplier.pdrId, list_invenitems_checked)

		// 	}
		// })
		// //构建盘点单
		// const list_pd = []
		// map_pdrId_items.forEach((list_invenItems, pdrId) => {
		// 	let tag = list_data.value.filter(supplier => supplier.pdrId == pdrId).map(supplier => supplier
		// 		.supplierName).join(",")
		// 	const pdOrder = {
		// 		createBy: userinfo.nickname,
		// 		count: list_invenItems.length,
		// 		pdUid: pdrId,
		// 		tag: tag,
		// 		mdId: userinfo.mdId
		// 	}
		// 	list_pd.push(pdOrder)
		// 	//盘点详单
		// 	const list_pd_item = []
		// 	list_invenItems.forEach(invenItem => {
		// 		const pdItem = {
		// 			invenItemId: invenItem.id,
		// 			countPre: invenItem.count,
		// 			goodsId: invenItem.goodsId,
		// 			lastPrice: invenItem.lastPrice,
		// 			mdId: invenItem.mdId,
		// 			goodsName:invenItem.goodsName,
		// 			goodsSpec:invenItem.goodsSpec,
		// 			goodsUnit:invenItem.goodsUnit
		// 		}
		// 		list_pd_item.push(pdItem)
		// 	})
		// 	pdOrder.list_items = list_pd_item
		// })
		// //进行提交
		// uni.$http.post("xcx/pd/submitPds", list_pd).then(res => {
		// 	if (res.data.code == 200) {
		// 		uni.$showMsg("提交成功")
		// 		uni.navigateBack()
		// 	}
		// }).catch(err => {
		// 	uni.$showMsg(err.msg)
		// })

	}
</script>

<style lang="less">
	.container {
		padding: 4px;
		height: 100vh;
		position: relative;

		.header {
			padding: 12px;
		}

		.scrollview {
			.item {
				display: flex;
				align-items: center;
				.coll-item {
					width: 100%;

					.title {
						display: flex;
						align-items: center;

						.left {}

						.right {
							width: 100%;
								margin-right: 20px;
							.subtitle {
								width: 100%;
								padding: 4px;
								display: flex;
								justify-content: space-between;
							}
						}
					}

					.content {
						padding: 4px 0px 4px 40px;
					}
				}
			}
		}

		.bottom {
			width: 100%;
			position: fixed;
			bottom: 0px;
			left: 0px;
		}
	}
</style>