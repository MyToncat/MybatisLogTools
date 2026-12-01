package com.devtoolbox.tools;

import com.devtoolbox.core.Algorithms;
import com.devtoolbox.core.ToolPanel;
import com.devtoolbox.core.ToolShell;
import com.devtoolbox.core.Ui;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/**
 * MyBatis 日志还原 SQL：把 Preparing / Parameters 两行拼成可直接执行的 SQL。
 * 这是本项目最初的看家工具，支持 Integer / String / null / Timestamp 等常见参数类型。
 */
public class MybatisSqlTool extends ToolPanel {

    private JTextArea input;
    private JTextArea output;

    public MybatisSqlTool() {
        super("mybatis", "MyBatis 日志转 SQL", "数据",
                "粘贴 MyBatis 控制台的 Preparing / Parameters 日志，自动把 ? 替换为带引号的真实参数，得到可直接执行的 SQL。");
    }

    @Override
    protected void build(ToolShell shell) {
        input = new JTextArea();
        input.setFont(Ui.MONO_FONT);
        input.setLineWrap(true);
        output = new JTextArea();
        output.setFont(Ui.MONO_FONT);
        output.setLineWrap(true);
        output.setEditable(false);
        output.setBackground(new java.awt.Color(0xF0, 0xF3, 0xF8));

        JPanel dual = new JPanel(new MigLayout("inset 0, fillx, wrap 1, gapy 4", "[grow]", "[]0[]"));
        dual.add(new JLabel("MyBatis 日志"), "growx");
        dual.add(new JScrollPane(input), "grow, hmin 120");
        dual.add(new JLabel("可执行 SQL"), "growx, gaptop 8");
        dual.add(new JScrollPane(output), "grow, hmin 150");
        shell.addContent(dual, "grow");

        JLabel hint = new JLabel("参数支持 1(Integer)、张三(String)、null、2024-01-01 00:00:00.0(Timestamp) 等格式；"
                + "字符串内的单引号会自动转义。");
        hint.setFont(Ui.STATUS_FONT);
        hint.setForeground(Ui.SUBTLE);
        shell.addContent(hint, "growx, gaptop 8");
        // 占位行吸收多余高度，避免行间空白被均分
        shell.addContent(new JPanel(), "growy, pushy");

        JButton convBtn = new JButton("还原 SQL");
        JButton copyBtn = new JButton("复制结果");
        JButton clrBtn = new JButton("清空");
        ToolShell.styleButton(copyBtn, false);
        ToolShell.styleButton(clrBtn, false);
        convBtn.addActionListener(e -> convert(shell));
        copyBtn.addActionListener(e -> {
            if (output.getText().isEmpty()) {
                shell.setStatus("暂无可复制的结果", ToolShell.StatusType.INFO);
                return;
            }
            output.selectAll();
            output.copy();
            output.setSelectionStart(0);
            output.setSelectionEnd(0);
            shell.setStatus("已复制到剪贴板", ToolShell.StatusType.SUCCESS);
        });
        clrBtn.addActionListener(e -> {
            input.setText("");
            output.setText("");
            shell.setStatus("已清空", ToolShell.StatusType.INFO);
        });
        shell.addHeaderButton(convBtn);
        shell.addHeaderButton(copyBtn);
        shell.addHeaderButton(clrBtn);

        input.setText("2026-12-01 10:20:31 [http-nio-8080-exec-1] DEBUG c.d.m.UserMapper.selectByPage - "
                + "==>  Preparing: SELECT id, name, age FROM sys_user WHERE status = ? AND name LIKE ? LIMIT ?\n"
                + "2026-12-01 10:20:31 [http-nio-8080-exec-1] DEBUG c.d.m.UserMapper.selectByPage - "
                + "==> Parameters: 1(Integer), %张%(String), 10(Integer)\n"
                + "<==      Total: 3");
        convert(shell);
    }

    @Override
    public void seedDemo() {
        convert(null);
    }

    private void convert(ToolShell shell) {
        if (input.getText().trim().isEmpty()) {
            status(shell, "请粘贴 MyBatis 日志", ToolShell.StatusType.INFO);
            return;
        }
        try {
            String sql = Algorithms.mybatisToSql(input.getText());
            output.setText(sql);
            output.setCaretPosition(0);
            status(shell, "还原成功", ToolShell.StatusType.SUCCESS);
        } catch (Exception ex) {
            output.setText("");
            status(shell, "还原失败：" + ex.getMessage(), ToolShell.StatusType.ERROR);
        }
    }

    private void status(ToolShell shell, String msg, ToolShell.StatusType type) {
        if (shell != null) {
            shell.setStatus(msg, type);
        }
    }
}
