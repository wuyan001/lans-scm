<template>
	<view class="contianer">
		<tk-view2canvas ref="tkCanvas" :canvas-width="canvasWidth" :canvas-height="canvasHeight">
		</tk-view2canvas>
		<view class="content">
			<view class="container-hz" v-if="active_tab == 0">
				<uni-table ref="table_hz" stripe emptyText="暂无更多数据">
					<uni-tr>
						<uni-th width="100" align="left">
							<text class="queryInfo" data-word="食材名称" data-size="32" data-color="#000"
								data-type="text">食材名称</text>
						</uni-th>
						<uni-th width="75" align="center">
							<text class="queryInfo" data-word="单位" data-size="32" data-color="#000"
								data-type="text">单位</text>
						</uni-th>
						<uni-th width="75" align="center">
							<text class="queryInfo" data-word="数量" data-size="32" data-color="#000"
								data-type="text">数量</text>
						</uni-th>
					</uni-tr>
					<uni-tr v-for="(item, index) in list_data_hz" :key="index">
						<uni-td>
							<text class="queryInfo" :data-word="item.goodsName" data-size="32" data-color="#000"
								data-type="text">{{ item.goodsName }}</text>
						</uni-td>
						<uni-td align="center">
							<text class="queryInfo" :data-word="item.unit" data-size="32" data-color="#000"
								data-type="text">{{ item.unit }}</text>
						</uni-td>
						<uni-td align="center">
							<text class="queryInfo" :data-word="item.orderCount" data-size="32" data-color="#000"
								data-type="text">{{ item.orderCount }}</text>
						</uni-td>
					</uni-tr>
				</uni-table>
			</view>
			<view class="container-fenjian" v-else>
				<!-- <view  class="title-supplier">{{supplierName}}-{{plainTime}}</view> -->
				<view class="title-supplier">
					<view>
						<text class="queryInfo" data-type="text" data-color="#000" data-size="18"
							data-word="供方名称: ">供方名称:&ensp; </text>
						<text class="queryInfo" data-type="text" data-color="#000" data-size="18"
							:data-word="supplierName">{{supplierName}}</text>
					</view>
					<view>
						<text class="queryInfo" data-type="text" data-color="#000" data-size="18"
							data-word="到货时间: ">到货时间:&ensp; </text>
						<text class="queryInfo" data-type="text" data-color="#000" data-size="18"
							:data-word="plainTime">{{plainTime}}</text>
					</view>
				</view>
				<view class="item" v-for="(item,i) in list_data_fj" :key="i">
					<view class="title-container">
						<view class="title">
							<view>
								<text class="queryInfo" style="color: #e85827;" data-type="text" data-color="#e85827"
									data-size="18" data-word="订货单位: ">订货单位:&ensp; </text>
								<text style="color: #e85827;" class="queryInfo" :data-word="item.mdName" data-size="18"
									data-color="#e85827" data-type="text">{{item.mdName}}</text>
							</view>
							<view>
								<text class="queryInfo" data-word="合计金额:" data-size="18" data-color="#000"
									data-type="text">合计金额:&ensp; </text>
								<text style="color: #e85827;" class="queryInfo" :data-word="item.sum" data-size="18"
									data-color="#000" data-type="text">{{item.sum}}</text>
							</view>
						</view>
						<view class="count">
							<text class="queryInfo" data-word="合计品种:" data-size="18" data-color="#000"
								data-type="text">合计品种:&ensp; </text>
							<text class="queryInfo" :data-word="item.count_orderitem" data-size="18" data-color="#000"
								data-type="text">{{item.count_orderitem}}</text>
						</view>
					</view>

					<view class="bg">
						<uni-table ref="table_fj" stripe emptyText="暂无更多数据">
							<uni-tr>
								<uni-th width="100" align="left">
									<text class="queryInfo" data-word="食材名称" data-size="32" data-color="#000"
										data-type="text">食材名称</text>
								</uni-th>
								<uni-th width="75" align="center">
									<text class="queryInfo" data-word="单位" data-size="32" data-color="#000"
										data-type="text">单位</text>
								</uni-th>
								<uni-th width="75" align="center">
									<text class="queryInfo" data-word="数量" data-size="32" data-color="#000"
										data-type="text">数量</text>
								</uni-th>
							</uni-tr>
							<uni-tr v-for="(item2, index) in item.list_orderitems" :key="index">
								<uni-td>
									<text class="queryInfo" :data-word="item2.goodsName" data-size="32"
										data-color="#000" data-type="text">{{ item2.goodsName }}</text>
								</uni-td>
								<uni-td align="center">
									<text class="queryInfo" :data-word="item2.unit" data-size="32" data-color="#000"
										data-type="text">{{ item2.unit }}</text>
								</uni-td>
								<uni-td align="center">
									<text class="queryInfo" :data-word="item2.orderCount" data-size="32"
										data-color="#000" data-type="text">{{ item2.orderCount }}</text>
								</uni-td>
							</uni-tr>
						</uni-table>
					</view>

				</view>
			</view>

		</view>

		<view class="container-bottom">

			<view class="left" @click="changeTab(0)" :class="{'active':active_tab == 0 }">门店合计订单</view>
			<view class="middle" @click="toCanvas">分享</view>
			<view class="right" @click="changeTab(1)" :class="{'active':active_tab == 1 }">门店订单</view>
		</view>

	</view>
