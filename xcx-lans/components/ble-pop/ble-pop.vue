<template>
	<view class="mask" v-show="visible" @click="closePop"></view>

	<view class="ble_popup" :class="{'show':visible}">
		<view class="header">
			<uni-icons ref="icon_refresh" class="icon_animation"  type="refreshempty" color="white" size="24" @click="refresh_ble_list"></uni-icons>
			<!-- <img class="img_refresh"  ref="icon_refresh" src="~@/static/refresh.svg" style="width: 24px; height: 24px;" @click="refresh_ble_list">
			 -->
			<text>请连接设备</text>
			<uni-icons type="closeempty" color="white" size="24" @click="closePop"></uni-icons>
		</view>
		<scroll-view scroll-y="true" class="sc_list">
			<view class="ble_scan_item" v-for="(item,i) in ble_list" :key="i" @click="connectble(item)">
				<view class="left">
					<uni-icons customPrefix="lans" type="icon-dianzicheng" size="24" :color="baseColor"></uni-icons>
					<text class="name" :class="{'text_active':item.status === 3}">{{item.name}}</text>
				</view>
				<view class="right">
					<uni-icons type="info" size="24" v-if="item.status === 1"></uni-icons>
					<image class="img_rotate" v-else-if="item.status === 2" :src="base64_jiazai"></image>
					<uni-icons v-else type="icon-chenggong" customPrefix="lans" size="24" color="#00BFFF">
					</uni-icons>
					<text class="text_status" :class="{'text_active':item.status === 3}">{{item.status_text}}</text>
				</view>


			</view>
		</scroll-view>

	</view>
</template>

<script setup>
	import {
		ref,
		watch,
		reactive,
		onMounted
	} from "vue"
  import lanshelper from '@/utils/LansHelper.js'
  import deviceParameters from '@/utils/DeviceParameters.js'
	const props = defineProps({
		modelValue: {
			type: Boolean,
			default: false
		},
		isbd:{
			type:Boolean,
			default:false
		}
	})
    const emits = defineEmits(['update:modelValue','onweightRssi','onweightData','onweightAttrs'])
	const visible = ref(false)


    const icon_refresh = ref(null)

	watch(() => props.modelValue, () => {
		visible.value = props.modelValue
		if(visible.value){
			refresh_ble_list()
		}
	}, {
		immediate: true
	})
	const bledevice = reactive({})
	const ble_list = ref([])
	const base64_jiazai =
		'data:image/png;base64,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'
	
	const closePop = () => {
		visible.value = false
		emits('update:modelValue', false)
		closeScan()
	}
  
// 蓝牙模块
	var connect_ble = reactive({
		status:1, //1:未连接,2:连接中,3:已连接
		status_text:'未连接',
		deviceId:'',
		name:''
	})
