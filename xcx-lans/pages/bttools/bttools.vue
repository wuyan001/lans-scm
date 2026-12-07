<template>
	<view class="container">
		<view class="yibiao">
			<view class="bd" v-if="bding">
				<view class="log_item" v-for="(item,i) in list_bdlogs" :key="i">
					{{item}}
				</view>

			</view>
			<view class="normal" v-else>
				<view class="weight">{{weightData}}</view>
				<view class="indicator_container">
					<view class="indicators">
						<uni-icons customPrefix="lans" type="icon-dantupailie" size="12" :color="color1"></uni-icons>
						<uni-icons customPrefix="lans" type="icon-dantupailie" size="12" :color="color2"></uni-icons>
						<uni-icons customPrefix="lans" type="icon-dantupailie" size="12" :color="color3"></uni-icons>
					</view>
				</view>
			</view>
		</view>


		<view class="header">
			<view class="tip">
				设备蓝牙信息
			</view>
			<view class="header_detail">
				<view class="header_connected" @click="searchble" v-if="isConnect">
					<view class="left">
						<text class="title">名称:</text>
						<text>{{bledevice.name}}</text>
					</view>
					<view class="right">
						<text class="title">RSSI:</text>
						<text>{{rssi}}</text>
					</view>
				</view>
				<view class="header_normal" @click="searchble" v-else>
					<view>点击连接蓝牙</view>
				</view>
			</view>

		</view>

		<view class="device_infos">
			<view class="tip">
				设备生产信息
			</view>
			<view class="info_detail">
				<view class="line">
					<text>产品名称:&emsp;</text>
					<text class="text_value">{{saleitem.name}}</text>
				</view>
				<view class="line">
					<text>规&emsp;&emsp;格:&emsp;</text>
					<text class="text_value">{{saleitem.spec}}</text>


				</view>
				<view class="line">
					<text>型&emsp;&emsp;号:&emsp;</text>
					<text class="text_value">{{saleitem.model}}</text>
				</view>
				<view class="line">
					<text>出库日期:&emsp;</text>
					<text class="text_value">{{saleitem.time}}</text>

				</view>
				<view class="line">
					<text>维保信息:&emsp;</text>
					<text class="text_value">{{saleitem.bx_info}}</text>
				</view>
			</view>
		</view>
		<view class="grid">
			<view class="tip">
				功能键
			</view>
			<view class="grid_container">

				<view class="left">
					<text class="gn_item" @click="sendOrder(orders.order_zero)">
						置零
					</text>
					<text class="gn_item" @click="sendOrder(orders.order_peel)">
						去皮
					</text>
					<text class="gn_item" @click="sendOrder(orders.order_clearpeel)">
						清皮
					</text>
					<text class="gn_item" >
						查询
					</text>
				</view>
				<view class="right">
					<text class="gn_item" @click="startbd">
						标定
					</text>
					<text class="gn_item" @click="inputfama">
						砝码输入
					</text>
				</view>
				<!-- <view class="line1">
					<text class="gn_item" @click="sendOrder(orders.order_zero)">
						置零
					</text>
					<text class="gn_item" @click="sendOrder(orders.order_peel)">
						去皮
					</text>
					<text class="gn_item" @click="sendOrder(orders.order_clearpeel)">
						清皮
					</text>
				</view>
				<view class="line2">
					<text class="gn_item" @click="startbd">
						标定
					</text>
					<text class="gn_item" @click="inputfama">
						砝码输入
					</text>
				</view> -->
			</view>

		</view>
		<ble-pop v-model="visible" @onweightRssi="onweightRssi" @onweightData="onweightData" :isbd="bding"
			@onweightAttrs="onweightAttrs"></ble-pop>
		<lans-dialog title="砝码值" v-model:visible="bd_dialog" :click_coutline="false">
			<view class="dialog_container">
				<input class="input_number" type="digit" v-model="fama_zhi" placeholder="请输入砝码值">
				<view class="bt_groups">
					<view class="cus_bt" @click="bd_dialog = false">取消</view>
					<view class="cus_bt" @click="fama_sure">确认</view>
				</view>
			</view>
		</lans-dialog>
	</view>
</template>

