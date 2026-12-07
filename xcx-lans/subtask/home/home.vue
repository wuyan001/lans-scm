<template>
	<!-- <uni-icons type="settings" size="20" color="#007AFF"></uni-icons> -->
	<view class="task-list-page">
		<!-- 月份切换 -->
		<view class="month-toggle">
			<text :class="['month-btn', { active: dateType === 1 }]" @click="changeMonth(1)">本月</text>
			<text :class="['month-btn', { active:dateType === 2 }]" @click="changeMonth(2)">上月</text>
		</view>

		<!-- 数据统计 -->
		<view class="data-summary">
			<text class="data-count">共 {{ list_data.length }} 条数据</text>
		</view>

		<!-- 任务列表 -->
		<view class="task-list">
			<view v-for="(task, index) in list_data" :key="index" class="task-card" @click="goToPage(task)">
				<view class="task-date-wrapper">
					<view class="task-date">{{ task.createTimeMd }}</view>
					<view class="task-date-label">创建时间</view>
				</view>
				<view class="task-content">
					<view class="task-name">
						<text class="label">名称:</text>
						<text class="value">{{ task.projectName }}</text>
					</view>
					<view class="task-summary">
						<text class="label">摘要:</text>
						<text class="value">{{ task.zhaiyao }}</text>
					</view>
					<view class="task-footer">
						<view class="task-hours">
							<text class="label">总工时:</text>
							<text class="value">{{ task.total_workHour }}</text>
							<text>&ensp;(分钟)</text>
						</view>
						<view class="task-progress">
							<text class="progress-text">
								<text class="label">进度:</text>
								<text class="value">{{ formatProgress(task.progress) }}</text>
							</text>
						</view>
					</view>
				</view>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { onMounted, ref } from 'vue';
	import {
		useUserStore
	} from '@/stores/user';
	import {
		onPullDownRefresh
	} from '@dcloudio/uni-app'
	const userinfo = useUserStore().userinfo
	const uid = userinfo.uid
	// 响应式数据
	// const activeMonth = ref('current');
	const dateType = ref(1)
	const changeMonth = (datetype) => {
		dateType.value = datetype
		onSearch()
	}
	onPullDownRefresh(() => {
		onSearch(() => uni.stopPullDownRefresh())
	})
	// 方法
	const formatProgress = (progress) => {
		return progress.toFixed(2) + '%';
	};

	onMounted(() => {
		onSearch()
	})
	const list_data = ref([])
	const onSearch = async (cb) => {
		const {
			data
		} = await uni.$http.get("xcx/task/listTask", {
			dateType: dateType.value,
			uid: uid,
			enterPriseId: userinfo.enterpriseId,
		})
		list_data.value = data.data
		cb && cb()
	}

	// 跳转到详情页
	const goToPage = (row) => {
		// let ptId = row.ptId
		// let ptmId = row.ptmId

		const ptId = row.ptId !== null ? row.ptId : ""; // 空字符串代替 null
		const ptmId = row.ptmId !== null ? row.ptmId : "";



		uni.navigateTo({
			url: '/subtask/listtask/listtask?ptId=' + ptId + '&ptmId=' + ptmId
		});
	};
</script>

<style lang="scss" scoped>
	.task-list-page {
		min-height: 100vh;
		background: linear-gradient(180deg, #2C3E50 0%, #34495E 100%);
		font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Oxygen, Ubuntu, Cantarell, 'Open Sans', 'Helvetica Neue', sans-serif;
	}

	// 月份切换
	.month-toggle {
		display: flex;
		align-items: center;
		background: linear-gradient(135deg, #34495E 0%, #2C3E50 100%);
		padding: 20rpx;
		box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.3), inset 0 1rpx 0 rgba(255, 255, 255, 0.1);
		border-bottom: 2rpx solid #4A5568;

		.month-btn {
			text-align: left;
			padding: 20rpx 0;
			padding-right: 24rpx;
			font-size: 28rpx;
			color: #BDC3C7;
			position: relative;
			transition: color 0.3s ease;

			&:not(:last-child) {
				margin-right: 24rpx;
			}

			&.active {
				color: #3498DB;
				font-weight: 600;

				&::after {
					content: '';
					position: absolute;
					bottom: 0;
					left: 0;
					width: 60rpx;
					height: 4rpx;
					background-color: #3498DB;
					border-radius: 2rpx;
				}
			}
		}
	}

	// 数据统计
	.data-summary {
		padding: 16rpx 20rpx 20rpx;

		.data-count {
			font-size: 26rpx;
			color: #3498DB;
			font-weight: 500;
			background-color: rgba(52, 152, 219, 0.2);
			border: 1rpx solid #3498DB;
			padding: 8rpx 16rpx;
			border-radius: 4rpx;
			display: inline-block;
		}
	}

	// 任务列表
	.task-list {
		padding: 0 20rpx 20rpx;
	}

	// 任务卡片
	.task-card {
		display: flex;
		background: linear-gradient(135deg, #34495E 0%, #2C3E50 100%);
		border-radius: 8rpx;
		margin-bottom: 20rpx;
		overflow: hidden;
		box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.3), inset 0 1rpx 0 rgba(255, 255, 255, 0.1);
		cursor: pointer;
		transition: all 0.3s ease;
		border: 2rpx solid #4A5568;

		&:active {
			transform: scale(0.98);
			box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.4);
			border-color: #5D6D7E;
		}

		.task-date-wrapper {
			width: 120rpx;
			padding: 20rpx;
			background: linear-gradient(135deg, #34495E 0%, #2C3E50 100%);
			display: flex;
			flex-direction: column;
			align-items: center;
			justify-content: center;
			border-right: 2rpx solid #4A5568;

			.task-date {
				font-size: 32rpx;
				font-weight: 700;
				color: #3498DB;
				margin-bottom: 8rpx;
			}

			.task-date-label {
				font-size: 22rpx;
				color: #BDC3C7;
			}
		}

		.task-content {
			flex: 1;
			padding: 20rpx;

			.task-name {
				font-size: 30rpx;
				color: #F39C12;
				margin-bottom: 12rpx;

				.label {
					color: #BDC3C7;
					margin-right: 8rpx;
					font-weight: 400;
				}

				.value {
					font-weight: 700;
					color: #F39C12;
				}
			}

			.task-summary {
				font-size: 24rpx;
				color: #BDC3C7;
				margin-bottom: 20rpx;
				line-height: 1.6;

				.label {
					color: #BDC3C7;
					margin-right: 8rpx;
				}

				.value {
					color: #ECF0F1;
				}
			}

			.task-footer {
				display: flex;
				justify-content: space-between;
				align-items: center;

				.task-hours {
					font-size: 24rpx;
					color: #BDC3C7;

					.label {
						color: #BDC3C7;
						margin-right: 8rpx;
					}

					.value {
						color: #F39C12;
						font-weight: 600;
					}
				}

				.task-progress {
					display: flex;
					flex-direction: column;
					align-items: flex-end;

					.progress-text {
						font-size: 24rpx;

						.label {
							color: #BDC3C7;
							margin-right: 8rpx;
						}

						.value {
							color: #2ECC71;
							font-weight: 700;
						}
					}
				}
			}
		}
	}
</style>