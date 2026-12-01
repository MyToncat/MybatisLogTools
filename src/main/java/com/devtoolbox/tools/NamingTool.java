package com.devtoolbox.tools;

import com.devtoolbox.core.Algorithms;
import com.devtoolbox.core.ToolPanel;
import com.devtoolbox.core.ToolShell;
import com.devtoolbox.core.Ui;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.util.List;

/**
 * 命名风格转换：小驼峰 / 大驼峰 / 下划线 / 常量 / 短横线 互转，输入即转。
 */
public class NamingTool extends ToolPanel {

    private JTextField input;
    private final JTextField lowerCamel = out();
    private final JTextField upperCamel = out();
    private final JTextField lowerSnake = out();
    private final JTextField upperSnake = out();
    private final JTextField kebab = out();
    private JLabel tokensLabel;

    public NamingTool() {
        super("naming", "命名风格转换", "文本",
                "在 user_name / userName / UserName / USER_NAME / user-name 之间互转，自动处理 HTTPServer 这类连续大写。");
    }

    @Override
    protected void build(ToolShell shell) {
        input = new JTextField("user_login_name");
        input.setFont(Ui.MONO_FONT);

        JPanel top = new JPanel(new MigLayout("inset 0, fillx", "[]8[grow]", "[]"));
        top.add(new JLabel("输入"));
        top.add(input, "growx");
        shell.addContent(top, "growx");

        JPanel grid = new JPanel(new MigLayout("inset 0, wrap 2, gapx 10, gapy 8", "[right]10[grow, fill]", "[]"));
        grid.add(new JLabel("小驼峰"), "right");
        grid.add(lowerCamel, "growx");
        grid.add(new JLabel("大驼峰"), "right");
        grid.add(upperCamel, "growx");
        grid.add(new JLabel("下划线"), "right");
        grid.add(lowerSnake, "growx");
        grid.add(new JLabel("常量"), "right");
        grid.add(upperSnake, "growx");
        grid.add(new JLabel("短横线"), "right");
        grid.add(kebab, "growx");
        shell.addContent(grid, "growx, gaptop 12");

        tokensLabel = new JLabel(" ");
        tokensLabel.setFont(Ui.STATUS_FONT);
        tokensLabel.setForeground(Ui.SUBTLE);
        shell.addContent(tokensLabel, "growx, gaptop 10");
        // 占位行吸收多余高度，避免行间空白被均分
        shell.addContent(new JPanel(), "growy, pushy");

        JButton copyBtn = new JButton("复制全部");
        JButton clrBtn = new JButton("清空");
        ToolShell.styleButton(clrBtn, false);
        copyBtn.addActionListener(e -> {
            String text = "小驼峰: " + lowerCamel.getText() + "\n"
                    + "大驼峰: " + upperCamel.getText() + "\n"
                    + "下划线: " + lowerSnake.getText() + "\n"
                    + "常量: " + upperSnake.getText() + "\n"
                    + "短横线: " + kebab.getText();
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
            shell.setStatus("已复制全部结果", ToolShell.StatusType.SUCCESS);
        });
        clrBtn.addActionListener(e -> {
            input.setText("");
            shell.setStatus("已清空", ToolShell.StatusType.INFO);
        });
        shell.addHeaderButton(copyBtn);
        shell.addHeaderButton(clrBtn);

        input.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                convert(shell);
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                convert(shell);
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                convert(shell);
            }
        });
        convert(shell);
    }

    @Override
    public void seedDemo() {
        input.setText("user_login_name");
        convert(null);
    }

    private void convert(ToolShell shell) {
        String src = input.getText();
        lowerCamel.setText(Algorithms.toLowerCamel(src));
        upperCamel.setText(Algorithms.toUpperCamel(src));
        lowerSnake.setText(Algorithms.toLowerSnake(src));
        upperSnake.setText(Algorithms.toUpperSnake(src));
        kebab.setText(Algorithms.toKebab(src));
        List<String> tokens = Algorithms.nameTokens(src);
        tokensLabel.setText(tokens.isEmpty() ? "词根：—" : "词根：" + String.join(" | ", tokens));
        if (shell != null) {
            shell.setStatus(tokens.isEmpty() ? "请输入需要转换的名称"
                            : "已转换为 5 种命名风格（" + tokens.size() + " 个词根）",
                    ToolShell.StatusType.SUCCESS);
        }
    }

    private static JTextField out() {
        JTextField f = new JTextField();
        f.setFont(Ui.MONO_FONT);
        f.setEditable(false);
        f.setBackground(new java.awt.Color(0xF0, 0xF3, 0xF8));
        return f;
    }
}
