# 字体与许可证

> 自 1.7.1 起，中文字体（现 19 款）不再打包进 APK，存放在仓库 `cloud-fonts/`，首次使用时从 Gitee / GitHub 发行版 `fonts-1` 下载并校验 SHA-256；英文字体仍随 APK 打包。下文大小为字体文件本身大小。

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
| 源泉圆体·特粗 GenSen Rounded 2 Heavy | 特粗圆体 | cx_gensen_rounded_heavy.ttf | 3.0 MB | ButTaiwan（基于思源黑体） | SIL OFL 1.1（保留字体名：Source） | 是：取 TTC 里 TW 字面 + GB2312 子集（名字不含 Source） | ButTaiwan/gensen-font v2.100 |
| 悠哉手写 Yozai | 细手写 | cx_yozai.ttf | 14.9 MB | LXGW（基于 Y.Oz 字体） | SIL OFL 1.1（保留字体名：含「Y.Oz」「YOz」的名字） | 否：原样打包 | lxgw/yozai-font v0.868 |
| 霞鹜臻楷 LXGW ZhenKai | 粗楷 | cx_lxgw_zhenkai.ttf | 16.6 MB | LXGW | SIL OFL 1.1（保留字体名：霞鹜 / LXGW） | 否：原样打包（GB 版） | lxgw/LxgwZhenKai v0.828 |
| 思源黑体·极细 Noto Sans SC Thin | 极细黑 | cx_noto_sans_sc_thin.ttf | 2.3 MB | Google / Adobe | SIL OFL 1.1（保留字体名：Source，名字不含） | 是：可变字体固定为 Thin(100) + GB2312 子集 | google/fonts |
| 思源宋体·特粗 Noto Serif SC Black | 特粗宋 | cx_noto_serif_sc_black.ttf | 3.2 MB | Google / Adobe | SIL OFL 1.1（无保留字体名） | 是：可变字体固定为 Black(900) + GB2312 子集 | google/fonts |
| 缝合像素 Fusion Pixel 12px | 像素风 | cx_fusion_pixel.ttf | 7.0 MB | TakWolf（含方舟像素、Cubic 11、Galmuri） | SIL OFL 1.1（各组成部分许可一并附上） | 否：原样打包（12px 比例 zh_hans 版） | TakWolf/fusion-pixel-font 2026.11.10 |
| 颖黑·拼音 Wing Sans Putonghua Pinyin | 带拼音·宽松 | cx_wing_sans_pinyin.ttf | 9.2 MB | Wing Sans Project Authors（基于思源黑体） | SIL OFL 1.1（保留字体名：Source，名字不含） | 是：GB2312 子集（保留多音字替换规则） | Wing-Font/wing-sans-chinese v1.003 |
| 南国黑体·拼音 NanGuo Heiti Pinyin | 带拼音黑体 | cx_nanguo_heiti_pinyin.ttf | 3.6 MB | NanGuo Pinyin Project Authors（基于 Noto CJK） | SIL OFL 1.1（无保留字体名） | 是：GB2312 子集（保留多音字替换规则） | catusf/NanGuo-Fonts v1.2.0（NanGuoHeitiPinyin-1） |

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

### 模板（2.2.0 模板市集）

模板按设计图用固定字体绘制。设计图里旧版的打字机字体许可不允许随 App 分发，改用 **Courier Prime**（SIL OFL 1.1，google/fonts）；Regular 与英文字体里的 Courier Prime 共用同一个文件，Bold 另外打包。中文的思源宋体 / 思源黑体用可变字重版，所有字重（200–900 / 100–900）都是同一个文件的实例，和其他中文字体一样首次使用时下载，下载前用系统衬线 / 无衬线字体代替。

| 字体 | 模板里的用途 | 文件 | 大小 | 许可证 | 子集化 / 修改 | 来源 |
|---|---|---|---|---|---|---|
| Courier Prime Regular | 打字机等宽：借书卡、收据小票、底片条 | cx_en_courier_prime.ttf（与英文字体共用） | 69 KB | SIL OFL 1.1 | 否 | google/fonts |
| Courier Prime Bold | 打字机等宽粗体：借书卡日期章、小票合计 | cx_tpl_courier_prime_bold.ttf | 71 KB | SIL OFL 1.1 | 否 | google/fonts |
| Instrument Serif | 英文衬线标题：梦境记录、明信片、月度回顾数字、展签原名 | cx_tpl_instrument_serif.ttf | 68 KB | SIL OFL 1.1 | 否 | google/fonts |
| Inter Regular / SemiBold | 英文无衬线：明信片邮戳 | cx_tpl_inter_regular.ttf、cx_tpl_inter_semibold.ttf | 65 KB / 66 KB | SIL OFL 1.1（无保留字体名） | 是：可变字体固定为 400 / 600 字重 + 拉丁子集 | google/fonts |
| 思源宋体·可变 Noto Serif SC VF | 模板中文衬线（全部字重） | cx_noto_serif_sc_vf.ttf（云端） | 5.4 MB | SIL OFL 1.1（无保留字体名） | 是：GB2312 子集，保留 wght 轴 | google/fonts |
| 思源黑体·可变 Noto Sans SC VF | 模板中文无衬线（全部字重） | cx_noto_sans_sc_vf.ttf（云端） | 3.9 MB | SIL OFL 1.1（保留字体名：Source，名字不含） | 是：GB2312 子集，保留 wght 轴 | google/fonts |

模板里的插画（底片、报纸配图、杂志、展签画作、拼贴）由 `tools/template_art/` 的脚本生成，纸张、笔记本和旧报纸纹理在代码里绘制，不含图库照片。

内置字体合计约 125.4 MB（未压缩，中文字体按需下载，不在安装包里）。

### 导入的字体

「我的字体」里导入的字体只保存在本机 App 私有目录（`files/fonts/`），App 不会上传或分发它们；请只导入你有权使用的字体。
