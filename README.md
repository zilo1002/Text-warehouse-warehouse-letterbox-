# 仓匣 1.6.2

本地优先的个人文字收藏 App：点 + 直接写，写完放进信桶里，以后按时间找回来。在「信封抽取」和「信封叠放」里，每封信都装进一个信封，信封颜色跟着信纸自己的颜色走；数据只存在本机，可本地备份、恢复、带走。

## 功能亮点

- 点 + 直接进编辑器：信纸背景（预设、自选颜色、图片）；信纸可以不折叠、二折叠、三折叠，可选 A4 / A5 / Letter 纸张
- 富文本信件：标题可不写、正文必填；字体（11 款内置中文字体 + 17 款英文字体，离线可用；也可以导入自己的 .ttf / .otf 字体）、字号、颜色、对齐；项目符号、表情、贴纸、心情、标签
- 媒体都放进正文里：录音、手绘（贴纸或整幅画）、照片、视频，按正文位置显示
- 草稿自动保存（包括样式和媒体位置）；保存前可预览；可修改记录的日期和时间
- 每次保存留一个历史版本，可以恢复到旧版本
- 信桶回看：列表、时间轴（按年 / 月 / 日）、思维导图（按标签或时间）、信封抽取（3D 信堆，点一下滚轮随机抽一封）、信封叠放（同一摞信堆，点一下打开滚轮自己挑任意一封），之后再点开封、第三下阅读、媒体视图、日历
- 搜索：同时搜标题、正文、标签，空格分隔多个关键字，结果里高亮关键字，正文显示命中附近的片段
- 多选删除、标签改名 / 移除、另存为文本文件、8 套界面配色
- 日记锁：用设备屏幕锁解锁；开启后多任务界面不显示内容、禁止截屏，离开超过 2 分钟回来要重新验证
- 本地备份与恢复：带版本号，恢复前先看冲突预览，重复的跳过或替换，损坏的文件直接中止恢复、原数据不动
- 防丢信：可开启「自动备份到文件夹」，每周一次自动备份到你选的文件夹，只保留最近 5 份；超过 30 天没备份时首页会温和提醒
- 编辑不改创建时间、不改排序；预览是最后一步：只读，带护眼模式
- 大屏适配：平板、折叠屏（展开 / 半开 / 合上）、双屏；宽屏可选「双栏阅读」（左边信桶、右边阅读）或仅列表；支持横竖屏和分屏多窗口

## 1.6.2 更新

大屏适配：平板、折叠屏、双屏；宽屏可选双栏或仅列表

- 双栏阅读：窗口够宽时（平板横竖屏、折叠屏展开，按 Material 窗口尺寸等级：宽度 ≥ 840dp，或 700–839dp，且高度 ≥ 480dp），首页左边是信桶（列表 / 时间轴 / 思维导图 / 信封抽取 / 信封叠放 / 媒体），右边是阅读；点左边一封信就在右边打开，右上角 ✕ 关闭阅读，系统返回键也先关闭阅读。点「继续编辑」仍然全屏打开编辑器，保存后回到双栏，右边显示改好的信
- 开关：首页右上角 ⋮ 菜单第一项「双栏阅读」（勾选 = 双栏，取消 = 仅列表，和以前一样）；只在窗口够宽时出现，手机上看不到。默认开启，选择会记住（重启后不变）
- 折叠屏 / 双屏：读取系统报告的折痕 / 铰链（androidx.window）。半开成「书本」姿势或双屏设备上，两栏正好分在折痕两边；会遮挡内容的铰链（双屏）上不放任何内容。半开平放的「桌面」姿势（横向折痕）且屏幕够宽时，上半屏阅读、下半屏信桶；翻盖小折叠屏保持单栏
- 折叠 / 展开 / 旋转 / 调整分屏大小时：列表滚动位置、视图模式、搜索词、多选、正在读的信都会保留；在双栏里读着一封信时合上折叠屏，会自动改成全屏继续读这封；编辑器里正在写的字（包括还没来得及自动存草稿的最后几个字）不会丢；开启日记锁时旋转或折叠不再要求重新解锁（离开 App 超过 2 分钟仍会重新上锁，App 进程被系统回收后也会重新上锁）
- 宽屏单栏：列表、编辑器、阅读、日历、草稿预览的正文最宽 720dp 并居中，平板上不会一行字拉满整个屏幕；底部弹出面板沿用系统的最大宽度
- 信封抽取 / 信封叠放：在平板横屏（1280×800、1800×1200）和折叠屏内屏上检查过，信堆居中、大小合适；横屏手机等矮窗口（高度 ≤ 480dp）里滚轮变矮，「抽出这封」按钮不再和提示文字重叠
- 清单：不锁定屏幕方向，可调整大小（resizeableActivity），支持分屏 / 多窗口；仍然没有任何网络权限
- 新的偏好只是多了一个键（home_two_pane），已有设置、数据库、备份格式都不变

