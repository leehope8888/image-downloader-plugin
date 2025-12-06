package net.so365.idp;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.util.xmlb.XmlSerializerUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@SuppressWarnings({"LombokGetterMayBeUsed", "LombokSetterMayBeUsed"})
@State(
        name = "ImageDownloaderSettings",
        storages = @Storage("ImageDownloaderSettings.xml")
)
public class PluginSettings implements PersistentStateComponent<PluginSettings> {

    private String relativeDownloadPath = "downloaded_images"; // 默认相对路径
    private boolean showDirectoryPrompt = true; // 是否显示目录提示弹窗

    public static PluginSettings getInstance() {
        return ApplicationManager.getApplication().getService(PluginSettings.class);
    }

    @Nullable
    @Override
    public PluginSettings getState() {
        return this;
    }

    @Override
    public void loadState(@NotNull PluginSettings state) {
        XmlSerializerUtil.copyBean(state, this);
    }

    public String getRelativeDownloadPath() {
        return relativeDownloadPath;
    }

    public void setRelativeDownloadPath(String relativeDownloadPath) {
        this.relativeDownloadPath = relativeDownloadPath;
    }

    public boolean isShowDirectoryPrompt() {
        return showDirectoryPrompt;
    }

    public void setShowDirectoryPrompt(boolean showDirectoryPrompt) {
        this.showDirectoryPrompt = showDirectoryPrompt;
    }

}