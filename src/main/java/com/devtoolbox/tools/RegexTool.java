package com.devtoolbox.tools;

import com.devtoolbox.core.Algorithms;
import com.devtoolbox.core.ToolPanel;
import com.devtoolbox.core.ToolShell;
import com.devtoolbox.core.Ui;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.util.List;

/**
 * 正则测试工具：输入表达式与文本，列出全部匹配位置与捕获分组。
 */
public class RegexTool extends ToolPanel {

    private JTextField patternField;
    private JCheckBox ignoreCaseCb;
    private JCheckBox multilineCb;
    private JTextArea input;
    private JTextArea result;

    public RegexTool() {
        super("regex", "正则测试", "开发工具",
                "输入正则与测试文本，实时列出全部匹配区间、匹配内容与捕获分组，方便调试验证表达式。");
    }

    @Override
    protected void build(ToolShell shell) {
        patternField = new JTextField("(\\w+)@(\\w+)\\.com");
        patternField.setFont(Ui.MONO_FONT);
        ignoreCaseCb = new JCheckBox("忽略大小写");
        multilineCb = new JCheckBox("多行模式");

        JPanel top = new JPanel(new MigLayout("inset 0, fillx", "[]8[grow]12[]12[]", "[]"));
        top.add(new JLabel("正则"));
        top.add(patternField, "growx");
        top.add(ignoreCaseCb);
        top.add(multilineCb);
        shell.addContent(top, "growx");

        input = new JTextArea();
        input.setFont(Ui.MONO_FONT);
        input.setLineWrap(true);
        result = new JTextArea();
        result.setFont(Ui.MONO_FONT);
        result.setEditable(false);
        result.setLineWrap(false);
        result.setBackground(new java.awt.Color(0xF0, 0xF3, 0xF8));

        JPanel dual = new JPanel(new MigLayout("inset 0, fillx, wrap 2, gap 12", "[grow][grow]", "[]0[]"));
        dual.add(new JLabel("测试文本"), "growx");
        dual.add(new JLabel("匹配结果"), "growx");
        dual.add(new JScrollPane(input), "grow, hmin 260");
        dual.add(new JScrollPane(result), "grow, hmin 260");
        shell.addContent(dual, "grow, gaptop 10");

        JButton runBtn = new JButton("匹配");
        JButton clrBtn = new JButton("清空");
        ToolShell.styleButton(clrBtn, false);
        runBtn.addActionListener(e -> run(shell));
        clrBtn.addActionListener(e -> {
            input.setText("");
            result.setText("");
            shell.setStatus("已清空", ToolShell.StatusType.INFO);
        });
        shell.addHeaderButton(runBtn);
        shell.addHeaderButton(clrBtn);

        input.setText("联系邮箱：zhangsan@example.com、lisi@test.com\n"
                + "无效地址：admin@localhost、@nobody.com\n"
                + "备用邮箱 wangwu@demo.com");
        run(shell);
    }

    @Override
    public void seedDemo() {
        run(null);
    }

    private void run(ToolShell shell) {
        if (patternField.getText().isEmpty()) {
            status(shell, "请输入正则表达式", ToolShell.StatusType.INFO);
            return;
        }
        try {
            List<Algorithms.RegexMatch> list = Algorithms.regexFindAll(patternField.getText(),
                    input.getText(), ignoreCaseCb.isSelected(), multilineCb.isSelected());
            if (list.isEmpty()) {
                result.setText("没有匹配到内容");
            } else {
                StringBuilder sb = new StringBuilder("共 " + list.size() + " 处匹配\n");
                for (int i = 0; i < list.size(); i++) {
                    Algorithms.RegexMatch m = list.get(i);
                    sb.append("\n#").append(i + 1).append("  [").append(m.start).append(", ")
                            .append(m.end).append(")  ").append(m.text).append('\n');
                    for (int g = 0; g < m.groups.size(); g++) {
                        sb.append("    分组 ").append(g + 1).append("：").append(m.groups.get(g)).append('\n');
                    }
                }
                result.setText(sb.toString());
            }
            result.setCaretPosition(0);
            status(shell, "匹配到 " + list.size() + " 处", ToolShell.StatusType.SUCCESS);
        } catch (Exception ex) {
            result.setText("");
            status(shell, "正则错误：" + ex.getMessage(), ToolShell.StatusType.ERROR);
        }
    }

    private void status(ToolShell shell, String msg, ToolShell.StatusType type) {
        if (shell != null) {
            shell.setStatus(msg, type);
        }
    }
}
