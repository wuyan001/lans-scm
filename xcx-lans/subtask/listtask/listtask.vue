<template>
	<view class="detail-page">
		<!-- 顶部标题栏 -->
		<view class="header-section">
			<view class="header-top">
				<view class="header-title">{{taskHeader.projectName}}</view>
				<view class="header-time">{{taskHeader.total_usedWorkHour}}/{{taskHeader.total_workHour}} m</view>
			</view>
		</view>

		<!-- 任务列表 -->
		<view class="task-list">
			<view v-for="(task, index) in list_data" :key="index" class="task-card" @click="goToTaskExecute(task)">
				<view class="task-number">
					<text class="number-text">{{ index + 1 }}</text>
				</view>
				<view class="task-info">
					<view class="task-header">
						<view class="task-name">{{ task.goodsName }}</view>
						<view class="task-status-wrapper">
							<view class="task-quantity">数量:{{ task.taskCount }}</view>
							<view class="task-status completed">{{ task.statusName }}</view>
						</view>
					</view>
					<view class="task-details">
						<view class="task-detail-item">
							<text class="detail-label">任务号:</text>
							<text class="detail-value">{{ task.code }}</text>
						</view>
						<view class="task-detail-item">
							<text class="detail-label">工时:</text>
							<text class="detail-value">{{ task.workHour }}</text>
						</view>
					</view>
					<view class="task-time">
						<text class="detail-label">已用时:</text>
						<text class="detail-value">{{ task.total_usedWorkHour_str }}</text>
					</view>
					<view class="task-progress-section">
						<progress :percent="task.progress" :show-info="false" :stroke-width="4" activeColor="#2ECC71"
							backgroundColor="#4A5568" :active="false" class="progress-bar" />
						<view class="progress-text">{{ task.producedCount }} / {{task.taskCount}}</view>
					</view>
				</view>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { ref } from 'vue';
	import {
		onLoad,
		onShow,
		onPullDownRefresh
	} from '@dcloudio/uni-app'
	import {
		useUserStore
	} from '@/stores/user';
	const userinfo = useUserStore().userinfo
	const uid = userinfo.uid
	const ptId = ref()
	const ptmId = ref()
	const taskHeader = ref({})
	// 跳转到任务执行页面
	const goToTaskExecute = (task) => {
		uni.navigateTo({
			url: `/subtask/execute/execute?taskId=${task.id}`
		});

		// uni.navigateTo({
		// 	url: '/subtask/listtask/listtask?ptId=' + ptId + '&ptmId=' + ptmId
		// });
	};
	onLoad((options) => {
		ptId.value = options.ptId
		ptmId.value = options.ptmId
		// onSearch()
	})
	onShow(() => {
		onSearch()
	})
	const list_data = ref([])
	onPullDownRefresh(() => {
		onSearch(() => uni.stopPullDownRefresh())
	})
	const onSearch = async (cb) => {
		const {
			data
		} = await uni.$http.get("xcx/task/listTaskByPtOrPtm", {
			ptId: ptId.value,
			ptmId: ptmId.value,
			uid: uid,
		})
		taskHeader.value = data.data
		list_data.value = data.data.list_tasks
		cb && cb()
	}
</script>

<style lang="scss" scoped>
	.detail-page {
		min-height: 100vh;
		background: linear-gradient(180deg, #2C3E50 0%, #34495E 100%);
		font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Oxygen, Ubuntu, Cantarell, 'Open Sans', 'Helvetica Neue', sans-serif;
	}

	// 顶部标题栏
	.header-section {
		background: linear-gradient(135deg, #34495E 0%, #2C3E50 100%);
		padding: 30rpx 20rpx;
		box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.3), inset 0 1rpx 0 rgba(255, 255, 255, 0.1);
		border-bottom: 2rpx solid #4A5568;

		.header-top {
			display: flex;
			justify-content: space-between;
			align-items: center;

			.header-title {
				font-size: 32rpx;
				font-weight: 700;
				color: #ECF0F1;
			}

			.header-time {
				font-size: 26rpx;
				color: #3498DB;
				background-color: rgba(52, 152, 219, 0.2);
				border: 1rpx solid #3498DB;
				padding: 6rpx 16rpx;
				border-radius: 4rpx;
				font-weight: 600;
			}
		}
	}

	// 任务列表
	.task-list {
		padding: 20rpx;
	}

	// 任务卡片
	.task-card {
		display: flex;
		align-items: center;
		background: linear-gradient(135deg, #34495E 0%, #2C3E50 100%);
		border-radius: 8rpx;
		margin-bottom: 20rpx;
		padding: 24rpx;
		box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.3), inset 0 1rpx 0 rgba(255, 255, 255, 0.1);
		cursor: pointer;
		border: 2rpx solid #4A5568;
		transition: all 0.3s ease;

		&:active {
			transform: scale(0.98);
			box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.4);
			border-color: #5D6D7E;
		}

		.task-number {
			width: 80rpx;
			height: 80rpx;
			border: 2rpx solid #3498DB;
			border-radius: 6rpx;
			display: flex;
			align-items: center;
			justify-content: center;
			margin-right: 24rpx;
			background: linear-gradient(135deg, #34495E 0%, #2C3E50 100%);
			box-shadow: inset 0 2rpx 4rpx rgba(0, 0, 0, 0.3);

			.number-text {
				font-size: 36rpx;
				font-weight: 700;
				color: #3498DB;
			}
		}

		.task-info {
			flex: 1;

			.task-header {
				display: flex;
				justify-content: space-between;
				align-items: center;
				margin-bottom: 18rpx;

				.task-name {
					font-size: 30rpx;
					font-weight: 700;
					color: #F39C12;
				}

				.task-status-wrapper {
					display: flex;
					align-items: center;
					gap: 12rpx;

					.task-quantity {
						font-size: 24rpx;
						color: #3498DB;
						background-color: rgba(52, 152, 219, 0.2);
						border: 1rpx solid #3498DB;
						padding: 4rpx 12rpx;
						border-radius: 4rpx;
						font-weight: 600;
					}

					.task-status {
						font-size: 24rpx;
						font-weight: 600;

						&.completed {
							color: #2ECC71;
							background-color: rgba(46, 204, 113, 0.2);
							border: 1rpx solid #2ECC71;
							padding: 4rpx 12rpx;
							border-radius: 4rpx;
						}
					}
				}
			}

			.task-details {
				display: flex;
				gap: 30rpx;
				margin-bottom: 12rpx;

				.task-detail-item {
					display: flex;
					align-items: center;

					.detail-label {
						font-size: 24rpx;
						color: #BDC3C7;
						margin-right: 8rpx;
					}

					.detail-value {
						font-size: 24rpx;
						color: #ECF0F1;
						font-weight: 500;
					}
				}
			}

			.task-time {
				margin-bottom: 18rpx;

				.detail-label {
					font-size: 24rpx;
					color: #BDC3C7;
					margin-right: 8rpx;
				}

				.detail-value {
					font-size: 26rpx;
					color: #F39C12;
					font-weight: 700;
				}
			}

			.task-progress-section {
				display: flex;
				align-items: center;
				gap: 15rpx;

				.progress-bar {
					flex: 1;
				}

				.progress-text {
					font-size: 26rpx;
					color: #2ECC71;
					min-width: 60rpx;
					font-weight: 700;
				}
			}
		}
	}
</style>