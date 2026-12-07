<template>
	<view class="container">
		
	<uni-section title="公司简介" type="line">
		<view class="compony">&emsp;&emsp;太原市蓝石数据技术有限公司地处春秋五霸之首的晋国发源地晋源古城的太原市，是一家注重技术研发和技术积累的技术型公司。耐用、好用、实用是我们秉持的产品价值观。我们以锐角的方式专注和聚焦于数字化技术在行业应用价值的研究，以翱翔的姿态修炼包容、沟通和开放的视野。我们用数字化产品和客户一道创造价值，用数字化服务拉近与客户的距离。让我们持续努力，和行业客户并肩前行，做时间的朋友！</view>
			<!-- 	<uni-card title="蓝石数据技术有限公司" extra="额外信息">
					<text class="uni-body">&emsp;&emsp;太原市蓝石数据技术有限公司地处春秋五霸之首的晋国发源地晋源古城的太原市，是一家注重技术研发和技术积累的技术型公司。耐用、好用、实用是我们秉持的产品价值观。我们以锐角的方式专注和聚焦于数字化技术在行业应用价值的研究，以翱翔的姿态修炼包容、沟通和开放的视野。我们用数字化产品和客户一道创造价值，用数字化服务拉近与客户的距离。让我们持续努力，和行业客户并肩前行，做时间的朋友！</text>
				</uni-card> -->
	</uni-section>
	<uni-section title="联系方式" type="line">
				<uni-card >
					<view class="concat_item">
						名&emsp;称:&emsp;太原市蓝石数据技术有限公司
					</view>
					<view class="concat_item">
						地&emsp;址:&emsp;山西省太原市小店区南内环街盛伟大厦六层A座
					</view>
					<view class="concat_item">
						座&emsp;机:&emsp;0351-4063875
					</view>
					<view class="concat_item">
						电&emsp;话:&emsp;13603514186
					</view>
					<view class="concat_item">
						邮&emsp;箱:&emsp;hpg@lansdata.ntesmail.com
					</view>
				</uni-card>
	</uni-section>
<uni-section title="链接" type="line">
	 <view class="lj">
		 <button class="mini-btn" type="primary" size="mini">服务app</button>
	 </view>
	</uni-section>
	</view>
</template>

<script  setup>

     
</script>

<style lang="scss">
.container{
	background-color: #fff;
	.compony{
		font-size: 14px;
		padding: 0 20px;
		margin-bottom: 30px;
	}
	.concat_item{
		white-space: nowrap;
		user-select: text;
		font-size: 12px;
	}
	uni-section:nth-child(2){
		.uni-section-header{
			 padding: 14px 10px 0px;
		}
		
	}
	.lj{
		padding: 4px 20px;
		
	}
	
}
</style>