## 1.6.1 更新

- 新图标「信堆」：暖黑底上三封错落叠放的信封（金 / 沙 / 米白），自适应图标，支持 Android 13+ 主题图标（单色）
- 字体再扩充：新增 5 款中文字体——霞鹜文楷 Lite（楷体）、思源宋体（宋体）、小赖手写（可爱手写）、站酷庆科黄油体（粗圆黑）、得意黑（斜体黑）；新增 17 款英文字体——手写 / 花体（Dancing Script、Great Vibes、Sacramento、Parisienne、Homemade Apple、Caveat、Indie Flower、Shadows Into Light、Patrick Hand）、文学衬线（Playfair Display、EB Garamond、Lora、Libre Baskerville）、打字机（Special Elite、Courier Prime）、圆润（Quicksand、Comfortaa）。全部随 App 打包、离线可用；许可证见下方「字体与许可证」
- 字体面板分成「中文 / English / 我的字体」三栏，每款字体都用它自己的字体显示示例（中文「见字如面」、英文 "Dear you,"）和名字；字体在滚动到眼前时才在后台加载，打开面板不会一次读入几十 MB 字体
- 导入字体：「我的字体」里点「导入字体」，用系统文件选择器选 .ttf / .otf（上限 60 MB）；先检查确实是系统能加载的字体（WOFF 网页字体会提示不支持），再复制到 App 私有目录（不上传、不联网），名字自动读取字体自带的中文名或英文名；每款都有自己的预览，可删除。删除后用它写的信自动改用系统默认字体显示，文字不受影响
- 备份：被信（含历史版本）用到的导入字体会一起写进备份，恢复时以原来的 id 装回，信的字体照旧；没被用到的导入字体不进备份（避免每份自动备份都重复带上大字体文件）。备份格式版本不变，旧版 App 恢复新备份时会忽略字体部分
- 已有字体（系统字体和 1.6.0 的 6 款）的 id、文件、名字都不变，用旧字体写的信显示不变；不需要数据库迁移

## 1.6.0 更新

- 信封两种玩法：原来的「信封叠放」改名为「信封抽取」——随机模式，任何数量（包括 10 封以内）点信堆都转一轮盲抽滚轮，抽中的信滑出来，之后照旧点封盖开封、第三下阅读；新增「信封叠放」——同样的信堆外观（超过 10 封保持 10 封高度），点信堆打开一个可以自由上下滑动的信封滚轮（跟手拖动、惯性滑行、自动对齐中线，两侧金色标记指示中间那封，下方显示「第几封 / 共几封」），点中间那封或「抽出这封」按钮把它从信堆对应高度抽出来，之后照旧开封、阅读。滚轮只用 11 个复用格子、只改 transform，200+ 封也流畅；返回键 / 点滚轮外面收起滚轮；长按已抽出的信照旧进入多选。两种模式都在首页 ⋮ 菜单里，共用同一个本地页面（`LetterStack.setMode`）。旧版保存的视图值 `stack`（原信封叠放，即随机盲抽）恢复时映射为「信封抽取」
- 修复：点 + 新建时会带出上次没写完的草稿。现在每次「新建」都是全新的空白信（标题、正文、样式都不带旧内容）：每个新建会话有自己的草稿键，打开新建时清掉以前遗留的新建草稿；同一次编辑中旋转屏幕 / 被系统回收后回来仍能找回正在写的内容；编辑已有的信时照旧恢复这封信自己的未保存修改；保存开始后自动草稿停止，避免保存后又写回草稿
- 字体库扩充：新增 6 款开源中文字体，随 App 打包、离线可用（不下载）——马善政楷书、志莽行书、龙藏手书、刘建毛草、站酷快乐体、站酷小薇；字体面板里每款字体的名字都用它自己的字体显示。已有字体的 id 不变，用旧字体写的信显示不变。许可证见下方「字体与许可证」
- 界面配色扩充：在原有的橙光白、雾银灰、夜墨金之外新增樱花粉、雾霾蓝、抹茶绿、牛皮纸、墨夜（深色）5 套，每套都是完整的 Material3 配色（对话框、菜单等容器色也跟着配色走），正文文字对比度均 ≥ 4.5:1（有单元测试）；配色选择里每项带小色卡预览，选择照旧保存在本机；信封抽取 / 信封叠放页面的背景和提示文字也跟着当前配色


