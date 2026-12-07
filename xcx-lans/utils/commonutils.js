export const timeformateCode = () => {
	var time = new Date()
	//年月日
	var year = time.getFullYear();
	var month = time.getMonth() + 1;
	month = month < 10 ? '0' + month : month;
	var date = time.getDate();
	date = date < 10 ? '0' + date : date;
	//时分秒
	var h = time.getHours();
	h = h < 10 ? '0' + h : h;
	var m = time.getMinutes();
	m = m < 10 ? '0' + m : m;
	var s = time.getSeconds();
	s = s < 10 ? '0' + s : s;

	return year + "" + month + "" + date + "" + h + m;
}
export const timeformate = () => {
	var time = new Date()
	//年月日
	var year = time.getFullYear();
	var month = time.getMonth() + 1;
	month = month < 10 ? '0' + month : month;
	var date = time.getDate();
	date = date < 10 ? '0' + date : date;
	//时分秒
	var h = time.getHours();
	h = h < 10 ? '0' + h : h;
	var m = time.getMinutes();
	m = m < 10 ? '0' + m : m;
	var s = time.getSeconds();
	s = s < 10 ? '0' + s : s;
	return year + "-" + month + "-" + date + " " + h + ":" + m + ":" + s;
}

export const timeformate_ymd = () => {
	var time = new Date()
	//年月日
	var year = time.getFullYear();
	var month = time.getMonth() + 1;
	month = month < 10 ? '0' + month : month;
	var date = time.getDate();
	date = date < 10 ? '0' + date : date;
	return year + "-" + month + "-" + date;
}
export const timeformate_yestory = () => {
	var today = new Date()

	var time = new Date(today)
	time.setDate(today.getDate() - 1)
	//年月日
	var year = time.getFullYear();
	var month = time.getMonth() + 1;
	month = month < 10 ? '0' + month : month;
	var date = time.getDate();
	date = date < 10 ? '0' + date : date;
	return year + "-" + month + "-" + date;
}
export const timeformate_beforyestory = () => {
	var today = new Date()

	var time = new Date(today)
	time.setDate(today.getDate() - 2)
	//年月日
	var year = time.getFullYear();
	var month = time.getMonth() + 1;
	month = month < 10 ? '0' + month : month;
	var date = time.getDate();
	date = date < 10 ? '0' + date : date;
	return year + "-" + month + "-" + date;
}

export const timeformate_ymd_tomorrow = () => {
	// 获取明天的日期  
	let today = new Date();
	let tomorrow = new Date(today);
	tomorrow.setDate(tomorrow.getDate() + 1);

	// 格式化日期（可选）  
	// 这里我们使用一个简单的格式化方法，只显示年、月、日  
	let formattedTomorrow =
		tomorrow.getFullYear() + '-' +
		('0' + (tomorrow.getMonth() + 1)).slice(-2) + '-' + // 月份是从0开始的，所以需要+1，并且可能需要前导零  
		('0' + tomorrow.getDate()).slice(-2); // 日期可能需要前导零  
	return formattedTomorrow;
}

export const getFirstDayOfMonth = () => {
	// 获取明天的日期  
	let date = new Date();
	date.setDate(1);
	// 格式化日期（可选）  
	// 这里我们使用一个简单的格式化方法，只显示年、月、日  
	let formattedTomorrow =
		date.getFullYear() + '-' +
		('0' + (date.getMonth() + 1)).slice(-2) + '-' + // 月份是从0开始的，所以需要+1，并且可能需要前导零  
		('0' + date.getDate()).slice(-2); // 日期可能需要前导零  
	return formattedTomorrow;
}