onMounted(()=>{
	//1.初始化蓝牙适配器
		uni.openBluetoothAdapter({
			success(res) { console.log('蓝牙完成初始化')},
			fail(res) {
				console.log('蓝牙完成初始化2')
				console.log(res)
				if (res.errCode === 10001) {
					uni.showToast({
						title: '蓝牙未打开',
						icon: "error"
					})
	
				}
			},
			complete() {
				console.log('蓝牙完成初始化3')
				//全局监测蓝牙适配器
				uni.onBluetoothAdapterStateChange(res => {
					console.log('=============error2==============')
					console.log(res)
					if (!res.available) {
						uni.showToast({
							title: '蓝牙不可用',
							icon: "error"
						})
	
						resetConnectble()
					}
	
				})
			}
		})
		//2.全局监测蓝牙连接状态
		uni.onBLEConnectionStateChange(res => {
			if (connect_ble.deviceId && connect_ble.deviceId === res.deviceId && !res.connected) {
				uni.showToast({
					title: '设备连接断开',
					icon: "error"
				})
				const bledevice = ble_list.value.find(item => item.deviceId === res.deviceId)
				resetConnectble(bledevice)
			}
	
		})
	
	
})

	//3.扫描蓝牙
	var timeoutId = null
	const searchble = () => {
		visible.value = !visible.value
		refresh_ble_list()
	}
	const refresh_ble_list = () => {
		uni.showLoading({
			title: '搜索中....'
		})
		ble_list.value.splice(0, ble_list.value.length)
		//获取已连接设备
		getConnectdevices()
		//开始扫描
		uni.startBluetoothDevicesDiscovery({
			allowDuplicatesKey: true,
			success(res) {
				uni.onBluetoothDeviceFound(devices => {
					// console.log('搜索到设备:', JSON.stringify(devices));

					const ble = devices.devices[0]
					if (ble.name && ble.name.startsWith('BR')) {
						const index = ble_list.value.findIndex(item => item.name === ble.name)
						if (index === -1) {
							ble.status = 1, //1.默认,2:连接中,3:连接成功
								ble.status_text = '未连接'
							ble_list.value.push(ble)
						}
					}
				})
			},
			fail(res) {
				// console.log('=============error==============')
				// console.log(res)
				uni.showToast({
					title: '蓝牙不可用',
					icon: "error"
				})
			}
		})
	timeoutId = 	setTimeout(() => {
			closeScan()
		}, 10 * 1000)
	}
	//4.连接蓝牙
	const connectble = (bledevice) => {
		closeScan()
		//0.判断是连接,还是断开
		if (connect_ble.status === 3  && (connect_ble.deviceId === bledevice.deviceId)) { //断开设备
			uni.showModal({
				title: '提示',
				content: '是否确定断开连接',
				success: res => {
					if (res.confirm) {
						//断开连接
						closeconnectble(bledevice)
					}
				}

			})
		} else { //直接连接新设备
			//1.断开连接设备
			closeconnectble()
			//2.修改当前连接状态
			bledevice.status = 2
			bledevice.status_text = '连接中'

			//3.进行连接
			uni.createBLEConnection({
				deviceId: bledevice.deviceId,
				timeout: 3000,
				success(res) {
				    try{
				    	// console.log('aaa',res);
				    	bledevice.status = 3
				    	bledevice.status_text = '已连接'
				    	connect_ble = bledevice
				    	uni.showToast({
				    		title: '连接成功'
				    	})
				    	
				    	notifyConnectDevice(connect_ble)
						//ios上需要获取服务,获取特征值
				    	//获取服务
						uni.getBLEDeviceServices({
							deviceId:bledevice.deviceId,
							success(res) {
								  res.services.forEach(item =>{
									  if(item.uuid === deviceParameters.stand_ble.uid_service){
										  //获取特征值
										  uni.getBLEDeviceCharacteristics({
										  	deviceId:bledevice.deviceId,
										  	serviceId:deviceParameters.stand_ble.uid_service,
										  	success(res) {
										  		res.characteristics.forEach(item2 =>{
													if(item2.uuid === deviceParameters.stand_ble.uid_characteristisc){
														//关闭遮罩层
														closePop()
														readRssi()
														readBleData()
													}
												})
										  	}
										  })
									  }
								  })
								
								
							}
						})
				    }catch(e){
				    	//TODO handle the exception
						console.log('aaa',e);
				    }

				},
				fail(res) {
					console.log('aaa2',res);
					bledevice.status = 1
					bledevice.status_text = '连接失败'
					uni.showToast({
						title: '连接失败'
					})
				},
			})
		}
	}
	var time_interval_id = null
	const readRssi = ()=>{
	   time_interval_id = 	setInterval(()=>{
			uni.getBLEDeviceRSSI({
				deviceId:connect_ble.deviceId,
				success(res) {
					emits('onweightRssi',res.RSSI)
				},
				fail(error){
				},
			})
		},1000)
	
	}
	//5.读取数据
	const readBleData = () => {
		//开启消息监听
		uni.notifyBLECharacteristicValueChange({
			deviceId: connect_ble.deviceId,
			serviceId: deviceParameters.stand_ble.uid_service,
			characteristicId: deviceParameters.stand_ble.uid_characteristisc,
			state: true,
			success(res) {
				//开始读取数据
				uni.onBLECharacteristicValueChange(res => {
				const {weightdata,isStable,isZero,isPeel} = 	lanshelper.getWeightData(res.value,props.isbd)
					emits('onweightData',weightdata,isStable,isZero,isPeel)
					
				})
			},
			fail(error) {
				console.log('dushuju',error);
			}

		})
	}
	//关闭扫描
	const closeScan = () => {
		 uni.hideLoading()
		uni.stopBluetoothDevicesDiscovery({
			complete() {
				if(timeoutId != null){
					clearTimeout(timeoutId)
					timeoutId = null
				}
				console.log('关闭扫描');
			}
		})

	}
	//获取已连接设备
	const getConnectdevices = () => {
		uni.getConnectedBluetoothDevices({
			services:[deviceParameters.stand_ble.uid_service],
			success(res) {
				if (res.devices.length > 0) {
					const connble = res.devices[0]
					connble.status = 3
					connble.status_text = '已连接'
					connect_ble = connble
					ble_list.value.push(connect_ble)

				}
			},
			fail(res) {
				console.log('connerror',JSON.stringify(res));
			}
		})
	}

	//断开连接
	const closeconnectble = (bledevice) => {
		if (bledevice && bledevice.deviceId) {
			uni.closeBLEConnection({
				deviceId: bledevice.deviceId,
				success(res) {
					resetConnectble(bledevice)
				}
			})
		}
	}
	//重置连接设备
	const resetConnectble = (bledevice) => {
		// bledevice.deviceId = null
		bledevice.status = 1
		bledevice.status_text = '未连接'
		
		//为确保一致,最好加上---不加也可以(内存同地址)
		// connect_ble.deviceId = null
		connect_ble.status = 1
		connect_ble.status_text = '未连接'
		
		if(time_interval_id){
			clearInterval(time_interval_id)
		}
		notifyConnectDevice(null)
	}
	//连接成功,连接断开--触发
	const notifyConnectDevice= (device)=>{
		emits('onweightAttrs',device)	
	}
	
	
