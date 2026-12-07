<template>
	<view class="task-execute-page">
		<!-- 任务信息卡片 -->
		<view class="task-info-card">
			<view class="info-item">
				<text class="info-label">单号:</text>
				<text class="info-value">{{ taskInfo.code }}</text>
			</view>
			<view class="info-item">
				<text class="info-label">名称:</text>
				<text class="info-value">{{ taskInfo.goodsName }}</text>
			</view>
			<view class="info-item">
				<text class="info-label">车间:</text>
				<text class="info-value">{{ taskInfo.workDeptName }}</text>
			</view>
			<!-- 		<view class="info-item">
				<text class="info-label">工位:</text>
				<text class="info-value">{{ taskInfo.workstation }}</text>
			</view> -->
		</view>

		<!-- 生产信息卡片 -->
		<view class="task-info-card">
			<view class="info-item">
				<text class="info-label">任务总量:</text>
				<text class="info-value">{{ taskInfo.taskCount }}</text>
			</view>
			<view class="info-item">
				<text class="info-label">未完成量:</text>
				<text class="info-value">{{ taskInfo.countUnFinished }}</text>
			</view>
			<view class="info-item">
				<text class="info-label">总工时:</text>
				<text class="info-value">{{ taskInfo.workHour }}</text>
				<text class="info-label">&ensp;分钟</text>
			</view>
			<view class="info-item">
				<text class="info-label">累计生产时间:</text>
				<!-- <text class="info-value">{{ timeSummary.productionTime }}</text> -->
				<text class="info-value">{{ taskInfo.total_usedWorkHour }}</text>
				<text class="info-label">&ensp;分钟</text>
			</view>
		</view>

		<!-- 操作按钮区域 -->
		<view class="operation-section">
			<view class="operation-label">操作</view>
			<view class="operation-buttons">
				<button class="operation-btn btn-start" @click="handleStart">开始</button>
				<button class="operation-btn btn-pause" @click="handlePause">挂起</button>
				<button class="operation-btn btn-submit" @click="handleSubmit">报工</button>
				<button class="operation-btn btn-offwork" @click="handleOffWork">下班</button>
			</view>
			<view class="task-status completed">{{ taskInfo.statusName }}</view>
		</view>

		<!-- 提交记录 -->
		<view class="records-section">
			<view class="records-header">
				<text class="records-title">提交记录</text>
				<text class="records-count">共{{ list_records.length }}条</text>
			</view>
			<view class="records-list">
				<view v-for="(record, index) in list_records" :key="index" class="record-item">
					<view class="record-content">
						<text class="record-number">{{ index + 1 }}.</text>
						<text class="record-info">{{ record.startTime }} {{ record.status_str }}</text>
					</view>
					<view v-if="record.ps" class="record-note" :class="record.ps_color">
						{{ record.ps }}
					</view>
				</view>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { ref, onMounted } from 'vue';
	import {
		onLoad,
		onPullDownRefresh
	} from '@dcloudio/uni-app'
	import {
		useUserStore
	} from '@/stores/user';
	import { TaskStatus } from '../../utils/commonutils';
	const userinfo = useUserStore().userinfo
	const uid = userinfo.uid
	const tid = ref()
	// 获取页面参数
	onLoad((options) => {
		tid.value = options.taskId
		onSearch()
	})
	const taskInfo = ref({})
	const list_records = ref([])
	const onSearch = async () => {
		const {
			data
		} = await uni.$http.get("xcx/task/getById", {
			id: tid.value,
		})
		taskInfo.value = data.data
		list_records.value = data.data.list_records
	}
	// // 任务信息
	// const taskInfo = ref({
	// 	orderNumber: '26012824687668365',
	// 	name: '重载秤电池盒',
	// 	workshop: '生产车间',
	// 	workstation: '生产工位',
	// 	totalTasks: '10',
	// 	unfinishedQuantity: '0',
	// 	totalHours: '0',
	// 	status: '已结束'
	// });

	// 提交记录
	const records = ref([{
			date: '2026-01-28',
			time: '08:52',
			action: '启动生产',
			note: '',
			noteType: ''
		},
		{
			date: '2026-01-28',
			time: '12:05',
			action: '暂停生产',
			note: '下班',
			noteType: 'gray'
		},
		{
			date: '2026-01-28',
			time: '14:02',
			action: '启动生产',
			note: '',
			noteType: ''
		},
		{
			date: '2026-01-28',
			time: '14:02',
			action: '启动生产',
			note: '',
			noteType: ''
		},
		{
			date: '2026-01-28',
			time: '14:02',
			action: '启动生产',
			note: '',
			noteType: ''
		},
		{
			date: '2026-01-28',
			time: '14:02',
			action: '启动生产',
			note: '',
			noteType: ''
		},
		{
			date: '2026-01-28',
			time: '14:02',
			action: '启动生产',
			note: '',
			noteType: ''
		},
		{
			date: '2026-01-28',
			time: '14:16',
			action: '提交生产',
			note: '数量:10',
			noteType: 'blue'
		}
	]);

	// 累计时间统计
	const timeSummary = ref({
		productionTime: '3小时26分钟',
		pauseTime: '1小时57分钟 / 1次'
	});



	// 页面加载时获取参数
	// onMounted(() => {
	// 	const pages = getCurrentPages();
	// 	const currentPage = pages[pages.length - 1];
	// 	const options = currentPage.options || {};

	// 	taskId.value = options.taskId || '';
	// 	taskName.value = decodeURIComponent(options.taskName || '');

	// 	if (taskName.value) {
	// 		taskInfo.value.name = taskName.value;
	// 	}
	// 	if (taskId.value) {
	// 		taskInfo.value.orderNumber = taskId.value;
	// 	}
	// });

	// 操作方法
	const handleStart = () => {
		//1.校验当前任务是否可以开始
		if (taskInfo.value.status === TaskStatus.processing) {
			return uni.$showMsg("当前任务为生产中,无需开始")
		} else if (taskInfo.value.status === TaskStatus.finish) {
			return uni.$showMsg("当前任务为已结束,无需开始")
		}
		uni.showModal({
			title: '提示',
			content: "确认开始任务吗?",
			success: function(res) {
				if (res.confirm) {
					//进行提交
					uni.$http.get("xcx/task/startTask", {
						tid: taskInfo.value.id,
						uid: uid,
					}).then(res => {
						if (res.data.code == 200) {
							onSearch()
						} else {
							uni.$showMsg(res.data.msg)
						}
					})
				}
			}
		});
	};



	const handleSubmit = () => {
		//进行检查---必须是生产中并且未完成
		if (taskInfo.value.status === TaskStatus.pause) {
			return uni.$showMsg("当前任务为暂停中,无法报工")
		} else if (taskInfo.value.status === TaskStatus.finish) {
			return uni.$showMsg("当前任务为已结束,无法报工")
		}

		uni.showModal({
			title: '请输入报工数量',
			editable: true, // 微信小程序支持输入框
			success: function(res) {
				if (!res.content || res.content.trim().length == 0) {
					return uni.showToast({ title: '请输入有效数字!', icon: 'none' });
				}
				if (res.confirm && res.content) {

					if (!/^\d+(\.\d+)?$/.test(res.content)) {
						uni.showToast({ title: '请输入有效数字!', icon: 'none' });
						return;
					}
					let count = parseFloat(res.content)
					if (count <= 0 || count > taskInfo.countUnFinished) {
						return uni.$showMsg("输入数据不合规,请检查!")
					}
					//进行提交
					uni.$http.post("xcx/task/submitTask", {
						tid: taskInfo.value.id,
						uid: uid,
						count: res.content //报工数量
					}).then(res => {
						if (res.data.code == 200) {
							onSearch()
						} else {
							uni.$showMsg(res.data.msg)
						}
					})
				}
			}
		});
	};
	//挂起--暂停
	const handlePause = () => {
		//1.校验当前任务是否可以开始
		if (taskInfo.value.status === TaskStatus.pause) {
			return uni.$showMsg("当前任务为暂停,无需暂停")
		} else if (taskInfo.value.status === TaskStatus.finish) {
			return uni.$showMsg("当前任务为已结束,无需暂停")
		}
		uni.showModal({
			title: '请输入暂停原因',
			editable: true, // 微信小程序支持输入框
			success: function(res) {
				if (res.confirm && res.content) {
					//进行提交
					uni.$http.post("xcx/task/pauseTask", {
						tid: taskInfo.value.id,
						uid: uid,
						ps: res.content
					}).then(res => {
						if (res.data.code == 200) {
							onSearch()
						} else {
							uni.$showMsg(res.data.msg)
						}
					})
				}
			}
		});
	};
	//下班
	const handleOffWork = () => {
		//1.校验当前任务是否可以开始
		if (taskInfo.value.status === TaskStatus.pause) {
			return uni.$showMsg("当前任务为暂停,无需暂停")
		} else if (taskInfo.value.status === TaskStatus.finish) {
			return uni.$showMsg("当前任务为已结束,无需暂停")
		}
		uni.showModal({
			title: '提示',
			content: "确认暂停任务吗?",
			success: function(res) {
				if (res.confirm) {
					//进行提交
					uni.$http.post("xcx/task/pauseTask", {
						tid: taskInfo.value.id,
						uid: uid,
						ps: "下班"
					}).then(res => {
						if (res.data.code == 200) {
							onSearch()
						} else {
							uni.$showMsg(res.data.msg)
						}
					})
				}
			}
		});
	};