<script setup>
	import {
		ref,
		reactive,
		onMounted
	} from "vue"
	import lanshelper from '@/utils/LansHelper.js'
	import * as orders from '@/utils/device_orders.js'
	import deviceParameters from '@/utils/DeviceParameters.js'
	const visible = ref(false)
	const bd_dialog = ref(false)
	const searchble = () => {
		visible.value = true
	}
	const isConnect = ref(false)

	const rssi = ref(-1)
	const isStable = ref(false)
	const weightData = ref('0.00')
	var bledevice = reactive({
		deviceId: '',
		name: '',
	})
	var color_1 = 'white'
	var color_2 = 'lightgray'
	var color1 = ref(color_2)
	var color2 = ref(color_2)
	var color3 = ref(color_2)
	var list_bdlogs = ref(['1.零点确认中....'])
	var bding = ref(false)
	const onweightRssi = (rssi_) => {
		rssi.value = rssi_
	}
	const onweightData = (weightData_, isStable_, isZero_, isPeel_) => {
		if (!bding.value) {
			isStable.value = isStable_
			weightData.value = weightData_
			color1.value = isStable_ ? color_1 : color_2
			color2.value = isZero_ ? color_1 : color_2
			color3.value = isPeel_ ? color_1 : color_2
		} else { //标定中,检测标定数据
			syncBdData(weightData_)

		}

	}
	const onweightAttrs = (connect_ble) => {
		if (connect_ble == null) { //连接断开了
			bledevice.name = '断开连接了'
			bledevice.deviceId = null
			isConnect.value = false
		} else {
			bledevice = connect_ble
			isConnect.value = true
		}
	}
	//开始标定
	const startbd = () => {
		uni.showModal({
			content: '确认开始标定吗',
			success: (res) => {
				if (res.confirm) {
					//再次判断设备是否连接
					if (bledevice.deviceId) {
						resetBdBean()
						sendOrder(orders.order_bd_start)
						bding.value = true
					} else {
						uni.showToast({
							title: '请先连接设备',
							icon: "error"
						})
					}

				}
			}


		})

	}
	const sendOrder = (order) => {
		if (bledevice.deviceId) {
			lanshelper.senddata(bledevice.deviceId, order)
		} else {
			uni.showToast({
				title: '请先连接设备',
				icon: "error"
			})
		}
	}

	const bdBean = {
		weightmax: '',
		weight_coe: '',
		weight_coe_new: '',
		weightrev: '',
		weightdec: '',
		dw: '',
		dot: '',
		zero: '',
		radc_delta: '',
		create_time: '',
		ble_code: '',
		address_info: '',
		customerinfo: '',
		version: '',
		bdzhi: '',
		froms: 'xcx',

	}
	const resetBdBean = () => {
		Object.keys(bdBean).forEach(key => {
			if (key != 'froms') {
				bdBean[key] = ''
			}
		})
	}
	var dot_num = "2"
	const syncBdData = (data) => {
		switch (true) {
			case data.startsWith('ZEROFAIL'):
				list_bdlogs.value.push('错误: 当前称台,不是零点,请拿走东西,重新标定')
				break
			case data.startsWith('w_MAX'):
				list_bdlogs.value.push('2.接收原始数据')
				bdBean.weightmax = data
				break
			case data.startsWith('W_COE='):
				bdBean.weight_coe = data
				break
			case data.startsWith('weightCOE_NEW'):
				bdBean.weight_coe_new = data
				break
			case data.startsWith('W_REV'):
				bdBean.weightrev = data
				break
			case data.startsWith('W_Dec'):
				bdBean.weightdec = data
				break
			case data.startsWith('DW'):
				bdBean.dw = data
				break
			case data.startsWith('Dot'):
				dot_num = data.split("=")[1]
				bdBean.dot = data
				break
			case data.startsWith('Zero'):
				bdBean.zero = data
				list_bdlogs.value.push('3.请放砝码,然后输入砝码值')
				break
			case data.startsWith('Light_balance'):
				list_bdlogs.value.push('输入砝码值太小,请重新输入')
				break
			case data.startsWith('Light_weight'):
				list_bdlogs.value.push('重量值太小,请继续添加砝码')
				break
			case data.indexOf('Successful') != -1:
				uni.showToast({
					title: '标定成功',
					icon: "success"
				})
				bding.value = false
				uploadBdInfo()
				break
		}

	}
	const inputfama = () => {
		if (bding.value) {
			bd_dialog.value = true
		} else {
			uni.showToast({
				title: '当前状态不正确',
				icon: "error"
			})
		}
	}
	const fama_zhi = ref('')
	const fama_sure = () => {
		const fama_result = fama_zhi.value.trim()
		const fama_float = parseFloat(fama_result)
		if (fama_result.length === 0) {
			uni.showToast({
				title: '请输入砝码值',
				icon: "error"
			})
		} else {
			var order = ''
			if (dot_num.indexOf("2") != -1) {
				if (fama_float < 10) {
					return uni.showToast({
						title: '砝码值太小,请重新输入',
						icon: "error"
					})
				} else if (fama_float < 100) {
					const fama_s = fama_float.toFixed(2).toString()
					const fama_ = fama_s.replace('.', '')
					order = 'BD02#0' + fama_
				} else if (fama_float >= 100) {
					const fama_s = fama_float.toFixed(2).toString()
					const fama_ = fama_s.replace('.', '')
					order = 'BD02#' + fama_
				}
			} else if (dot_num.indexOf("3") != -1) {
				if (fama_float >= 100) {
					return uni.showToast({
						title: '砝码值太大,请重新输入',
						icon: "error"
					})
				} else if (fama_float < 10) {
					const fama_s = fama_float.toFixed(3).toString()
					const fama_ = fama_s.replace('.', '')
					order = 'BD02#0' + fama_
				} else if (fama_float < 100) {
					const fama_s = fama_float.toFixed(3).toString()
					const fama_ = fama_s.replace('.', '')
					order = 'BD02#' + fama_
				}
			}
			sendOrder(order)
			bd_dialog.value = false
		}
	}
	//设备信息
	const saleitem = reactive({
		pname: '',
		spec: '',
		model: '',
		time: '',
		bx_info: ''
	})
	const requestDevieScInfo = async (blecode) => {
		var url = "/bd/requestBleScInfo?blecode=" + blecode
		const {
			data: res
		} = await uni.$http.get(url)
		if (res.result) {
			var saleitembean = res.data
		}
	}

	const uploadBdInfo = async () => {

		const date = new Date()
		var year = date.getFullYear()
		var month = date.getMonth() + 1
		var day = date.getDate()
		var hour = date.getHours()
		var min = date.getMinutes()
		var mill = date.getSeconds()

		month = month < 10 ? '0' + month : month
		day = day < 10 ? '0' + day : day
		hour = hour < 10 ? '0' + hour : hour
		min = min < 10 ? '0' + min : min
		mill = mill < 10 ? '0' + mill : mill

		var time = year + '-' + month + '-' + day + ' ' + hour + ':' + min + ':' + mill

		bdBean.ble_code = bledevice.name
		bdBean.create_time = time
		bdBean.version = deviceParameters.version
		bdBean.bdzhi = fama_zhi.value.trim()


		const res = await uni.$http.post("/bd/bd_successful", bdBean)
		if (res.result && res.data === 'succ') {
			uni.showToast({
				title: '数据校验成功'
			})
		}
	}
