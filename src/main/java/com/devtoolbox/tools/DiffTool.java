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
import javax.swing.JTextPane;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

/**
 * 文本对比工具：按行做 LCS 对比，绿色为新增、红色为删除，便于核对配置与 SQL 改动。
 */
public class DiffTool extends ToolPanel {

    private JTextArea left;
    private JTextArea right;
    private JTextPane resultPane;

    public DiffTool() {
        super("diff", "文本对比", "文本",
                "按行对比两段文本（配置、SQL、JSON），绿色为新增行、红色为删除行，并在状态栏统计差异数量。");
    }

    @Override
    protected void build(ToolShell shell) {
        left = new JTextArea();
        left.setFont(Ui.MONO_FONT);
        right = new JTextArea();
        right.setFont(Ui.MONO_FONT);

        JPanel dual = new JPanel(new MigLayout("inset 0, fillx, wrap 2, gap 12", "[grow][grow]", "[]0[]"));
        dual.add(new JLabel("原始文本（A）"), "growx");
        dual.add(new JLabel("对比文本（B）"), "growx");
        dual.add(new JScrollPane(left), "grow, hmin 130");
        dual.add(new JScrollPane(right), "grow, hmin 130");
        shell.addContent(dual, "growx");

        resultPane = new JTextPane();
        resultPane.setFont(Ui.MONO_FONT);
        resultPane.setEditable(false);
        resultPane.setBackground(new java.awt.Color(0xF0, 0xF3, 0xF8));
        initStyles();
        shell.addContent(new JLabel("差异结果（+ 新增 / - 删除 / 空格 未变）"), "growx, gaptop 10");
        shell.addContent(new JScrollPane(resultPane), "grow, hmin 200");

        JButton diffBtn = new JButton("对比");
        JButton clrBtn = new JButton("清空");
        ToolShell.styleButton(clrBtn, false);
        diffBtn.addActionListener(e -> run(shell));
        clrBtn.addActionListener(e -> {
            left.setText("");
            right.setText("");
            resultPane.setText("");
            shell.setStatus("已清空", ToolShell.StatusType.INFO);
        });
        shell.addHeaderButton(diffBtn);
        shell.addHeaderButton(clrBtn);

        left.setText("server:\n  port: 8080\n  timeout: 30s\nlogging:\n  level: info\n");
        right.setText("server:\n  port: 9090\n  timeout: 30s\nlogging:\n  level: debug\n  path: /var/log/app\n");
        run(shell);
    }

    @Override
    public void seedDemo() {
        run(null);
    }

    private void initStyles() {
        StyledDocument doc = resultPane.getStyledDocument();
        Style same = doc.addStyle("same", null);
        StyleConstants.setForeground(same, Ui.TEXT);
        Style add = doc.addStyle("add", null);
        StyleConstants.setForeground(add, Ui.SUCCESS);
        Style del = doc.addStyle("del", null);
        StyleConstants.setForeground(del, Ui.ERROR);
    }

    private void run(ToolShell shell) {
        try {
            Algorithms.DiffResult r = Algorithms.diffLines(left.getText(), right.getText());
            StyledDocument doc = resultPane.getStyledDocument();
            doc.remove(0, doc.getLength());
            for (String line : r.lines) {
                String style = line.startsWith("+ ") ? "add" : line.startsWith("- ") ? "del" : "same";
                doc.insertString(doc.getLength(), line + "\n", doc.getStyle(style));
            }
            resultPane.setCaretPosition(0);
            String msg = r.isSame() ? "两段文本完全一致"
                    : "对比完成：新增 " + r.added + " 行，删除 " + r.removed + " 行";
            status(shell, msg, r.isSame() ? ToolShell.StatusType.SUCCESS : ToolShell.StatusType.INFO);
        } catch (Exception ex) {
            resultPane.setText("");
            status(shell, "对比失败：" + ex.getMessage(), ToolShell.StatusType.ERROR);
        }
    }

    private void status(ToolShell shell, String msg, ToolShell.StatusType type) {
        if (shell != null) {
            shell.setStatus(msg, type);
        }
    }
}
