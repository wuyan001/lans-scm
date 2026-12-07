<template>
	<view class="container">
		<view class="header-bg"></view>
		<view class="header">
			<uni-collapse>
				<uni-collapse-item title="盘点单详情">
					<view class="content">
						<view class="row">
							<text class="bt">供应商:</text>
							<text>{{pdOrder.tag ||'' }}</text>
						</view>
						<view class="row">
							<text class="bt">盘点进度:</text>
							<text>{{pdOrder.countPd}} / {{pdOrder.count}}</text>
						</view>
					</view>
				</uni-collapse-item>
			</uni-collapse>
		</view>
		<scroll-view scroll-y="true" :style="{maxHeight:scrollview_height+'px'}" class="contents">
			<view class="item" @click="showPdDialog(item)" v-for="(item,index) in pdOrder.list_items" :key="item.id">
				<uni-row style="display: block;">
					<uni-col :span="showDex && item.updateTime ? 8 : 16">
						<text style="font-size: 18px;">{{item.goodsName}}</text>
					</uni-col>
					<uni-col :span="8"  >
						<text v-if="showDex && item.updateTime">
							差异量:&emsp;
							<text :class="{pdwc:item.updateTime}">{{item.dex || ''}}</text>
							</text>
					</uni-col>
					<uni-col :span="8">
						<text  >
							盘点数量:&emsp;
							<text :class="{pdwc:item.updateTime}">{{item.countPd || ''}}</text>
							</text>
					</uni-col>
				</uni-row>
				<uni-row>
					<uni-col :span="16">
						<text style="font-size: 11px;">规格:&emsp;{{item.goodsSpec}}</text>
					</uni-col>
				<uni-col :span="8">
					<text style="font-size: 11px;">单&emsp;&emsp;位:&emsp;{{item.goodsUnit}}</text>
				</uni-col>
				</uni-row>
			</view>


		</scroll-view>

		<!-- 盘点数量输入对话框 -->
		<uni-popup ref="pdDialogRef" type="dialog">
			<uni-popup-dialog mode="input" :title="clickPdItem.goodsName || ''" :value="clickPdItem.countPd || ''"
				placeholder="请输入数量" @confirm="submitPdItem"></uni-popup-dialog>
		</uni-popup>
	</view>
</template>

<script setup>
	import {
		onLoad
	} from '@dcloudio/uni-app'
	import {
		ref
	} from 'vue'
	import {role_csz, role_pszx, timeformate} from '@/utils/commonutils.js'
	import {useUserStore} from "@/stores/user.js"
	const pdOrder = ref({})
	const scrollview_height = ref(300)
	const clickPdItem = ref({})
	const pdDialogRef = ref()
	const userinfo = useUserStore().userinfo
	const showDex = ref(false) //是否显示差异量---默认不显示
	onLoad((options) => {
		scrollview_height.value = uni.getSystemInfoSync().windowHeight - 100
		showDex.value = userinfo.list_roleTags.includes(role_csz) ||userinfo.list_roleTags.includes(role_pszx) 
		onSearch(options.pdId,options.pdUid)
	})

	const onSearch = async (pdId,pdUid) => {
		const {
			data
		} = await uni.$http.get("xcx/pd/findById", {
			pdId,
			pdUid
		})
		data.data.list_items.forEach(item =>{
			//计算差异量
			let dex = (item.countPd - item.countPre).toFixed(1)
			let sign = dex > 0 ? '+' : '-'; 
			item.dex = sign+Math.abs(dex)
		})
		pdOrder.value = data.data
	}
	const showPdDialog = (pdItem) => {
		clickPdItem.value = pdItem
		pdDialogRef.value.open()

	}
	const submitPdItem = (val) => {
		if (isNaN(parseFloat(val)) || parseFloat(val) < 0) {
		 return	uni.$showMsg('请重新输入')
		} else {
			clickPdItem.value.countPd = val
		}
		//进行提交
		uni.$http.post("xcx/pd/submitPdItem?uid="+userinfo.uid, clickPdItem.value).then(res => {
			if (res.data.code == 200) {
				// if (!clickPdItem.value.updateTime) {
					clickPdItem.value.updateTime = timeformate()
					pdOrder.value.countPd = (parseInt(pdOrder.value.countPd) + 1)
					//计算差异量
					let dex = (clickPdItem.value.countPd - clickPdItem.value.countPre).toFixed(1)
					let sign = dex > 0 ? '+' : '-'; 
					clickPdItem.value.dex = sign+Math.abs(dex)
				// }
				uni.$showMsg("数据更新成功")
			} else {
				clickPdItem.value.countPd = ''
				uni.$showMsg(res.data.msg)
			}
		}).catch(err => {
			clickPdItem.value.countPd = ''
			uni.$showMsg(err)
		})


	}
</script>

<style lang="scss">
	.container {
		display: flex;
		flex-direction: column;
		box-sizing: border-box;
		position: relative;
		background-color: #fff;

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

				.row {
					display: flex;

					.bt {
						width: 80px;
						flex-shrink: 0;
					}
				}
			}
		}


		.contents {
			margin-top: 20px;
			padding: 0px 12px;

			.item {
				font-size: 14px;
				padding: 4px 0px;
				border-bottom: 1px lightgray solid;

				&:active {
					background-color: lightgray;
				}
				
				.pdwc{
					color: #fbb957;
				}
			}
		}

	}
</style>