- 信封叠放盲抽：10 封以内不变（厚度按数量、点堆顶抽最新、点正面按高度抽）；超过 10 封时信堆保持 10 封的高度不再变成高塔，提示「点一下信堆，随机抽一封」，点信堆任意处会在信堆前转一轮信封滚轮（每格显示该信的信封色、标题、日期，先快后慢约 2 秒），停在从全部信里均匀随机抽中的一封，然后这封信从信堆里滑出，之后照旧第二下开封、第三下阅读
- 滚轮只用 11 个循环复用的格子（只动 transform / opacity），信再多也不会全部渲染；系统开启「减少动态效果」时直接出结果；转动中返回键可放弃，点击和长按不响应；随机下标由 App 端 `letterStackBlindDrawIndex` 生成（浏览器单独打开时用 crypto），抽中的信照旧按 id 回报给 App

## 1.5.7 更新

- 信封叠放重做：换成立体信堆（本地网页 + WebView，资源在 `app/src/main/assets/letter_stack/`），信堆厚度随信的数量变化、自动缩放居中不出屏；点堆顶抽出最新一封，点堆正面按高度抽出对应那一封（上面一截信堆会浮起），第二下翻开封盖抽出信纸（显示标题和日期），第三下用 App 自己的阅读页打开；返回键或返回阅读页后信放回信堆；抽出信后长按可进入多选
- 写信不再选信封：点 + 直接进编辑器，去掉信封选择页；列表、预览等其他视图不再显示信封样式。信封只出现在「信封叠放」里，颜色自动取自信纸：预设 / 自选颜色直接用，图片背景则取图片主色。数据库里原有的信封字段保留不动（不再读取）
- WebView 只加载 App 内置页面：不联网（App 仍无网络权限）、不读写文件、拦截一切外部请求

## 1.5.6 更新

- 日记锁补漏：开启后窗口加 FLAG_SECURE（多任务预览隐藏内容、禁止截屏录屏）；离开 App 超过 2 分钟回来自动重新上锁，短暂切出（如选照片）不打扰
- 防丢信自动备份：「备份与恢复」里可开启「自动备份到文件夹」（系统文件夹选择器，持久授权），打开 App 时若距上次自动备份满 7 天就写一份备份（原有备份格式），只保留最近 5 份自动备份，不碰文件夹里别的文件；显示上次备份时间；关闭自动备份且 30 天以上没有任何备份时，首页显示可关闭的提醒条
- 升级不丢数据：Room 开启 exportSchema（schema 输出到 `app/schemas`）；新增迁移测试，用原始 SQL 建一个 v1 数据库，跑完 1→9 全部迁移，确认信件、草稿完好、新字段取默认值
- 搜索升级：输入防抖 250ms，过滤放到后台线程；结果高亮关键字，正文显示第一个命中附近的片段
- 打磨：首页顶栏 ☰ ⌕ ⋮ 和标签删除 ✕ 改成 Material 图标（带中文说明，读屏可用）；备份相关入口合并为侧边栏里唯一的「备份与恢复」（导出、恢复、自动备份都在一个对话框里）；HomeScreen.kt、EditorScreen.kt 按区块拆分成多个小文件，行为不变

## 字体与许可证

所有内置字体都是开源字体，可免费商用、可随 App 分发：SIL Open Font License 1.1 或 Apache License 2.0。许可证全文在 `app/src/main/assets/licenses/fonts/`，也随 APK 一起打包。字体文件都在 `app/src/main/res/font/`。

### 中文

