<template>
	<view class="container">
		<view class="notify">
			<uni-search-bar style="width: 100%;" @confirm="search" placeholder="设备序列号">
			</uni-search-bar>
			<uni-notice-bar show-icon scrollable
				text="5.1-5.5放假,假日值班电话:13603514186" />
		</view>
		<view class="tabs">
			<view class="tab1">
				<view class="left">
					<image class="img" src="../../static/tp_px.jpg"></image>
				</view>
				<view class="right">
					<view class="subtitle" @click="goto('/pages/instruction/instruction?id=127')">
						<text>说&ensp;明&ensp;书</text>
					</view>
					<view class="subtitle"  @click="goto('/pages/instruction/instruction?id=122')">安&ensp;&ensp;&ensp;&ensp;装</view>
					<view class="subtitle">操&ensp;&ensp;&ensp;&ensp;作</view>
					<view class="subtitle">常见问题</view>
				</view>
			</view>
			<view class="tab2" @click="goto('/pages/bttools/bttools')">
				<view class="left">
					<image class="img" src="../../static/tp_jz.png"></image>
				</view>
				<view class="right">
					<text>当计量出现偏差，在制造商和有资质的检定服务商的指导下，点击这里进入校准作业。按照国家计量法的要求，请定期送检完成检定作业。</text>
				</view>
			</view>
			<view class="tab2">
				<view class="left">
					<image class="img" src="../../static/tp_wx.jpg"></image>
				</view>
				<view class="right">
					<text>当设备出现故障，请首先在消息栏搜索机器号，建立连接。点击这里进入故障自动诊断和故障类型描述，等待工程师远程支援和服务。</text>
				</view>
			</view>
			<view class="tab2">
				<view class="left">
					<image class="img" src="../../static/tp_sy.png"></image>
				</view>
				<view class="right">
					<text>点击这里，可以查阅和溯源这台机器的全生命周期的数据和参数，方便您了解和掌握设备的档案信息和服务信息。</text>
				</view>
			</view>
		</view>
	</view>
</template>

<script setup>
	import {ref} from 'vue'
	const bleserial = ref('设备序列号')
	const goto = (pageurl) => {
		uni.navigateTo({
			url: pageurl,
		})
	}
</script>
<style lang="scss">
	$base-color: #eff0f1;
	$base-font-color: #236952;


	.container {
		background-color: $base-color;
		padding-top: 10px;
		height: calc(100vh - 30px);

		.notify {
			display: flex;
			flex-direction: column;
			justify-content: space-between;
			width: 80%;
			height: 100px;
			margin: 0 auto 20px;
			.uni-searchbar{
				width: 100%;
				padding: 0px;
			}
		}

		.tabs {
			font-size: 12px;

			.img-common {
				width: 70px;
				height: 70px;

			}

			.tab-common {
				width: 80%;
				padding: 10px;
				margin: 0px auto 30px;
				border-radius: 8px;
				background-color: white;
				box-shadow: 3px 4px 6px 4px darkgray;
				display: flex;
			}

			.tab1 {
				@extend .tab-common;

				.left {
					.img {
						@extend .img-common
					}

				}

				.right {
					flex: 1;
					display: flex;
					margin-left: 12px;

					.subtitle {
						margin-right: 4px;
						width: 22%;
						text-align: center;
						writing-mode: vertical-rl;
						background-color: $base-color;
						margin-right: 6px;
						display: flex;
						color: $base-font-color;
						justify-content: center;
						align-items: center;

					}
				}
			}



			.tab2 {
				@extend .tab-common;

				.left {
					.img {
						@extend .img-common;
					}
				}

				.right {
					flex: 1;
					background-color: $base-color;
					color: $base-font-color;
					margin-left: 12px;
				}
			}
		}


	}
</style>