import * as orders from './device_orders.js'

var isStable = false
var zeroLight = false
var peelLight = false
export const getStable = (data) => {
	if (data.indexOf(orders.order_s_stable) != -1) {
		isStable = true
	} else if (data.indexOf(orders.order_s_no_stable) != -1) {
		isStable = false
	}
	return isStable
}
export const getZeroLight = (data) => {
	if (data.indexOf(orders.order_s_zerolight) != -1) {
		zeroLight = true
	} else if (data.indexOf(orders.order_s_no_zerolight) != -1) {
		zeroLight = false
	}
	return zeroLight
}
export const getPeelLight = (data) => {
	if (data.indexOf(orders.order_s_peellight) != -1) {
		peelLight = true
	} else if (data.indexOf(orders.order_s_no_peellight) != -1) {
		peelLight = false
	}
	return peelLight
}


const regex_data = /\d{5}-?[a,n]W/
var weight_result = -1.0

export const getWeight = (data_ori, dot) => {
	const match_data = regex_data.exec(data_ori)
	if (match_data) {
		const datas = match_data[0]
		const data = datas.substring(0, 5)
		const start = 5 - dot
		var weightdata = data.slice(0, start) + "." + data.slice(start)
		if (data_ori.indexOf('-') != -1) {
			weightdata = '-' + weightdata
		}
		weight_result = parseFloat(weightdata)
	}

	console.log('weightData_222', weight_result.toFixed(dot));
	return weight_result.toFixed(dot)
}