| 字体 | 风格 | 文件 | 大小 | 作者 | 许可证 | 子集化 / 修改 | 来源 |
|---|---|---|---|---|---|---|---|
| 马善政楷书 Ma Shan Zheng | 毛笔楷书 | cx_ma_shan_zheng.ttf | 5.6 MB | Ma ShanZheng | SIL OFL 1.1 | 否 | google/fonts |
| 志莽行书 Zhi Mang Xing | 行书 | cx_zhi_mang_xing.ttf | 3.9 MB | Wei Zhimang | SIL OFL 1.1 | 否 | google/fonts |
| 龙藏手书 Long Cang | 钢笔手写 | cx_long_cang.ttf | 4.9 MB | Chen Xiaomin | SIL OFL 1.1 | 否 | google/fonts |
| 刘建毛草 Liu Jian Mao Cao | 草书 | cx_liu_jian_mao_cao.ttf | 4.7 MB | Liu Zhengjiang, Kimberly Geswein, ZhongQi | SIL OFL 1.1 | 否 | google/fonts |
| 站酷快乐体 ZCOOL KuaiLe | 圆润可爱 | cx_zcool_kuaile.ttf | 1.4 MB | Liu Bingke, Yang Kang, Wu Shaojie | SIL OFL 1.1 | 否 | google/fonts |
| 站酷小薇 ZCOOL XiaoWei | 文艺宋体 | cx_zcool_xiaowei.ttf | 6.0 MB | Li Dawei | SIL OFL 1.1 | 否 | google/fonts |
| 霞鹜文楷 Lite LXGW WenKai Lite | 楷体 | cx_lxgw_wenkai_lite.ttf | 13.3 MB | LXGW（基于 Fontworks Klee One） | SIL OFL 1.1（保留字体名：霞鹜 / LXGW） | 否：作者官方 Lite 版原样打包 | lxgw/LxgwWenKai-Lite v1.530 |
| 思源宋体 Noto Serif SC | 宋体 | cx_noto_serif_sc.ttf | 3.2 MB | Google / Adobe | SIL OFL 1.1（无保留字体名） | 是：固定为 Regular(400) 字重 + GB2312 子集 | google/fonts |
| 小赖手写 Xiaolai | 可爱手写 | cx_xiaolai.ttf | 3.0 MB | LXGW（基于濑户字体） | SIL OFL 1.1（无保留字体名） | 是：GB2312 子集 | lxgw/kose-font v3.126 |
| 站酷庆科黄油体 ZCOOL QingKe HuangYou | 粗圆黑 | cx_zcool_qingke_huangyou.ttf | 3.8 MB | ZCOOL / 庆科 | SIL OFL 1.1（无保留字体名） | 是：GB2312 子集 | google/fonts |
| 得意黑 Smiley Sans | 斜体黑 | cx_smiley_sans.ttf | 2.5 MB | atelierAnchor | SIL OFL 1.1（保留字体名：Smiley / 得意黑） | 否 | atelier-anchor/smiley-sans v2.0.1 |

关于子集化和「保留字体名」（Reserved Font Name）：OFL 规定，声明了保留字体名的字体，修改（包括子集化）后的版本不能再用这个名字。所以声明了保留字体名的霞鹜文楷、得意黑都**原样打包、没有子集化**（霞鹜文楷用的是作者自己发布的 Lite 精简版，作者许可里额外允许的子集化只限网页字体，不适用于 App）；思源宋体、小赖、站酷庆科黄油体没有声明保留字体名，才做了子集化：用 fontTools `pyftsubset` 保留 GB2312 全部字符（6763 个汉字 + 符号）、ASCII、全角字符和常用中文标点（「」『』·…—“”‘’《》、。，！？：；（）等），去掉 hinting。1.6.0 的 6 款保持原样。生僻字和个别缺的标点（例如站酷庆科黄油体没有「·」）由系统字体补齐。

### English