</template>

<script setup>
	import {
		onLoad
	} from '@dcloudio/uni-app'
	import {
		nextTick,
		ref
	} from 'vue'
	import {
		useUserStore
	} from '@/stores/user';
	import {
		role_cgy
	} from '@/utils/commonutils';
	const userinfo = useUserStore().userinfo
	const list_roleTags = userinfo.list_roleTags
	const list_data_hz = ref([])
	const list_data_fj = ref([])
	const active_tab = ref(0)
	const table_hz = ref()
	const table_fj = ref()
	var supplierId2 = -1
	var state = '3' //3：供应商要获取; 1：采购获取--已关单的 ; 2：采购获取--未关单的;
	var plainTime = ''
	var supplierName = ''
	var exterpurchase = false
	var handler = false
	var dailyXj = false

	const tkCanvas = ref()
	const canvasWidth = ref(1200); //就按这个了
	const canvasHeight = ref(2400); //ui更新后,动态修改

	onLoad((options) => {
		supplierId2 = options.supplierId2
		plainTime = options.plainTime
		state = options.state
		supplierName = options.supplierName
		exterpurchase = options.exterpurchase
		handler = options.handler
		dailyXj = options.dailyXj
		uni.setNavigationBarTitle({
			title: options.plainTime
		})
		uni.getSystemInfo({
			success: function(res) {
				canvasWidth.value = res.windowWidth * 3
			}
		});
		search_hz()
	})
	const search_hz = async () => {
		const {
			data
		} = await uni.$http.get('xcx/supplier/getDateItemsBySupplierIdAndPlaintimePs', {
			supplierId2,
			plainTime: plainTime,
			exterpurchase,
			handler,
			dailyXj,
			uid: userinfo.uid,
		})
		list_data_hz.value = data.data
		//获取高度
		nextTick(() => {
			uni.createSelectorQuery().select('.container-hz').boundingClientRect(data => {
				// console.log(data)
				canvasHeight.value = data.height * 3
			}).exec()
		})

	}
	const changeTab = (index) => {
		active_tab.value = index;
		if (index == 0) { //汇总
			search_hz()
		} else {
			search_fj()
		}
	}
	const search_fj = async () => {
		const {
			data
		} = await uni.$http.get('xcx/supplier/getMdItemsBySupplierIdAndPlaintimePs', {
			supplierId2,
			plainTime: plainTime,
			exterpurchase,
			handler,
			dailyXj,
			uid: userinfo.uid,
		})
		list_data_fj.value = data.data

		//获取高度
		nextTick(() => {
			uni.createSelectorQuery().select('.container-fenjian').boundingClientRect(data => {
				canvasHeight.value = data.height * 4
			}).exec()
		})

	}







	const toCanvas = () => {
		//iOS,画布最大高度是4096
		if (canvasHeight.value >= 4096) {
			//判断是否是iOS
			const systemInfo = uni.getSystemInfoSync()
			if (systemInfo.platform === 'ios') {
				return uni.$showMsg("由于IOS系统4096限制,请先在电脑端或者安卓端导出")
			}
		}
		//设置回到顶部
		// uni.pageScrollTo({
		//   scrollTop: 0,
		//   duration: 300,
		//   success:() => {
		//   	 console.log('success')
		//   },
		//   fail:(error)=>{
		// 	  console.log(error)
		//   },
		//   complete:()=>{
		// 	   console.log('complete')
		//   }
		// })



		const arrayInfo = []
		// 1.先查询要绘制的view,image,text相关属性数据
		uni.createSelectorQuery().selectAll('.queryInfo').boundingClientRect().exec((res) => {
			// console.log('获取到信息：', res[0])
			let resArray = res[0]
			for (let i = 0; i < resArray.length; i++) {
				//1.判断查询到的组件类别,如果是view类，就按照view对应的格式将创建的对象添加到数组中
				if (resArray[i].dataset.type == 'view') {
					// console.log('view')
					let bgColor = resArray[i].dataset.bgcolor
					let width = resArray[i].width
					let height = resArray[i].height
					let posX = resArray[i].left
					let posY = resArray[i].top
					arrayInfo.push({
						type: 'view',
						width: width,
						height: height,
						bgColor: bgColor,
						posX: posX,
						posY: posY
					})
				} //2.判断查询到的组件类别,如果是image类，就按照image对应的格式将创建的对象添加到数组中
				else if (resArray[i].dataset.type == 'image') {
					// console.log('image')
					let type = 'image'
					let src = resArray[i].dataset.src
					let posX = resArray[i].left
					let posY = resArray[i].top
					let width = resArray[i].width
					let height = resArray[i].height
					arrayInfo.push({
						type: 'image',
						src: src,
						width: width,
						height: height,
						posX: posX,
						posY: posY
					})
				} //3.判断查询到的组件类别,如果是text类，就按照text对应的格式将创建的对象添加到数组中
				else if (resArray[i].dataset.type == 'text') {
					// console.log('text')
					let type = 'text'
					let color = resArray[i].dataset.color
					let word = resArray[i].dataset.word
					let size = resArray[i].dataset.size
					let posX = resArray[i].left
					let posY = resArray[i].top
					arrayInfo.push({
						type: 'text',
						color: color,
						word: word,
						size: size,
						posX: posX,
						posY: posY
					})
				}
			}
			tkCanvas.value.drawCanvas(arrayInfo)
		})
	}
