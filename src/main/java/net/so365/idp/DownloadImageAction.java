package net.so365.idp;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DoNotAskOption;
import com.intellij.openapi.ui.MessageDialogBuilder;
import com.intellij.openapi.ui.Messages;
import com.intellij.ui.components.JBLabel;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.NotNull;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

public class DownloadImageAction extends AnAction {

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Editor editor = e.getData(CommonDataKeys.EDITOR);
        boolean hasSelection = editor != null && editor.getSelectionModel().hasSelection();
        e.getPresentation().setEnabledAndVisible(hasSelection);
    }

    private boolean isValidImageUrl(String url) {
        return url.matches("^https?://.+$");
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) {
            Messages.showErrorDialog(
                    I18n.get("error.no.project"),
                    I18n.get("dialog.title.error")
            );
            return;
        }

        Editor editor = e.getData(CommonDataKeys.EDITOR);
        if (editor == null) return;

        String selectedText = editor.getSelectionModel().getSelectedText();
        if (selectedText == null || selectedText.trim().isEmpty()) {
            Messages.showErrorDialog(I18n.get("error.no.selection"), I18n.get("dialog.title.error"));
            return;
        }

        String url = selectedText.trim()
                .replaceAll("^[\"']|[\"']$", "")
                .replaceAll("^\\s+|\\s+$", "");

        if (!isValidImageUrl(url)) {
            Messages.showErrorDialog(
                    I18n.get("error.invalid.url", url),
                    I18n.get("dialog.title.error")
            );
            return;
        }

        PluginSettings settings = PluginSettings.getInstance();
        String relativePath = settings.getRelativeDownloadPath();

        if (settings.isShowDirectoryPrompt()) {
            boolean useDefault = confirmDownloadLocation(project, relativePath, settings);
            if (!useDefault) {
                return;
            }
        }

        try {
            DownloadService downloader = new DownloadService();
            String savedPath = downloader.downloadImage(url, project, relativePath);

            // 显示带有图片预览的成功弹窗
            showImagePreviewDialog(project, savedPath, url);

        } catch (Exception ex) {
            Messages.showErrorDialog(
                    I18n.get("error.download.failed", ex.getMessage()),
                    I18n.get("dialog.title.download_error")
            );
        }
    }

    private boolean confirmDownloadLocation(Project project, String relativePath, PluginSettings settings) {
        int result = MessageDialogBuilder.yesNoCancel(
                        I18n.get("dialog.title.confirm"),
                        I18n.get("prompt.confirm.download", relativePath)
                )
                .yesText(I18n.get("button.yes"))
                .noText(I18n.get("button.no"))
                .doNotAsk(new DoNotAskOption.Adapter() {
                    @Override
                    public void rememberChoice(boolean isSelected, int exitCode) {
                        if (isSelected && exitCode == Messages.YES) {
                            settings.setShowDirectoryPrompt(false);
                        }
                    }

                    @Override
                    public @NotNull String getDoNotShowMessage() {
                        return I18n.get("checkbox.do.not.ask");
                    }
                })
                .show(project);

        return result == Messages.YES;
    }

    private void showImagePreviewDialog(Project project, String savedPath, String originalUrl) {
        File imageFile = new File(savedPath);

        if (!imageFile.exists() || !imageFile.isFile()) {
            // 如果文件不存在，显示普通消息
            Messages.showInfoMessage(
                    I18n.get("success.download", savedPath),
                    I18n.get("dialog.title.success")
            );
            return;
        }

        try {
            // 读取图片
            BufferedImage originalImage = ImageIO.read(imageFile);

            if (originalImage == null) {
                // 如果不是有效的图片文件，显示普通消息
                Messages.showInfoMessage(
                        I18n.get("success.download", savedPath),
                        I18n.get("dialog.title.success")
                );
                return;
            }

            // 创建自定义弹窗
            JPanel panel = new JPanel(new BorderLayout(10, 10));
            panel.setBorder(JBUI.Borders.empty(10));

            // 创建图片预览面板
            JPanel imagePanel = new JPanel(new BorderLayout());
            imagePanel.setBorder(BorderFactory.createTitledBorder(I18n.get("dialog.title.preview")));

            // 缩放图片以适应弹窗
            int maxWidth = 400;
            int maxHeight = 300;

            int originalWidth = originalImage.getWidth();
            int originalHeight = originalImage.getHeight();

            int newWidth = originalWidth;
            int newHeight = originalHeight;

            if (originalWidth > maxWidth || originalHeight > maxHeight) {
                double widthRatio = (double) maxWidth / originalWidth;
                double heightRatio = (double) maxHeight / originalHeight;
                double ratio = Math.min(widthRatio, heightRatio);

                newWidth = (int) (originalWidth * ratio);
                newHeight = (int) (originalHeight * ratio);
            }

            // 创建缩放后的图片
            Image scaledImage = originalImage.getScaledInstance(newWidth, newHeight, Image.SCALE_SMOOTH);
            JLabel imageLabel = new JBLabel(new ImageIcon(scaledImage));
            imageLabel.setHorizontalAlignment(SwingConstants.CENTER);

            // 添加图片信息
            String imageInfo = String.format("%s × %s pixels | %s KB",
                    originalWidth, originalHeight,
                    imageFile.length() / 1024);

            JLabel infoLabel = new JBLabel(imageInfo, SwingConstants.CENTER);
            infoLabel.setFont(infoLabel.getFont().deriveFont(Font.ITALIC, 11f));

            imagePanel.add(imageLabel, BorderLayout.CENTER);
            imagePanel.add(infoLabel, BorderLayout.SOUTH);

            // 创建信息面板
            JPanel infoPanel = new JPanel(new GridLayout(0, 1, 5, 5));

            // 文件路径信息
            JLabel pathLabel = new JBLabel("<html><b>" + I18n.get("label.saved.path") + ":</b> " + savedPath + "</html>");
            pathLabel.setToolTipText(savedPath);

            // URL信息
            String truncatedUrl = originalUrl.length() > 50 ?
                    originalUrl.substring(0, 47) + "..." : originalUrl;
            JLabel urlLabel = new JBLabel("<html><b>" + I18n.get("label.image.url") + ":</b> " + truncatedUrl + "</html>");
            urlLabel.setToolTipText(originalUrl);

            // 文件大小信息
            JLabel sizeLabel = new JBLabel("<html><b>" + I18n.get("label.file.size") + ":</b> " +
                    String.format("%.2f KB", imageFile.length() / 1024.0) + "</html>");

            infoPanel.add(pathLabel);
            infoPanel.add(urlLabel);
            infoPanel.add(sizeLabel);

            // 创建按钮面板
            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));

            JButton openFileButton = new JButton(I18n.get("button.open.file"));
            JButton openFolderButton = new JButton(I18n.get("button.open.folder"));
            JButton okButton = new JButton(I18n.get("button.ok"));

            openFileButton.addActionListener(event -> {
                try {
                    Desktop.getDesktop().open(imageFile);
                } catch (Exception ex) {
                    Messages.showErrorDialog(
                            I18n.get("error.open.file", ex.getMessage()),
                            I18n.get("dialog.title.error")
                    );
                }
            });

            openFolderButton.addActionListener(event -> {
                try {
                    Desktop.getDesktop().open(imageFile.getParentFile());
                } catch (Exception ex) {
                    Messages.showErrorDialog(
                            I18n.get("error.open.folder", ex.getMessage()),
                            I18n.get("dialog.title.error")
                    );
                }
            });

            okButton.addActionListener(event -> {
                Window window = SwingUtilities.getWindowAncestor(buttonPanel);
                if (window != null) {
                    window.dispose();
                }
            });

            buttonPanel.add(openFileButton);
            buttonPanel.add(openFolderButton);
            buttonPanel.add(okButton);

            // 组装面板
            panel.add(imagePanel, BorderLayout.CENTER);
            panel.add(infoPanel, BorderLayout.NORTH);
            panel.add(buttonPanel, BorderLayout.SOUTH);

            // 创建并显示弹窗
            JDialog dialog = new JDialog((Frame) null, I18n.get("dialog.title.success"), true);
            dialog.setContentPane(panel);
            dialog.setMinimumSize(new Dimension(450, 400));
            dialog.pack();
            dialog.setLocationRelativeTo(null); // 居中显示
            dialog.setVisible(true);

        } catch (Exception ex) {
            // 如果预览失败，显示普通消息
            Messages.showInfoMessage(
                    I18n.get("success.download", savedPath),
                    I18n.get("dialog.title.success")
            );
        }
    }
}