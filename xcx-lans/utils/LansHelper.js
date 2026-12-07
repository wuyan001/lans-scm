import deviceParameters from './DeviceParameters.js'
import {
	getStable,
	getWeight,
	getZeroLight,
	getPeelLight
} from './dataWatchUtils.js'
import * as orders from './device_orders.js'
const regex_dot = /M\dDot/
const getWeightData = (value, isbd) => {
	var originaldata = ab2str(value)
	
	//toD3M4242B
	if (originaldata.startsWith('V')) { //获取版本号
		deviceParameters.version = originaldata
		const version_s = originaldata.substring(1)
		var version_ = version_s.replace('\.', '')
		deviceParameters.version_int = parseInt(version_)
	}

	if (regex_dot.test(originaldata)) { //获取小数位
		var index = originaldata.lastIndexOf('D')
		var num_s = originaldata.charAt(index - 1)
		deviceParameters.p_dot = parseInt(num_s)
	}
	//开始获取数据
	var originaldata_ = originaldata.split('').reverse().join('')
	//是否稳定
	var isStable = getStable(originaldata_)
	//是否是零点
	var isZero = getZeroLight(originaldata_)
	//是否有去皮值
	var isPeel = getPeelLight(originaldata_)
	var weightdata = ''
	//获取数据
	if (isbd) {
		// console.log('data',originaldata);
		weightdata = originaldata
	} else {
		weightdata = getWeight(originaldata_, deviceParameters.p_dot)
	}


	return {
		weightdata: weightdata,
		isStable: isStable,
		isZero: isZero,
		isPeel: isPeel
	}

}


//6.发送指令
const senddata = (deviceId, order) => {
	// let order = 'BJ02'
	const buffer = new ArrayBuffer(order.length)
	const dataView = new DataView(buffer)
	for (var i = 0; i < order.length; i++) {
		dataView.setUint8(i, order.charAt(i).charCodeAt())
	}
	uni.writeBLECharacteristicValue({
		deviceId: deviceId,
		serviceId: deviceParameters.stand_ble.uid_service,
		characteristicId: deviceParameters.stand_ble.uid_write,
		value: buffer,
		success(res) {
			console.log('fasongcg', JSON.stringify(res));
		},
		fail(res) {
			console.log('fasongshibai', JSON.stringify(res));
		}
	})
}

const zero = (deviceId) => {
	if (getIsConnected(deviceId)) {
		senddata(deviceId, orders.order_zero)
	} else {
		uni.showToast({
			title: '请先连接设备',
		})
	}

}

const peel = (deviceId) => {
	if (getIsConnected(deviceId)) {
		senddata(deviceId, orders.order_peel)
	} else {
		uni.showToast({
			title: '请先连接设备',
		})
	}

}
const getIsConnected = async (deviceId) => {
	await uni.getConnectedBluetoothDevices({
		success(res) {
			if (res.devices.length > 0) {
				const conndevice = res.devices.find(item => item.deviceId === deviceId)
				return conndevice != null
			} else {
				return false
			}
		},
		fail() {
			return false
		}
	})

}



const ab2str = (ab) => {
	return String.fromCharCode.apply(null, new Uint8Array(ab))
}


export default {
	getWeightData,
	senddata,
}
