<template>
	<view class="container">
		<!-- 搜索组件 -->
		<view class="search-box">
			<my-search @click="gotoSearch"></my-search>
		</view>
		<view class="content">
			<view class="item" v-for="(item,index) in list_suppliers" :key="index" @click="gotoDetail(item)">
				<uni-row>
					<uni-col :span="16">
						<view>
							<text>{{index+1}}.</text>
							<text style="margin-left: 3px;">{{item.supplierName}}</text>
						</view>
					</uni-col>
					<uni-col :span="8">
						<view class="right">
							<text>数量：{{item.relaGoodsCount}}</text>
							<text class="btn" @click.stop="gotoEdit(item)">编辑</text>
						</view>
					</uni-col>
				</uni-row>



			</view>
		</view>
		<view class="bottom">
			<view class="item"  @click="gotoGoods">
				<text>新增货品</text>
			</view>
			<view style="height: 20px; width: 1px; background-color: gray;"></view>
			<view class="item" @click="gotoEdit2">
				<text>新增供应商</text>
			</view>
		</view>
	</view>
</template>

<script setup>
	import {
		onShow
	} from "@dcloudio/uni-app"
	import {
		onMounted,
		ref
	} from 'vue';
	import {
		useUserStore
	} from "@/stores/user.js"
	const userinfo = useUserStore().userinfo
	const gotoSearch = () => {
		uni.navigateTo({
			url: '/subinfo/suppliersearch/suppliersearch'
		})
	}
	onShow(() => {
		loadSuppliers()
	})
	// onMounted(()=>{
	//  loadSuppliers()
	// })
	const list_suppliers = ref([])
	const loadSuppliers = async () => {
		const {
			data
		} = await uni.$http.get("xcx/info/supplier/listMdSuppliers", {
			mdId: userinfo.mdId
		})
		if (data.code == 200) {
			list_suppliers.value = data.data
		}
	}
	const gotoDetail = (supplier) => {
		uni.navigateTo({
			url: '/subinfo/suppliergoods/suppliergoods?supplierId=' + supplier.id + '&supplierName=' + supplier
				.supplierName
		})
	}

	const gotoEdit = (supplier) => {
		uni.navigateTo({
			url: '/subinfo/supplieredit/supplieredit?supplierId=' + supplier.id + '&supplierName=' + supplier
				.supplierName
		})
	}
	const gotoEdit2 = () => {
		uni.navigateTo({
			url: '/subinfo/supplieredit/supplieredit' 
		})
	}
	const gotoGoods = ()=>{
		uni.navigateTo({
			url: '/subinfo/addgoods/addgoods' 
		})
	}
</script>

<style lang="scss">
	.container {
		font-size: 13px;

		.search-box {
			position: sticky;
			top: 0;
			z-index: 999;
		}

		.content {
			margin-top: 12px;
			.item {
				// display: flex;
				// justify-content: space-between;
				padding: 4px 6px 4px;
				margin-bottom: 3px;

				&:active {
					background-color: antiquewhite;
				}
				.right{
					display: flex;
					justify-content: space-between;
					.btn{
						border: 1px lightgrey solid;
						font-size: 12px;
						background-color: #fbb957;
						padding: 2px 8px;
						  border-radius: 4px;
						  &:active{
						  	background-color: gainsboro;
						  }
					}
				}
			}
		}

		.bottom {
			display: flex;
			position: fixed;
			align-items: center;
			bottom: 0px;
			border-top: 1px gray solid;
			background-color: #4f6c7a;
			color: white;
			width: 100%;

			.item {
				flex: 1;
				text-align: center;
				padding: 6px 0px;

				&:active {
					background-color: white;
				}
			
			}
		}
	}
</style>