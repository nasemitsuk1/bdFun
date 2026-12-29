# bdFun 图标与宣传图

[四种预设的圆形裁切预览](adaptive-icon-preview.png) · [16:9 宣传图](brand/bdFun-16x9.png)

方图使用 PR #296 的电视轮廓和镂空播放键。白色电视与波纹底分层，桌面负责裁切。桌面图标在「设置 → 关于 → 桌面图标」独立选择，不受应用内色彩风格影响。应用内引导和关于页使用主题强调色。

| 色彩风格 | 方图 |
| --- | --- |
| AC 粉 | [1024 px](icon.png) |
| Hyper 蓝 | [1024 px](brand/bdFun_blue.png) |
| XM 橙 | [1024 px](brand/bdFun_orange.png) |
| OP 绿 | [1024 px](brand/bdFun_green.png) |

桌面图标可从「设置 → 关于 → 桌面图标」选择 AC 粉（默认）、Hyper 蓝、XM 橙、OP 绿、系统动态配色或原版带文字图标。

安装 Python 依赖 `resvg-py` 后，从项目根目录运行 `python tools/render-brand.py`。生成器读取 Android 单色矢量，生成默认前景、四款背景、普通密度回退、引导和关于页蒙版、方图与横版。横版只保留电视、字标和波纹。旧版资源独立保留。

切换后检查启动器只显示一个入口，并确认从设置重看引导仍然可用。部分桌面需要等待缓存刷新，固定快捷方式也可能需要重新添加。