</script>

<style lang="scss">
	.contianer {
		height: 100vh;
		display: flex;
		flex-direction: column;
		position: relative;

		.content {
			flex: 1;
			overflow-y: auto;
			margin-bottom: 45px;

			.container-hz {
				padding: 0px 4px;
				// background-color: white;
				box-sizing: border-box;

				.uni-table {
					min-width: none;
				}

				.uni-table-tr {
					width: 300px;

					.uni-table-td {
						border-bottom: none;
					}
				}

				// .uni-table-tr:nth-child(1) {
				// 	background-image: linear-gradient(to right, rgb(143, 241, 237), rgb(84, 114, 238));

				// 	.table--border {
				// 		border-right: 1px transparent solid;
				// 		color: white;
				// 	}

				// }

				// .uni-table-tr:not(:first-child) {
				// 	.table--border {
				// 		border-right: 0.5px #9cf2ef solid;
				// 	}

				// 	.uni-table-td {
				// 		border-bottom: 0.5px #9cf2ef solid;
				// 	}
				// }

			}

			.container-fenjian {
				box-sizing: border-box;
				padding-top: 8px;
				background-color: white;

				.title-supplier {
					margin-left: 16px;
					color: black;
					font-size: 13px;
				}

				.item {
					padding: 0px 4px;

					.title-container {
						font-size: 15px;
						padding: 0px 12px;
						// height: 40px;

						.title {
							display: flex;
							font-size: 13px;
							padding-right: 12px;
							line-height: 20px;
							justify-content: space-between;
							// background-image: linear-gradient(to right, rgb(143, 241, 237), rgb(84, 114, 238));


						}

						.count {
							padding-bottom: 8px;
							font-size: 13px;
							border-bottom: 1px lightgray solid;
						}
					}

					.uni-table {
						min-width: none;
					}

					.uni-table-tr {
						width: 300px;

						.uni-table-td {
							border-bottom: none;
						}
					}

					// .uni-table-tr:nth-child(1) {
					// 	background-image: linear-gradient(to right, rgb(143, 241, 237), rgb(84, 114, 238));

					// 	.table--border {
					// 		border-right: 1px transparent solid;
					// 		color: white;
					// 	}

					// }
					.uni-table-td {
						border-bottom: none;
					}

					.uni-table-th {
						border-bottom: none;
					}

					.uni-table-tr:not(:first-child) {
						// .table--border {
						// 	border-right: 0.5px #9cf2ef solid;
						// }


					}



				}
			}

		}
	.container-bottom {
			width: 100%;
			position: absolute;
			bottom: 0;
			// left: 50%;
			// transform: translateX(-50%);
			display: flex;
			height: 38px;
			line-height: 38px;
			overflow: hidden;
			font-size: 14px;
			text-align: center;
			background-color: #4f6c7a;
			border: 1px darkgray solid;
			align-items: center;
			color:white;
			// border-radius: 22px;
			z-index: 100;

			.left {
				flex: 1;
				border-right: 1px darkgray solid;
			}

			.middle {
				flex: 1;
				font-size: 14px;
				border-right: 1px darkgray solid;
			}

			.right {
				flex: 1;
			}

			.active {
				color: #fbb957;
				// background-image: linear-gradient(to right, rgb(143, 241, 237), rgb(84, 114, 238));
				// background-color: #4f6c7a;


			}
		}
		// .container-bottom {
		// 	width: 80%;
		// 	position: absolute;
		// 	bottom: 0;
		// 	// left: 50%;
		// 	// transform: translateX(-50%);
		// 	display: flex;
		// 	height: 44px;
		// 	line-height: 44px;
		// 	overflow: hidden;
		// 	text-align: center;
		// 	background-color: #4f6c7a;
		// 	border: 1px darkgray solid;
		// 	align-items: center;
		// 	// border-radius: 22px;

		// 	.left {
		// 		flex: 1;
		// 	}

		// 	.right {
		// 		flex: 1;
		// 	}

		// 	.active {
		// 		color: white;
		// 		background-image: linear-gradient(to right, rgb(143, 241, 237), rgb(84, 114, 238));
		// 	}
		// }
	}
</style>