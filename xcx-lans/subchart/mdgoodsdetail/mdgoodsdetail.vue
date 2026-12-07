<template>
	<view class="container">
		<uni-card class="card">
			<view class="item">
				<uni-row>
					<uni-col :span="8">订货数量:{{item.orderCount}}</uni-col>
					<uni-col :span="8">交付数量:{{item.actualCount}}</uni-col>
					<uni-col :span="8">交付率:{{item.jfRate}}</uni-col>
				</uni-row>
				<uni-row class="rowui">
					<uni-col :span="8">订货金额:{{item.orderAmount}}</uni-col>
					<uni-col :span="8">交付金额:{{item.actualAmount}}</uni-col>
					<uni-col :span="8">订货次数:{{item.dhCount}}</uni-col>
				</uni-row>
			</view>

		</uni-card>
		<uni-section title="订货量/实收量" type="line" >
			<!-- 订货量走势图 -->
			<view class="charts-box-price">
				<qiun-data-charts type="line" :opts="opts" :chartData="chartData" :ontouch="true" />
			</view>
		</uni-section>
	
	</view>
</template>

<script setup>
	import {
		onLoad
	} from "@dcloudio/uni-app"
	import {
		getCurrentInstance,
		ref
	} from "vue"
	import {
		useUserStore
	} from "@/stores/user";
	const item = ref({})
	const start_date = ref()
	const end_date = ref()
	const chartData = ref()
	const userinfo = useUserStore().userinfo
	onLoad((options) => {
		start_date.value = options.startTime
		end_date.value = options.endTime
		item.value = JSON.parse(options.item)
		uni.setNavigationBarTitle({
			title: item.value.goodsName + "(" + start_date.value + "至" + end_date.value + ")"
		})

		onSearch()
	})
	let opts = {
		color: ["#1890FF", "#91CB74", "#FAC858", "#EE6666", "#73C0DE", "#3CA272", "#FC8452", "#9A60B4", "#ea7ccc"],
		padding: [15, 10, 0, 15],
		enableScroll: true,
		// dataLabel: false,
		legend: {},
		xAxis: {
			disableGrid: true,
			scrollShow: true,
			itemCount: 4
		},
		yAxis: {
			gridType: "dash",
			dashLength: 2,
			// min:0,
			// max:200
		},
		extra: {
			line: {
				type: "straight",
				width: 2,
				activeType: "hollow"
			}
		}
	}
	const onSearch = () => {
         //1.价格走势
		 uni.$http.get('xcx/mdgoodsdetail/queryPriceChart',{
			 startTime:start_date.value,
			 endTime:end_date.value,
			 goodsId:item.value.goodsId,
			 mdId:userinfo.mdId
		 }).then(res =>{
			 chartData.value = res.data.data
			 // opts.yAxis.min = 0
			 // opts.yAxis.max = 200
		 })
	}



	
	// let res = {
	// 	categories: ["2018", "2019", "2020", "2021", "2022", "2023"],
	// 	series: [{
	// 			name: "成交量A",
	// 			data: [35, 8, 25, 37, 4, 20]
	// 		},
	// 		{
	// 			name: "成交量B",
	// 			data: [70, 40, 65, 100, 44, 68]
	// 		},
	// 		{
	// 			name: "成交量C",
	// 			data: [100, 80, 95, 150, 112, 132]
	// 		}
	// 	]
	// };
	// chartData.value = JSON.parse(JSON.stringify(res))
</script>

<style scoped lang="scss">

</style>