</script>

<style lang="scss" scoped>
	.task-execute-page {
		min-height: 100vh;
		background: linear-gradient(180deg, #2C3E50 0%, #34495E 100%);
		padding: 20rpx;
		font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Oxygen, Ubuntu, Cantarell, 'Open Sans', 'Helvetica Neue', sans-serif;
	}

	// 任务信息卡片
	.task-info-card {
		background: linear-gradient(135deg, #34495E 0%, #2C3E50 100%);
		border-radius: 8rpx;
		padding: 30rpx;
		margin-bottom: 20rpx;
		box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.3), inset 0 1rpx 0 rgba(255, 255, 255, 0.1);
		border: 2rpx solid #4A5568;

		.info-item {
			display: flex;
			align-items: center;
			margin-bottom: 22rpx;

			&:last-child {
				margin-bottom: 0;
			}

			.info-label {
				font-size: 28rpx;
				color: #BDC3C7;
				width: 210rpx;
				font-weight: 500;
			}

			.info-value {
				font-size: 28rpx;
				color: #ECF0F1;
				flex: 1;
				font-weight: 500;

				// 突出重要信息 - 名称
				&:nth-child(2) {
					color: #F39C12;
					font-weight: 700;
				}
			}

			// 累计生产时间特殊样式
			&:last-child {
				.info-value {
					color: #2ECC71;
					font-weight: 700;
				}
			}
		}
	}

	// 操作按钮区域
	.operation-section {
		background: linear-gradient(135deg, #34495E 0%, #2C3E50 100%);
		border-radius: 8rpx;
		padding: 30rpx;
		margin-bottom: 20rpx;
		box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.3), inset 0 1rpx 0 rgba(255, 255, 255, 0.1);
		border: 2rpx solid #4A5568;

		.operation-label {
			font-size: 28rpx;
			color: #ECF0F1;
			margin-bottom: 20rpx;
			font-weight: 700;
		}

		.operation-buttons {
			display: flex;
			gap: 16rpx;
			margin-bottom: 20rpx;

			.operation-btn {
				flex: 1;
				height: 80rpx;
				line-height: 80rpx;
				color: #FFFFFF;
				border: none;
				border-radius: 6rpx;
				font-size: 28rpx;
				font-weight: 600;
				transition: all 0.3s ease;
				box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.4);

				&::after {
					border: none;
				}

				// &:active {
				//   transform: scale(0.96);
				//   box-shadow: 0 1rpx 4rpx rgba(0, 0, 0, 0.5);
				// }

				// 开始按钮 - 工业蓝色
				&.btn-start {
					background: linear-gradient(135deg, #3498DB 0%, #2980B9 100%);
					border: 1rpx solid #5DADE2;

					&:active {
						background: linear-gradient(135deg, darken(#3498DB, 10%) 0%, darken(#2980B9, 10%) 100%);
					}
				}

				// 暂停按钮 - 工业橙色（警示色）
				&.btn-pause {
					background: linear-gradient(135deg, #F39C12 0%, #E67E22 100%);
					border: 1rpx solid #F5B041;

					&:active {
						background: linear-gradient(135deg, darken(#F39C12, 10%) 0%, darken(#E67E22, 10%) 100%);
					}
				}

				// 报工按钮 - 工业绿色，重点突出
				&.btn-submit {
					background: linear-gradient(135deg, #2ECC71 0%, #27AE60 100%);
					font-weight: 700;
					font-size: 30rpx;
					box-shadow: 0 4rpx 20rpx rgba(46, 204, 113, 0.5);
					border: 2rpx solid #58D68D;

					&:active {
						background: linear-gradient(135deg, darken(#2ECC71, 10%) 0%, darken(#27AE60, 10%) 100%);
					}
				}

				// 下班按钮 - 工业灰色
				&.btn-offwork {
					background: linear-gradient(135deg, #7F8C8D 0%, #5D6D7E 100%);
					border: 1rpx solid #95A5A6;

					&:active {
						background: linear-gradient(135deg, darken(#7F8C8D, 10%) 0%, darken(#5D6D7E, 10%) 100%);
					}
				}
			}
		}

		.task-status {
			text-align: right;
			font-size: 28rpx;
			font-weight: 700;

			&.completed {
				color: #F39C12;
				background-color: rgba(243, 156, 18, 0.2);
				border: 1rpx solid #F39C12;
				display: inline-block;
				padding: 8rpx 20rpx;
				border-radius: 4rpx;
			}
		}
	}

	// 提交记录
	.records-section {
		background: linear-gradient(135deg, #34495E 0%, #2C3E50 100%);
		border-radius: 8rpx;
		padding: 30rpx;
		margin-bottom: 20rpx;
		box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.3), inset 0 1rpx 0 rgba(255, 255, 255, 0.1);
		border: 2rpx solid #4A5568;

		.records-header {
			display: flex;
			justify-content: space-between;
			align-items: center;
			margin-bottom: 24rpx;

			.records-title {
				font-size: 28rpx;
				color: #ECF0F1;
				font-weight: 700;
			}

			.records-count {
				font-size: 26rpx;
				color: #3498DB;
				background-color: rgba(52, 152, 219, 0.2);
				border: 1rpx solid #3498DB;
				padding: 6rpx 16rpx;
				border-radius: 4rpx;
				font-weight: 600;
			}
		}

		.records-list {
			.record-item {
				margin-bottom: 20rpx;
				padding-bottom: 16rpx;
				border-bottom: 1rpx solid #4A5568;

				&:last-child {
					margin-bottom: 0;
					padding-bottom: 0;
					border-bottom: none;
				}

				.record-content {
					display: flex;
					align-items: center;
					margin-bottom: 8rpx;

					.record-number {
						font-size: 26rpx;
						color: #3498DB;
						margin-right: 12rpx;
						font-weight: 700;
					}

					.record-info {
						font-size: 26rpx;
						color: #BDC3C7;
					}
				}

				.record-note {
					text-align: right;
					font-size: 24rpx;
					margin-top: 6rpx;
					font-weight: 600;

					&.gray {
						color: #95A5A6;
					}

					&.blue {
						color: #3498DB;
					}
				}
			}
		}
	}
</style>