package net.so365.idp;

import com.intellij.openapi.fileChooser.FileChooserDescriptor;
import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.ui.TextFieldWithBrowseButton;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;

public class DownloaderSettingsConfigurable implements Configurable {
    private TextFieldWithBrowseButton pathField;
    private JCheckBox showPromptCheckBox;

    @Override
    public @Nls(capitalization = Nls.Capitalization.Title) String getDisplayName() {
        return I18n.get("settings.configurable.displayName");
    }

    @Nullable
    @Override
    public JComponent createComponent() {
        // 使用垂直 BoxLayout，方便组件垂直排列
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));

        // === 1. 路径设置 (使用路径选择器替代文本框) ===
        JLabel pathLabel = new JLabel(I18n.get("settings.label.download.path"));
        pathLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainPanel.add(pathLabel);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 5))); // 添加小间距

        pathField = new TextFieldWithBrowseButton();
        pathField.setText(PluginSettings.getInstance().getRelativeDownloadPath());
        pathField.setAlignmentX(Component.LEFT_ALIGNMENT);

        // 配置浏览按钮的行为：选择项目根目录下的子目录
        pathField.addBrowseFolderListener(
                I18n.get("settings.browser.title"), // 对话框标题
                I18n.get("settings.browser.description"), // 对话框描述
                null, // 当前项目，这里设置为null，下面通过FileChooserDescriptor配置
                new FileChooserDescriptor(false, true, false, false, false, false) {
                    @Override
                    public boolean isFileSelectable(VirtualFile file) {
                        // 确保只能选择目录，不能选择文件
                        return file.isDirectory();
                    }
                }.withTreeRootVisible(true) // 在树形视图中显示根目录
        );

        mainPanel.add(pathField);
        mainPanel.add(Box.createRigidArea(new Dimension(0, 15))); // 添加较大间距

        // === 2. 提示设置 (复选框) ===
        showPromptCheckBox = new JCheckBox(
                I18n.get("settings.checkbox.show.prompt"),
                PluginSettings.getInstance().isShowDirectoryPrompt()
        );
        showPromptCheckBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainPanel.add(showPromptCheckBox);

        // 为面板添加一些内边距
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        return mainPanel;
    }

    @Override
    public boolean isModified() {
        PluginSettings settings = PluginSettings.getInstance();
        return !pathField.getText().equals(settings.getRelativeDownloadPath()) ||
                showPromptCheckBox.isSelected() != settings.isShowDirectoryPrompt();
    }

    @Override
    public void apply() {
        PluginSettings settings = PluginSettings.getInstance();
        settings.setRelativeDownloadPath(pathField.getText());
        settings.setShowDirectoryPrompt(showPromptCheckBox.isSelected());
    }

    @Override
    public void reset() {
        PluginSettings settings = PluginSettings.getInstance();
        pathField.setText(settings.getRelativeDownloadPath());
        showPromptCheckBox.setSelected(settings.isShowDirectoryPrompt());
    }
}