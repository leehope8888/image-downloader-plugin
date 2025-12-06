package net.so365.idp;

import com.intellij.DynamicBundle;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.PropertyKey;

public class I18n extends DynamicBundle {
    private static final I18n INSTANCE = new I18n();
    private static final String BUNDLE_PATH = "messages"; // 对应 resources/ 下的属性文件名

    private I18n() {
        super(BUNDLE_PATH);
    }

    // 核心方法：通过键获取字符串
    public static String get(@NotNull @PropertyKey(resourceBundle = BUNDLE_PATH) String key, Object... params) {
        return INSTANCE.getMessage(key, params);
    }

}