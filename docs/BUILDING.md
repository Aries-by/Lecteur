# 构建说明

1. 本项目只开源自写的阅读器外壳与界面代码（MIT）。
2. Word / Excel / PPT 本地渲染依赖第三方专有组件，不在仓库内分发；请自行合法获取基础包。
3. 自写 Java 代码位于 `app/src/main/java/com/uc/office/reader/`，使用 Android SDK 与 JDK 8 编译。
4. 将编译产物与基础包资源合并后，使用 apktool 打包并用 apksigner 签名即可生成安装包。
