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
 * SQL 格式化工具：把压缩成一行的 SQL 展开为多行结构，或反过来压成单行。
 */
public class SqlFormatTool extends ToolPanel {

    private JTextArea input;
    private JTextArea output;

    public SqlFormatTool() {
        super("sqlformat", "SQL 格式化", "开发工具",
                "把压缩的 SQL 展开为多行：主关键字换行、AND / OR / ON 缩进、子查询内嵌缩进，关键字统一大写。");
    }

    @Override
    protected void build(ToolShell shell) {
        input = new JTextArea();
        input.setFont(Ui.MONO_FONT);
        input.setLineWrap(true);
        output = new JTextArea();
        output.setFont(Ui.MONO_FONT);
        output.setLineWrap(false);
        output.setEditable(false);
        output.setBackground(new java.awt.Color(0xF0, 0xF3, 0xF8));

        JPanel dual = new JPanel(new MigLayout("inset 0, fillx, wrap 2, gap 12", "[grow][grow]", "[]0[]"));
        dual.add(new JLabel("原始 SQL"), "growx");
        dual.add(new JLabel("格式化结果"), "growx");
        dual.add(new JScrollPane(input), "grow, hmin 320");
        dual.add(new JScrollPane(output), "grow, hmin 320");
        shell.addContent(dual, "grow");

        JButton fmtBtn = new JButton("格式化");
        JButton miniBtn = new JButton("压缩");
        JButton copyBtn = new JButton("复制结果");
        JButton clrBtn = new JButton("清空");
        ToolShell.styleButton(miniBtn, false);
        ToolShell.styleButton(copyBtn, false);
        ToolShell.styleButton(clrBtn, false);
        fmtBtn.addActionListener(e -> run(shell, true));
        miniBtn.addActionListener(e -> run(shell, false));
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
        shell.addHeaderButton(fmtBtn);
        shell.addHeaderButton(miniBtn);
        shell.addHeaderButton(copyBtn);
        shell.addHeaderButton(clrBtn);

        input.setText("select u.id,u.name,count(o.id) as cnt from sys_user u left join sys_order o "
                + "on o.user_id=u.id and o.status=1 where u.status=1 and u.name like '%张%' "
                + "group by u.id,u.name having count(o.id)>0 order by cnt desc limit 20;");
        run(shell, true);
    }

    @Override
    public void seedDemo() {
        run(null, true);
    }

    private void run(ToolShell shell, boolean format) {
        String src = input.getText();
        if (src.trim().isEmpty()) {
            status(shell, "请输入 SQL", ToolShell.StatusType.INFO);
            return;
        }
        try {
            String out = format ? Algorithms.sqlFormat(src) : Algorithms.sqlMinify(src);
            output.setText(out);
            output.setCaretPosition(0);
            status(shell, format ? "格式化完成" : "已压缩为单行", ToolShell.StatusType.SUCCESS);
        } catch (Exception ex) {
            output.setText("");
            status(shell, "处理失败：" + ex.getMessage(), ToolShell.StatusType.ERROR);
        }
    }

    private void status(ToolShell shell, String msg, ToolShell.StatusType type) {
        if (shell != null) {
            shell.setStatus(msg, type);
        }
    }
}
