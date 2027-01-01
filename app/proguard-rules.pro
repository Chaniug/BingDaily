# Keep model classes used by reflection-free JSON parser (no rules strictly required).
#
# R8 全量模式说明：
# - App 自身全部为静态引用（Compose UI、手写 JSON 解析、OkHttp 下载、DataStore 偏好），
#   无反射、无序列化框架，R8 自动裁剪不会破坏功能；
# - Compose 2.5.0 / Coil 2.7 / OkHttp 4.12 / DataStore 1.3 均自带 consumer rules；
# - 如后续引入反射型依赖（Room/Gson/序列化），在此补充对应 keep 规则。

# OkHttp 元数据探测的可选依赖告警
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