</script>

<style lang="scss">
	$basecolor:#01aefa;

	page {
		height: 100vh;
	}

	;

	.container {
		height: 100%;

		.tip {
			color: gray;
			font-weight: bold;
			font-size: 12px;
			border-bottom: 1px solid #cccccc;

		}

		.yibiao {
			background-color: $basecolor;
			color: white;
			height: 240px;

			.bd {
				font-size: 12px;
				padding: 20px 12px;
			}

			.normal {
				height: 100%;
				display: flex;
				flex-direction: column;
				justify-content: center;

				.weight {
					text-align: center;
					font-size: 100px;
				}

				.indicator_container {
					height: 30px;
					line-height: 30px;
					text-align: center;

					.indicators {
						uni-icons {
							margin-left: 16rpx;
						}
					}
				}
			}



		}

		.header {
			background-color: white;
			height: 100px;
			margin-bottom: 2px;
			padding: 0px 8px;
			line-height: 30px;
			font-size: 24rpx;



			.header_detail {

				height: 70px;

				.header_connected {
					display: flex;
					padding: 0 20px;
					font-size: 12px;
					height: 100%;
					align-items: center;
					justify-content: space-between;

					.title {
						margin-right: 8px;
					}

					&:active {
						background-color: darken($color: white, $amount: 6%);
					}
				}

				.header_normal {
					color: #E8E8E8;
					text-align: center;
					height: 100%;
					font-size: 24px;
					display: flex;
					flex-direction: column;
					justify-content: center;

					&:active {
						background-color: darken($color: white, $amount: 6%);
					}
				}
			}



		}

		.device_infos {
			font-size: 12px;
			height: 180px;
			padding: 0px 12px;
			background-color: #fff;
			line-height: 30px;
			margin-bottom: 2px;
		}

		.grid {
			background-color: white;
			margin-bottom: 2px;
			padding: 0px 8px 8px;
			line-height: 30px;
			font-size: 24rpx;

			.tip {
				border-bottom: none;
			}

			.grid_container {
				display: flex;

				.gn_item {
					width: 100%;
					line-height: 30px;
					background-color: white;
					color: black;
					border: 2px solid $basecolor;
					text-align: center;
					font-weight: bold;
					border-radius: 5px;
					display: inline-block;

					&:active {
						background-color: darken($color: $basecolor, $amount: 5%);
					}
				}

				.left {
					flex: 1;
					display: grid;
					grid-template-columns: auto auto;
					grid-row-gap: 6px;
					grid-column-gap: 12px;
				}

				.right {
					flex: 1;
					display: flex;
					flex-direction: row;
					margin-left: 12px;
					text-align: center;

					.gn_item {
						flex: 1;
						line-height: 70px;

						&:nth-child(1) {
							margin-right: 6px;
						}
					}
				}


			}

		}
	}

	.dialog_container {
		.input_number {
			background-color: lightgray;
			line-height: 30px;
			height: 30px;
			padding-left: 8px;
			border-radius: 4px;
			font-size: 22rpx;
			width: 50%;
			margin: 0 auto 12px;

		}

		.bt_groups {
			display: flex;

			.cus_bt {
				width: 40%;
				background-color: $basecolor;
				line-height: 36px;
				color: white;
				text-align: center;
				border-radius: 8px;
				margin: 0 auto;

				&:active {
					background-color: darken($color: $basecolor, $amount: 6%);
				}
			}
		}

	}
</style>
