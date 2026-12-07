<template>
	<view class="container">
		<view class="title">
			{{article.title}}
		</view>
		<view class="subtitle">
			<text class="types">{{article.types}}</text>
			<text class="time">{{article.time}}</text>
		</view>
		<!-- 使用mp-html插件(以便在小程序中使用table) -->
		<mp-html :content="article.content" />
	</view>
</template>

<script setup>
	import mpHtml from 'mp-html/dist/uni-app/components/mp-html/mp-html'
	import {
		onLoad,
		onShow
	} from '@dcloudio/uni-app'
	import {
		onMounted,
		reactive,
		ref
	} from "vue";
	const contents = ref('')
	onLoad((options) => {
		 findArticle(options.id)
	})

	const article = reactive({
		title: '',
		content: '',
		author: '',
		time: '',
		types: ''

	})
	const findArticle = async (id) => {
		const data = await uni.$http.get("xcx/rpc/queryArticleById", {id})
		const article_detail = data.data.data.data
		console.log(article_detail)
		article.title = article_detail.title
		article.author = article_detail.author
		article.time = article_detail.time
		article.types = article_detail.types
		article.content = article_detail.content.replace(/<img/gi, "<img class='rich_img'")

	}
</script>

<style lang="scss">
	.container {
		padding: 0px 10px;

		.title {
			font-size: 22px;
			font-weight: bold;
			text-align: center;
		}

		.subtitle {
			font-size: 14px;
			margin-bottom: 2px;
			margin-top: 2px;

			.types {
				color: darkblue;
			}

			.time {
				font-size: 12px;
				color: gray;
				margin-left: 14px;
			}
		}
	}
</style>
