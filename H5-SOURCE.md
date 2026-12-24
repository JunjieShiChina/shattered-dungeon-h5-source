# 破碎地牢：民间移植 对应源码

这是由俊杰独立开发维护的非官方 H5 移植版。上游为 Evan Debenham 的 [Shattered Pixel Dungeon 4.0.3](https://github.com/00-Evan/shattered-pixel-dungeon/tree/v4.0.3)，基于 Oleg Dolya（Watabou）的 Pixel Dungeon。

- Pixel Dungeon © 2012–2015 Oleg Dolya。
- Shattered Pixel Dungeon © 2014–2026 Evan Debenham。
- 本项目受 [GNU GPL v3](LICENSE.txt) 约束。适用“或任何后续版本”的源文件按其原声明授权。本程序不提供担保。
- 原版个人、工具、翻译和素材致谢见 [AboutScene.java](core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/scenes/AboutScene.java)。第三方素材和组件的许可适用各自条款。

## 版本与改动

截至 2026-12，俊杰独立开发对上游 4.0.3 做了浏览器移植（Java、libGDX、TeaVM）、H5 触屏与安卓兼容适配、简体中文界面调整、像素图集重绘和 TapTap 激励视频接入。原分发包为 TapTap 770105，本地包 SHA-256 为 `8165e02994f4b29aa009bd54d162cb4580175f02353eb471a459636b816c8c83`，内部资源目录为 `b/0f2256e1d9f1/`。

此快照取自该版本的本地构建工程。重新构建后，与发布包比对的 JS 之外的版本化资源内容一致。TeaVM 生成的 JS 哈希不同，尚未验证旧包可逐字节重现。

## 构建

安装 JDK 17。项目声明的 Gradle Wrapper 版本见 `gradle/wrapper/gradle-wrapper.properties`。本地核查使用 Gradle 9.6.1 和 JDK 17。

```sh
./gradlew -PwebOnly :html:dist
```

Windows 使用 `gradlew.bat -PwebOnly :html:dist`。结果位于 `html/build/dist/web`，用静态 HTTP 服务打开。TapTap 分发配置可用 `-PtaptapRewardedAdUnitId=<广告位 ID>` 注入，普通浏览器可直接运行。像素图集源文件在 `art-source/sprites`。

### 2026-12-22 许可与署名修正版

俊杰独立开发在 H5 的「设置 → 显示」加入「关于与开源许可」。加载页和游戏设置提供原作者、贡献者、完整许可文本和对应源码入口。此修正版新增的 H5 开源说明页位于 `html/webapp/open-source.html`。旧分发包 770105 的源码快照见 [taptap-770105 标签](https://github.com/JunjieShiChina/shattered-dungeon-h5-source/tree/taptap-770105)。

### 2026-12-24 游戏更名

俊杰独立开发将本移植版更名为《破碎地牢：民间移植》，同步更新游戏首页、网页标题、安装名称与许可页。