英文字体全部来自 [google/fonts](https://github.com/google/fonts)，原样打包未做修改；可变字体（文件名在上游带 `[wght]`）在 App 里按 Regular（400）字重显示。

| 字体 | 风格 | 文件 | 大小 | 许可证 | 子集化 |
|---|---|---|---|---|---|
| Dancing Script | 手写连笔 | cx_en_dancing_script.ttf | 130 KB | SIL OFL 1.1 | 否 |
| Great Vibes | 花体 | cx_en_great_vibes.ttf | 446 KB | SIL OFL 1.1 | 否 |
| Sacramento | 细花体 | cx_en_sacramento.ttf | 77 KB | SIL OFL 1.1 | 否 |
| Parisienne | 法式花体 | cx_en_parisienne.ttf | 59 KB | SIL OFL 1.1 | 否 |
| Homemade Apple | 钢笔手写 | cx_en_homemade_apple.ttf | 107 KB | Apache 2.0 | 否 |
| Caveat | 随手记 | cx_en_caveat.ttf | 394 KB | SIL OFL 1.1 | 否 |
| Indie Flower | 圆珠笔手写 | cx_en_indie_flower.ttf | 105 KB | SIL OFL 1.1 | 否 |
| Shadows Into Light | 马克笔手写 | cx_en_shadows_into_light.ttf | 53 KB | SIL OFL 1.1 | 否 |
| Patrick Hand | 工整手写 | cx_en_patrick_hand.ttf | 209 KB | SIL OFL 1.1 | 否 |
| Playfair Display | 杂志衬线 | cx_en_playfair_display.ttf | 293 KB | SIL OFL 1.1 | 否 |
| EB Garamond | 古典书籍 | cx_en_eb_garamond.ttf | 831 KB | SIL OFL 1.1 | 否 |
| Lora | 文学衬线 | cx_en_lora.ttf | 207 KB | SIL OFL 1.1 | 否 |
| Libre Baskerville | 经典衬线 | cx_en_libre_baskerville.ttf | 167 KB | SIL OFL 1.1 | 否 |
| Special Elite | 旧打字机 | cx_en_special_elite.ttf | 162 KB | Apache 2.0 | 否 |
| Courier Prime | 打字机等宽 | cx_en_courier_prime.ttf | 69 KB | SIL OFL 1.1 | 否 |
| Quicksand | 圆润 | cx_en_quicksand.ttf | 121 KB | SIL OFL 1.1 | 否 |
| Comfortaa | 圆润可爱 | cx_en_comfortaa.ttf | 197 KB | SIL OFL 1.1 | 否 |

内置字体合计约 55.9 MB（未压缩）。

### 导入的字体

「我的字体」里导入的字体只保存在本机 App 私有目录（`files/fonts/`），App 不会上传或分发它们；请只导入你有权使用的字体。

## 支持格式一览

| 内容 | 说明 |
|---|---|
| 信件 | 标题（可选）+ 正文（必填）+ 信纸样式、心情、标签，存在本机数据库 |
| 媒体 | 录音、手绘、照片、视频、贴纸，文件存在 App 私有目录 |
| 信封 | 只在「信封抽取」「信封叠放」里出现，颜色自动取自信纸颜色或信纸图片 |
| 备份文件 | zip（内含 manifest.json 和 media/），带格式版本号；手动导出或自动备份到所选文件夹 |
| 文本导出 | 全部记录另存为一个 .txt |

本 App 不联网：没有网络权限。

## 隐私与安全

- 本地优先：所有文字只存在本机，不注册账号，不同步云端，不上传
- 无广告，无第三方统计
- 备份文件只写到你自己选的位置：手动导出时选文件，自动备份时选文件夹（若该文件夹被别的同步 App 同步，由那个 App 负责）
- 日记锁不保存锁屏密码，只调用系统验证；开启后禁止截屏、多任务界面隐藏内容

## 快捷键

Android App，没有键盘快捷键。首页右下角 + 写信，日历页按日期找信，左上角菜单打开侧边栏。

## 项目结构

```
app/src/main/java/com/zilo1002/cangxia/
  MainActivity.kt            入口 + 导航 + 日记锁 + 双栏首页
  DiaryLock.kt               日记锁重新上锁规则
  UpdateInstaller.kt         安装本地更新包
  data/                      Room 数据库（Note、Draft、Attachment、NoteRevision）、迁移、
                             BackupManager（备份格式）、AutoBackup（自动备份）
  ui/
    theme/                   主题（颜色、排版、配色方案）
    adaptive/                大屏适配：窗口尺寸等级 + 折痕 → 单栏 / 双栏的规则（PaneLayout）、双栏开关（TwoPanePreference）
    home/                    首页：HomeScreen + 顶栏、侧边栏、对话框、卡片、搜索、信封抽取 / 信封叠放（LetterStackWebView、HomeViewMode）
    calendar/                日历视图
    editor/                  编辑器（EditorScreen + 顶栏/工具栏、对话框、附件）、信纸背景、信封取色
      features/              录音、手绘、媒体、字体、贴纸、标签等编辑功能
    preview/                 预览（只读 + 护眼）+ 分享卡片
  util/                      时间格式
app/src/main/assets/letter_stack/   信封抽取 / 信封叠放共用的 3D 信堆页面（仅本地，无网络）
app/src/main/res/font/       内置中英文字体（SIL OFL 1.1 / Apache 2.0）
app/src/main/assets/licenses/fonts/  字体许可证全文
app/schemas/                 Room 导出的数据库 schema（构建时生成）
app/src/test/                单元测试（含数据库迁移、备份、搜索、自动备份规则）
```

## 技术栈

- Kotlin + Jetpack Compose（Material3）
- Room（本地数据库）
- Navigation Compose
- Material3 窗口尺寸等级 + androidx.window（折叠屏 / 双屏折痕）
- Storage Access Framework（备份文件 / 文件夹选择）
- GitHub Actions 构建 APK（见 `.github/workflows/build-apk.yml`，需在浏览器里手动添加，App 没有 workflow 权限）

## 使用提示

- 版本号规则：小改 +0.0.1，大改 +0.1，逢十进一；只改文档、README 不改版本号
- 本机无法编译（Java 联网被沙箱拦截）：改代码后推到 main，等 GitHub Actions 出包，再从 Actions 的 artifact 下载 APK 安装

## License

代码：MIT。内置字体：SIL Open Font License 1.1 或 Apache License 2.0（见「字体与许可证」）。
