// AGP 9 起内置 Kotlin；根工程仅声明插件版本，禁止在模块中 apply kotlin-android。
plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.jvm") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
}