</script>

<style lang="scss">
	.mask {
		position: fixed;
		top: 0%;
		left: 0%;
		width: 100%;
		height: 100vh;
		background-color: rgba(0, 0, 0, .2);
	}

	.ble_popup {
		background-color: white;
		height: 360px;
		position: fixed;
		width: 100%;
		border-radius: 20px 20px 0px 0px;
		bottom: 0;
		overflow: hidden;
		left: 0;
		transform: translateY(360px);
		transition: all .6s;

		&.show {
			transform: none;

		}

		.header {
			height: 60px;
			display: flex;
			box-sizing: border-box;
			justify-content: space-between;
			background-color: #00BFFF;
			border-radius: 0 0 50% 50%/40%;
			padding: 20rpx 40rpx 0 40rpx;
			color: white;

			 .img_refresh{
				animation-name: rotate_loading;
				animation-duration: 800ms;
				animation-timing-function: linear;
				animation-iteration-count: infinite; 
			}
		}

		.sc_list {
			width: 100%;

			.ble_scan_item {
				display: flex;
				height: 40px;
				box-sizing: border-box;
				margin: 20rpx 26rpx;
				border-bottom: 1px solid lightgray;
				justify-content: space-between;
				align-items: center;
				font-size: 24rpx;

				&:active {
					background-color: darken($color: #ffffff, $amount: 10%)
				}

				.left {
					display: flex;
					align-items: center;

					.name {
						margin-left: 12rpx;
					}

					.text_active {
						color: #00BFFF;
					}
				}

				.right {
					display: flex;
					align-items: center;

					.img_rotate {
						width: 16px;
						height: 16px;
						animation-name: rotate_loading;
						animation-duration: 800ms;
						animation-timing-function: linear;
						animation-iteration-count: infinite;
					}

					.text_status {
						margin-left: 8rpx;

					}

					.text_active {
						color: #00BFFF;
					}
				}
			}
		}

	}

	@keyframes rotate_loading {
		0% {
			transform: rotate(0deg);
		}

		100% {
			transform: rotate(360deg);
		}
	}
</style>
