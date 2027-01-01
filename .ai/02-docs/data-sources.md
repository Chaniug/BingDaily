# 图源与分类设计

## 1. 国内网络实测（2027-01-01）

| 图源 | 免 Key | API 延迟 | 图片速度 | 结论 |
| :--- | :--- | :--- | :--- | :--- |
| `cn.bing.com` 必应中国区 | ✅ | 450 ms | 327 KB / 157 ms（2.1 MB/s）；UHD 3.6 MB / 275 ms（13.2 MB/s） | 主力 |
| `images.unsplash.com` | ✅ 精选直链 | — | 422 KB / 239 ms（1.76 MB/s），解析国内节点 | 摄影源 |
| `science.nasa.gov/wp-json/wp/v2/apod-basic` | ✅ | 1.54 s | 1.84 MB / 2.56 s（719 KB/s） | 天文源 |
| Pexels / Pixabay 网页或 API | ❌ | 403 或需 Key | CDN 1.0~1.6 s | 不默认接入 |
| `picsum.photos` | ✅ | 964 ms | 336 KB / 2.59 s（130 KB/s） | 淘汰（慢） |
| Wikimedia / Openverse / Wallhaven / 国内聚合 API | — | 403 / 超时 / 502 | — | 淘汰 |

**关键事实**：必应所有 `mkt` 区域当天返回同一张图，不能当作多个图源；旧 `api.nasa.gov/planetary/apod` 已超时退役，必须走 `science.nasa.gov` 新接口。

## 2. 分类原则

- **每日必应壁纸**：完整独立分类，`categoriesFor(BING)` 返回空列表，UI 不显示细分 Chips，沿用近 16 天图库与官方 `_1080x1920.jpg` 竖版 + `_UHD.jpg` 回退。
- **NASA 天文**：星云深空 / 行星月球 / 流星彗星 / 火箭航天 / 地球景观 / 其他；`WallpaperCategories.classifyNasa()` 基于标题与简介的中英文关键词纯本地分类。
- **Unsplash 摄影**：山川湖泊 / 森林秘境 / 星空宇宙 / 城市建筑 / 动物植物 / 海洋海岸；`UnsplashCatalog` 内置 24 张逐张实测并人工核对内容的精选图，按日期确定性轮换。

自动更换跟随当前所选图源与该源的细节分类；设置页卡片展示当前状态。

## 3. 版权与署名

- Bing：微软及对应摄影师版权，个人壁纸使用。
- NASA APOD：解析 `copyright` / `credit` 中的 HTML 署名并提取链接展示于图库。
- Unsplash：Unsplash License，图库展示来源与许可链接。
- 详见仓库根目录 `NOTICE`。