export function getStartAndEndOfWeek() {
	const today = new Date();
	const dayOfWeek = today.getDay(); // 获取今天是周几，0 表示周日，1 表示周一，依此类推

	// 计算本周的起始日期（周一）
	let startOfWeek = new Date(today);
	startOfWeek.setDate(today.getDate() - dayOfWeek + (dayOfWeek === 0 ? -6 :
		1)); // 如果今天是周日，需要减去 6 天，否则减去 dayOfWeek - 1 天

	// 计算本周的截止日期（周日）
	let endOfWeek = new Date(startOfWeek);
	endOfWeek.setDate(startOfWeek.getDate() + 6);

	// 格式化日期为字符串（可选）
	const startOfWeekString = startOfWeek.toISOString().split('T')[0];
	const endOfWeekString = endOfWeek.toISOString().split('T')[0];

	return {
		startOfWeek: startOfWeekString,
		endOfWeek: endOfWeekString
	};
}



export const OrderState = {
	/**
	 * 订单的初始状态--刚下的订单
	 */
	INIT: 1,
	/**
	 * 生成验收单--生成电子秤单据了
	 */
	WEIGHTDJ: 7,
}

export const OrderItemState = {
	/**
	 * 订单的初始状态--刚下的订单
	 */
	INIT: 1,
	/**
	 * 生成验收单--生成电子秤单据了
	 */
	WEIGHTDJ: 5,
	/**
	 * 电子秤单据已回传
	 */
	WEIGHTBACKDJ: 6,

}
export const OrderItemType = {
	/**
	 * 正常详单
	 */
	NORMAL: 1,
	/**
	 * 代购
	 */
	DAIGOU: 2,
	/**
	 * 临时---用现金买的
	 */
	LINGSHI: 3,

}
export const XyOrderState = {
	/**
	 * 未发布
	 */
	INIT: 1,
	/**
	 * 报价中
	 */
	QUOTERECEIVED: 2,
	/**
	 * 报价截止
	 */
	QUOTEEND: 3,
	/**
	 * 已公布
	 */
	PUBLISHED: 4,

}

export const OrderType = {
	/**
	 * 档口订单
	 */
	SG: 1,
	/**
	 * 采购单----配送中心发出的采购单
	 */
	CG: 2,
	/**
	 * 验收单----派送单-------以门店做区分
	 */
	CGYS: 3,

	/**
	 * 领料单
	 */
	PICK: 6,

	/**
	 * 配送中心发出的采购单---匹配供应商后的类型---下发到电子秤的
	 */
	CGYS_P: 6,

}
export const SupplierType = {
	/**
	 * 普通供应商
	 */
	NORMAL: 1,
	/**
	 * 配送中心--开企业账号时,系统建立
	 */
	PSZX: 2,
	/**
	 * 采购中心的供应商
	 */
	ZB: 3,
	/**
	 * 临时供应商
	 */
	TEMP: 99,
}
export const TaskStatus = {
	notstart: 0,
	processing: 1,
	pause: 2,
	finish: 3,
}

export const DzState = {
	/**
	 * 默认
	 */
	NORMAL: 0,
	/**
	 * 同意
	 */
	AGREEN: 1,
	/**
	 * 有异议--拒绝了
	 */
	REJECT: 2,
	/**
	 * 被动有异议---对方先提出的有异议
	 */
	REJECT_BD: 3,
	/**
	 * 双方都同意了--对账完成
	 */
	AGREEN_ALL: 4,
	/**
	 * 对账结束
	 */
	END: 99,
}

export const OrderItemDzType = {
	/**
	 * 最开始的价格
	 */
	INIT: 0,
	/**
	 * 申请改价
	 */
	REQUEST: 1,
	/**
	 * 同意对方的价格
	 */
	AGREE: 2,
	/**
	 * 拒绝对方的价格
	 */
	REJECT: 3,

}

export const RoleType = {
	DK: 1,
	MD: 2,
	CGY: 3,
	GYS: 4,
	PSZX: 5
}




/**角色*/
export const role_dkdhy = 'role_dkdhy' //档口下单员
export const role_csz = 'role_csz' //厨师长
export const role_cgy = 'role_cgy' //采购员
export const role_gys = 'role_gys' //供应商
export const role_pszx = 'role_pszx' //配送中心----可下单,可接单
export const role_ckgly = 'role_ckgly' //仓库管理员
export const role_jgcj = 'role_jgcj' //加工车间
export const role_jgzx = 'role_jgzx' //加工中心